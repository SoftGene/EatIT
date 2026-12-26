package cz.ap7mt.eatit.data.repository

import cz.ap7mt.eatit.data.local.StatsDao
import cz.ap7mt.eatit.domain.model.ConsumptionKind
import cz.ap7mt.eatit.domain.model.Stats
import cz.ap7mt.eatit.domain.model.StatsPeriod
import cz.ap7mt.eatit.domain.model.ThrownProduct
import cz.ap7mt.eatit.domain.repository.StatsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import java.time.Clock
import java.time.Duration
import javax.inject.Inject

class RoomStatsRepository @Inject constructor(
    private val dao: StatsDao,
    private val clock: Clock,
) : StatsRepository {

    override fun observeStats(period: StatsPeriod): Flow<Stats> = flow {
        // Inside flow {}: "now" is read each time the screen starts watching, not once.
        val from = when (period) {
            StatsPeriod.LAST_30_DAYS -> clock.instant().minus(RECENT)
            StatsPeriod.ALL -> null
        }
        emitAll(
            combine(dao.observeTotals(from), dao.observeTopThrown(from, TOP_LIMIT)) { totals, top ->
                Stats(
                    eaten = totals.find { it.kind == ConsumptionKind.EATEN }?.total ?: 0,
                    thrown = totals.find { it.kind == ConsumptionKind.THROWN }?.total ?: 0,
                    topThrown = top.map { ThrownProduct(it.productId, it.name, it.total) },
                )
            }
        )
    }

    private companion object {
        val RECENT: Duration = Duration.ofDays(30)
        const val TOP_LIMIT = 5
    }
}
