package cz.ap7mt.eatit.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cz.ap7mt.eatit.data.local.entity.ConsumptionEventEntity
import cz.ap7mt.eatit.data.local.entity.ProductEntity
import cz.ap7mt.eatit.domain.model.ConsumptionKind
import cz.ap7mt.eatit.domain.model.ConsumptionKind.EATEN
import cz.ap7mt.eatit.domain.model.ConsumptionKind.THROWN
import cz.ap7mt.eatit.domain.model.ProductSource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class StatsDaoTest {

    private lateinit var db: EatItDatabase
    private lateinit var stats: StatsDao

    /** The start of the period: an event at this very moment still counts. */
    private val from = Instant.parse("2026-12-01T08:00:00Z")
    private val justBefore = from.minusMillis(1)

    @Before
    fun createDatabase() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            EatItDatabase::class.java,
        ).build()
        stats = db.statsDao()
    }

    @After
    fun closeDatabase() {
        db.close()
    }

    private suspend fun product(name: String): Long = db.productDao().insert(
        ProductEntity(
            barcode = null,
            name = name,
            brand = null,
            imageUrl = null,
            source = ProductSource.MANUAL,
            createdAt = from,
        )
    )

    private suspend fun event(productId: Long, kind: ConsumptionKind, count: Int, at: Instant = from) =
        db.batchDao().insertEvent(ConsumptionEventEntity(productId = productId, kind = kind, count = count, at = at))

    private suspend fun totals(from: Instant?): Map<ConsumptionKind, Int> =
        stats.observeTotals(from).first().associate { it.kind to it.total }

    /** "name:count" in the order the query returns. */
    private suspend fun top(from: Instant?, limit: Int = 5): List<String> =
        stats.observeTopThrown(from, limit).first().map { "${it.name}:${it.total}" }

    @Test
    fun piecesAreSummedByKind() = runTest {
        val milk = product("Mléko")
        val bread = product("Chléb")
        event(milk, EATEN, 2)
        event(bread, EATEN, 3)
        event(milk, THROWN, 4)

        assertEquals(mapOf(EATEN to 5, THROWN to 4), totals(from))
    }

    @Test
    fun periodIncludesItsFirstMomentOnly() = runTest {
        val milk = product("Mléko")
        event(milk, EATEN, 2, at = from)
        event(milk, EATEN, 10, at = justBefore)

        assertEquals(mapOf(EATEN to 2), totals(from))
    }

    @Test
    fun withoutStartEverythingCounts() = runTest {
        val milk = product("Mléko")
        event(milk, EATEN, 2, at = from)
        event(milk, EATEN, 10, at = Instant.EPOCH)

        assertEquals(mapOf(EATEN to 12), totals(null))
    }

    @Test
    fun emptyHistoryHasNoRows() = runTest {
        assertEquals(emptyMap<ConsumptionKind, Int>(), totals(null))
        assertEquals(emptyList<String>(), top(null))
    }

    @Test
    fun topIsOrderedByThrownPieces() = runTest {
        val apple = product("Jablko")
        val milk = product("Mléko")
        event(apple, THROWN, 2)
        event(milk, THROWN, 1)
        event(milk, THROWN, 3)
        event(apple, EATEN, 50)

        assertEquals(listOf("Mléko:4", "Jablko:2"), top(from))
    }

    @Test
    fun equalCountsAreOrderedByNameIgnoringCase() = runTest {
        for (name in listOf("Rohlík", "banán", "Ananas")) event(product(name), THROWN, 2)

        assertEquals(listOf("Ananas:2", "banán:2", "Rohlík:2"), top(from))
    }

    @Test
    fun topKeepsOnlyTheFirstOnes() = runTest {
        for (count in 1..6) event(product("P$count"), THROWN, count)

        assertEquals(listOf("P6:6", "P5:5", "P4:4", "P3:3", "P2:2"), top(from))
    }

    @Test
    fun topUsesTheSamePeriod() = runTest {
        val milk = product("Mléko")
        val bread = product("Chléb")
        event(milk, THROWN, 1, at = from)
        event(milk, THROWN, 10, at = justBefore)
        event(bread, THROWN, 5, at = justBefore)

        assertEquals(listOf("Mléko:1"), top(from))
        assertEquals(listOf("Mléko:11", "Chléb:5"), top(null))
    }

    @Test
    fun productsWithTheSameNameStaySeparate() = runTest {
        event(product("Jogurt"), THROWN, 3)
        event(product("Jogurt"), THROWN, 1)

        assertEquals(listOf("Jogurt:3", "Jogurt:1"), top(from))
    }
}
