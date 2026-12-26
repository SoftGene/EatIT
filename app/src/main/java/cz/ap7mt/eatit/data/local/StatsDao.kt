package cz.ap7mt.eatit.data.local

import androidx.room.Dao
import androidx.room.Query
import cz.ap7mt.eatit.domain.model.ConsumptionKind
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/** Sums over the consumption history. `from` is the oldest moment counted; null means everything. */
@Dao
interface StatsDao {

    /** Pieces per kind; a kind that never happened has no row. */
    @Query(
        "SELECT kind, SUM(count) AS total FROM consumption_events " +
            "WHERE :from IS NULL OR at >= :from GROUP BY kind"
    )
    fun observeTotals(from: Instant?): Flow<List<KindTotal>>

    /** The products with the most pieces thrown away; equal counts are ordered by name. */
    @Query(
        "SELECT products.id AS productId, products.name AS name, SUM(consumption_events.count) AS total " +
            "FROM consumption_events JOIN products ON products.id = consumption_events.productId " +
            "WHERE consumption_events.kind = 'THROWN' AND (:from IS NULL OR consumption_events.at >= :from) " +
            "GROUP BY products.id ORDER BY total DESC, products.name COLLATE NOCASE, products.id LIMIT :limit"
    )
    fun observeTopThrown(from: Instant?, limit: Int): Flow<List<ThrownTotal>>
}

data class KindTotal(val kind: ConsumptionKind, val total: Int)

data class ThrownTotal(val productId: Long, val name: String, val total: Int)
