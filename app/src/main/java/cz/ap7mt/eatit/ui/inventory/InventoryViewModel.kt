package cz.ap7mt.eatit.ui.inventory

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.ap7mt.eatit.domain.expiry.expiryStatus
import cz.ap7mt.eatit.domain.model.Batch
import cz.ap7mt.eatit.domain.model.ConsumptionKind
import cz.ap7mt.eatit.domain.model.ExpiryStatus
import cz.ap7mt.eatit.domain.model.Location
import cz.ap7mt.eatit.domain.repository.InventoryRepository
import cz.ap7mt.eatit.domain.repository.ProductRepository
import cz.ap7mt.eatit.domain.repository.SettingsRepository
import cz.ap7mt.eatit.domain.repository.ShoppingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/** One row of the inventory list. */
data class InventoryItem(
    val batch: Batch,
    val status: ExpiryStatus,
    /** Days until the expiry date (negative when expired), null without a date. */
    val daysLeft: Long?,
)

/** "Došlo: {name}. Přidat na nákupní seznam?" */
data class RestockOffer(val productId: Long, val productName: String)

data class InventoryUiState(
    val isLoading: Boolean = true,
    /** Selected place, null = all places. */
    val filter: Location? = null,
    val items: List<InventoryItem> = emptyList(),
    /** True when there is nothing at all; an empty filter result is not an empty inventory. */
    val isInventoryEmpty: Boolean = false,
    /** Shown in a snackbar until the user answers or it times out; then the next one comes. */
    val restockOffer: RestockOffer? = null,
)

@HiltViewModel
class InventoryViewModel @Inject constructor(
    private val inventoryRepository: InventoryRepository,
    private val productRepository: ProductRepository,
    private val shoppingRepository: ShoppingRepository,
    settingsRepository: SettingsRepository,
    private val clock: Clock,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    // Kept in SavedStateHandle, so the chosen chip survives rotation and process death.
    private val filter = savedStateHandle.getStateFlow<String?>(KEY_FILTER, null)
        .map { name -> name?.let(Location::valueOf) }

    /**
     * Offers wait here until they are answered. A rotation does not lose them, and two products
     * used up one after another are both offered.
     */
    private val restockOffers = MutableStateFlow<List<RestockOffer>>(emptyList())

    val uiState: StateFlow<InventoryUiState> = combine(
        inventoryRepository.observeBatches(),
        settingsRepository.settings,
        filter,
        restockOffers,
    ) { batches, settings, filter, offers ->
        val today = LocalDate.now(clock)
        val items = batches
            .filter { filter == null || it.location == filter }
            .map { batch ->
                InventoryItem(
                    batch = batch,
                    status = expiryStatus(batch.expiryDate, today, settings.thresholdDays),
                    daysLeft = batch.expiryDate?.let { ChronoUnit.DAYS.between(today, it) },
                )
            }
            .sortedWith(LIST_ORDER)
        InventoryUiState(
            isLoading = false,
            filter = filter,
            items = items,
            isInventoryEmpty = batches.isEmpty(),
            restockOffer = offers.firstOrNull(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = InventoryUiState(),
    )

    fun setFilter(location: Location?) {
        savedStateHandle[KEY_FILTER] = location?.name
    }

    /** "−1 snědeno" / "−1 vyhozeno": takes one piece out of [batch]. */
    fun consumeOne(batch: Batch, kind: ConsumptionKind) {
        viewModelScope.launch {
            // null (the batch is already gone, e.g. a second quick tap) is not "used up".
            val left = inventoryRepository.consume(batch.id, count = 1, kind = kind)
            if (left == 0) offerRestock(batch.product.id)
        }
    }

    /** The last pieces of a batch were taken on the detail screen, which has closed itself. */
    fun onUsedUp(productId: Long) {
        viewModelScope.launch { offerRestock(productId) }
    }

    /** Offers the shopping list, unless the product already waits there. */
    private suspend fun offerRestock(productId: Long) {
        if (shoppingRepository.hasUnchecked(productId)) return
        val product = productRepository.getById(productId) ?: return
        val offer = RestockOffer(product.id, product.name)
        restockOffers.update { if (offer in it) it else it + offer }
    }

    /** The user tapped "Přidat" in the snackbar. */
    fun acceptRestock(offer: RestockOffer) {
        dismissRestock(offer)
        viewModelScope.launch { shoppingRepository.addProduct(offer.productId, offer.productName) }
    }

    /** The snackbar was dismissed or timed out. */
    fun dismissRestock(offer: RestockOffer) = restockOffers.update { it - offer }

    companion object {
        const val KEY_FILTER = "inventory_filter"

        /** Keeps the database query alive for 5 s, e.g. while the screen rotates. */
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        /** Spec, section 8: by status, then by date, then by name. */
        private val LIST_ORDER = compareBy<InventoryItem>(
            { it.status },
            { it.batch.expiryDate },
            { it.batch.product.name.lowercase() },
        )
    }
}
