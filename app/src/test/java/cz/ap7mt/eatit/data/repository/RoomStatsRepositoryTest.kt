package cz.ap7mt.eatit.data.repository

import cz.ap7mt.eatit.data.local.KindTotal
import cz.ap7mt.eatit.data.local.StatsDao
import cz.ap7mt.eatit.data.local.ThrownTotal
import cz.ap7mt.eatit.domain.model.ConsumptionKind
import cz.ap7mt.eatit.domain.model.Stats
import cz.ap7mt.eatit.domain.model.StatsPeriod
import cz.ap7mt.eatit.domain.model.ThrownProduct
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class RoomStatsRepositoryTest {

    /** Answers with fixed rows and remembers what it was asked for. */
    private class FakeStatsDao : StatsDao {
        var totals = listOf(KindTotal(ConsumptionKind.THROWN, 2), KindTotal(ConsumptionKind.EATEN, 6))
        val totalsFrom = mutableListOf<Instant?>()
        val topFrom = mutableListOf<Instant?>()
        val limits = mutableListOf<Int>()

        override fun observeTotals(from: Instant?): Flow<List<KindTotal>> {
            totalsFrom += from
            return flowOf(totals)
        }

        override fun observeTopThrown(from: Instant?, limit: Int): Flow<List<ThrownTotal>> {
            topFrom += from
            limits += limit
            return flowOf(listOf(ThrownTotal(productId = 7, name = "Jogurt", total = 2)))
        }
    }

    private class MovingClock(var now: Instant) : Clock() {
        override fun instant(): Instant = now
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
    }

    private val dao = FakeStatsDao()
    private val clock = MovingClock(Instant.parse("2026-12-31T10:15:00Z"))
    private val repository = RoomStatsRepository(dao, clock)

    @Test
    fun rowsBecomeStats() = runTest {
        assertEquals(
            Stats(eaten = 6, thrown = 2, topThrown = listOf(ThrownProduct(7, "Jogurt", 2))),
            repository.observeStats(StatsPeriod.ALL).first(),
        )
    }

    @Test
    fun missingKindIsZero() = runTest {
        dao.totals = listOf(KindTotal(ConsumptionKind.EATEN, 6))

        val stats = repository.observeStats(StatsPeriod.ALL).first()

        assertEquals(6, stats.eaten)
        assertEquals(0, stats.thrown)
    }

    @Test
    fun thirtyDaysAreCountedBackFromNow() = runTest {
        repository.observeStats(StatsPeriod.LAST_30_DAYS).first()

        val from = Instant.parse("2026-12-01T10:15:00Z")
        assertEquals(listOf<Instant?>(from), dao.totalsFrom)
        assertEquals(listOf<Instant?>(from), dao.topFrom)
        assertEquals(listOf(5), dao.limits)
    }

    @Test
    fun allTimeHasNoLimit() = runTest {
        repository.observeStats(StatsPeriod.ALL).first()

        assertEquals(listOf<Instant?>(null), dao.totalsFrom)
        assertEquals(listOf<Instant?>(null), dao.topFrom)
    }

    @Test
    fun periodMovesWhenScreenIsOpenedAgain() = runTest {
        val stats = repository.observeStats(StatsPeriod.LAST_30_DAYS)
        stats.first()
        clock.now = Instant.parse("2027-01-01T10:15:00Z")
        stats.first()

        assertEquals(Instant.parse("2026-12-02T10:15:00Z"), dao.totalsFrom.last())
    }
}
