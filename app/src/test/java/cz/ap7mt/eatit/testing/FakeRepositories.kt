package cz.ap7mt.eatit.testing

import cz.ap7mt.eatit.domain.expiry.Digest
import cz.ap7mt.eatit.domain.expiry.DigestNotifier
import cz.ap7mt.eatit.domain.model.Batch
import cz.ap7mt.eatit.domain.model.ConsumptionKind
import cz.ap7mt.eatit.domain.model.Location
import cz.ap7mt.eatit.domain.model.Product
import cz.ap7mt.eatit.domain.model.ProductLookup
import cz.ap7mt.eatit.domain.model.ProductSource
import cz.ap7mt.eatit.domain.model.Settings
import cz.ap7mt.eatit.domain.model.ShoppingItem
import cz.ap7mt.eatit.domain.model.Stats
import cz.ap7mt.eatit.domain.model.StatsPeriod
import cz.ap7mt.eatit.domain.repository.InventoryRepository
import cz.ap7mt.eatit.domain.repository.ProductRepository
import cz.ap7mt.eatit.domain.repository.SettingsRepository
import cz.ap7mt.eatit.domain.repository.ShoppingRepository
import cz.ap7mt.eatit.domain.repository.StatsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.LocalDate

// In-memory stand-ins for the repositories. ViewModel tests use them instead of
// Room and DataStore: they are fast, need no device and are easy to inspect.

class FakeInventoryRepository : InventoryRepository {

    val batches = MutableStateFlow<List<Batch>>(emptyList())

    /** Arguments of every addBatch call, in order. */
    val added = mutableListOf<AddedBatch>()

    data class AddedBatch(val productId: Long, val location: Location, val count: Int, val expiryDate: LocalDate?)

    /** Arguments of every consume call, in order (the history a real database would keep). */
    val consumed = mutableListOf<Consumed>()

    data class Consumed(val batchId: Long, val count: Int, val kind: ConsumptionKind)

    /** When set, [consume] changes the batches but answers only later: observers see the change first. */
    var consumeGate: CompletableDeferred<Unit>? = null

    override fun observeBatches(): Flow<List<Batch>> = batches

    override fun observeBatch(id: Long): Flow<Batch?> = batches.map { list -> list.find { it.id == id } }

    override suspend fun addBatch(productId: Long, location: Location, count: Int, expiryDate: LocalDate?): Long {
        added += AddedBatch(productId, location, count, expiryDate)
        return 100L + added.size
    }

    override suspend fun updateBatch(id: Long, location: Location, count: Int, expiryDate: LocalDate?) {
        batches.update { list ->
            list.map { if (it.id == id) it.copy(location = location, count = count, expiryDate = expiryDate) else it }
        }
    }

    override suspend fun consume(batchId: Long, count: Int, kind: ConsumptionKind): Int? {
        consumed += Consumed(batchId, count, kind)
        val batch = batches.value.find { it.id == batchId } ?: return null
        val left = batch.count - count.coerceIn(1, batch.count)
        batches.update { list ->
            if (left == 0) list.filter { it.id != batchId } else list.map { if (it.id == batchId) it.copy(count = left) else it }
        }
        consumeGate?.await()
        return left
    }

    override suspend fun deleteBatch(id: Long) {
        batches.update { list -> list.filter { it.id != id } }
    }
}

class FakeProductRepository : ProductRepository {

    val products = mutableListOf<Product>()

    /** When set, [getById] waits for it, like a database that has not answered yet. */
    var getByIdGate: CompletableDeferred<Unit>? = null

    override suspend fun getById(id: Long): Product? {
        getByIdGate?.await()
        return products.find { it.id == id }
    }

    override suspend fun findByBarcode(barcode: String): Product? = products.find { it.barcode == barcode }

    /** What Open Food Facts "answers" for a barcode that is not in [products]; NotFound by default. */
    val remote = mutableMapOf<String, ProductLookup>()

    /** Barcodes passed to lookUp, in order. */
    val lookedUp = mutableListOf<String>()

    override suspend fun lookUp(barcode: String): ProductLookup {
        lookedUp += barcode
        findByBarcode(barcode)?.let { return ProductLookup.Found(it) }
        val answer = remote[barcode] ?: ProductLookup.NotFound
        if (answer is ProductLookup.Found) products += answer.product
        return answer
    }

    override suspend fun findManualByName(name: String): Product? =
        products.find { it.barcode == null && it.name.equals(name, ignoreCase = true) }

    override suspend fun search(query: String): List<Product> =
        products.filter { it.name.contains(query, ignoreCase = true) }.take(5)

    override suspend fun createManual(name: String, barcode: String?): Product {
        val created = Product(
            id = 1000L + products.size,
            barcode = barcode,
            name = name,
            brand = null,
            imageUrl = null,
            source = ProductSource.MANUAL,
        )
        products += created
        return created
    }
}

class FakeShoppingRepository : ShoppingRepository {

    val items = MutableStateFlow<List<ShoppingItem>>(emptyList())

    override fun observeItems(): Flow<List<ShoppingItem>> = items

    override suspend fun hasUnchecked(productId: Long): Boolean =
        items.value.any { it.productId == productId && !it.checked }

    override suspend fun addProduct(productId: Long, name: String): Boolean {
        if (hasUnchecked(productId)) return false
        add(productId, name)
        return true
    }

    override suspend fun addText(name: String) = add(productId = null, name = name)

    override suspend fun setChecked(id: Long, checked: Boolean) {
        items.update { list -> list.map { if (it.id == id) it.copy(checked = checked) else it } }
    }

    override suspend fun deleteChecked() {
        items.update { list -> list.filter { !it.checked } }
    }

    private fun add(productId: Long?, name: String) {
        items.update { it + ShoppingItem(id = it.size + 1L, productId = productId, name = name, checked = false) }
    }
}

class FakeStatsRepository : StatsRepository {

    val stats = StatsPeriod.entries.associateWith { MutableStateFlow(Stats()) }

    override fun observeStats(period: StatsPeriod): Flow<Stats> = stats.getValue(period)
}

/** Set [allowed] to false to act like a user who blocked notifications in Android. */
class FakeDigestNotifier : DigestNotifier {

    var allowed = true

    override fun isAllowed(): Boolean = allowed

    override fun show(digest: Digest): Boolean = allowed
}

class FakeSettingsRepository : SettingsRepository {

    val state = MutableStateFlow(Settings())

    override val settings: Flow<Settings> = state

    override suspend fun setThresholdDays(days: Int) {
        state.update { it.copy(thresholdDays = days) }
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean) {
        state.update { it.copy(notificationsEnabled = enabled) }
    }

    override suspend fun setLastDigestDay(day: LocalDate) {
        state.update { it.copy(lastDigestDay = day) }
    }
}
