package cz.ap7mt.eatit.data.local

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cz.ap7mt.eatit.data.local.entity.BatchEntity
import cz.ap7mt.eatit.data.local.entity.ProductEntity
import cz.ap7mt.eatit.domain.model.ConsumptionKind
import cz.ap7mt.eatit.domain.model.Location
import cz.ap7mt.eatit.domain.model.ProductSource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class BatchDaoTest {

    private lateinit var db: EatItDatabase
    private lateinit var products: ProductDao
    private lateinit var batches: BatchDao

    private val now = Instant.parse("2026-12-01T08:00:00Z")
    private val date = LocalDate.of(2027, 3, 12)

    @Before
    fun createDatabase() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            EatItDatabase::class.java,
        ).build()
        products = db.productDao()
        batches = db.batchDao()
    }

    @After
    fun closeDatabase() {
        db.close()
    }

    private suspend fun product(name: String = "Mléko"): Long = products.insert(
        ProductEntity(
            barcode = null,
            name = name,
            brand = null,
            imageUrl = null,
            source = ProductSource.MANUAL,
            createdAt = now,
        )
    )

    private fun batch(
        productId: Long,
        count: Int,
        location: Location = Location.FRIDGE,
        expiryDate: LocalDate? = date,
    ) = BatchEntity(productId = productId, location = location, count = count, expiryDate = expiryDate, addedAt = now)

    private suspend fun counts(): List<Int> = batches.observeAll().first().map { it.batch.count }.sorted()

    /** Rows of the history table as "KIND:count", read with plain SQL. */
    private fun events(): List<String> =
        db.openHelper.readableDatabase.query("SELECT kind, count FROM consumption_events ORDER BY id").use { cursor ->
            buildList {
                while (cursor.moveToNext()) add("${cursor.getString(0)}:${cursor.getInt(1)}")
            }
        }

    @Test
    fun sameProductPlaceAndDateIsMerged() = runTest {
        val milk = product()
        val first = batches.addOrMerge(batch(milk, count = 2))
        val second = batches.addOrMerge(batch(milk, count = 3))

        assertEquals(first, second)
        assertEquals(listOf(5), counts())
    }

    @Test
    fun batchesWithoutDateAreMergedToo() = runTest {
        val milk = product()
        batches.addOrMerge(batch(milk, count = 1, expiryDate = null))
        batches.addOrMerge(batch(milk, count = 1, expiryDate = null))

        assertEquals(listOf(2), counts())
    }

    @Test
    fun differentDateOrPlaceStaysSeparate() = runTest {
        val milk = product()
        batches.addOrMerge(batch(milk, count = 2))
        batches.addOrMerge(batch(milk, count = 1, expiryDate = date.plusDays(1)))
        batches.addOrMerge(batch(milk, count = 1, expiryDate = null))
        batches.addOrMerge(batch(milk, count = 1, location = Location.FREEZER))

        assertEquals(listOf(1, 1, 1, 2), counts())
    }

    @Test
    fun batchIsLoadedWithItsProduct() = runTest {
        val yogurt = product("Jogurt")
        batches.addOrMerge(batch(yogurt, count = 1))

        assertEquals("Jogurt", batches.observeAll().first().single().product.name)
    }

    @Test
    fun consumingSomePiecesLowersCountAndWritesHistory() = runTest {
        val id = batches.addOrMerge(batch(product(), count = 5))

        val left = batches.consume(id, count = 2, kind = ConsumptionKind.EATEN, at = now)

        assertEquals(3, left)
        assertEquals(listOf(3), counts())
        assertEquals(listOf("EATEN:2"), events())
    }

    @Test
    fun consumingLastPiecesDeletesBatch() = runTest {
        val id = batches.addOrMerge(batch(product(), count = 2))

        val left = batches.consume(id, count = 2, kind = ConsumptionKind.THROWN, at = now)

        assertEquals(0, left)
        assertEquals(emptyList<Int>(), counts())
        assertEquals(listOf("THROWN:2"), events())
    }

    @Test
    fun consumingMoreThanAvailableTakesOnlyWhatIsThere() = runTest {
        val id = batches.addOrMerge(batch(product(), count = 2))

        batches.consume(id, count = 5, kind = ConsumptionKind.EATEN, at = now)

        assertEquals(listOf("EATEN:2"), events())
    }

    @Test
    fun consumingMissingBatchChangesNothing() = runTest {
        assertNull(batches.consume(42, count = 1, kind = ConsumptionKind.EATEN, at = now))
        assertTrue(events().isEmpty())
    }

    @Test
    fun productWithBatchesCannotBeDeleted() = runTest {
        val milk = product()
        batches.addOrMerge(batch(milk, count = 1))

        assertThrows(SQLiteConstraintException::class.java) {
            db.openHelper.writableDatabase.execSQL("DELETE FROM products WHERE id = $milk")
        }
    }

    @Test
    fun productWithoutBatchesCanBeDeleted() = runTest {
        val milk = product()

        db.openHelper.writableDatabase.execSQL("DELETE FROM products WHERE id = $milk")

        assertNull(products.findById(milk))
    }
}
