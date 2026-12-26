package cz.ap7mt.eatit.domain.repository

import cz.ap7mt.eatit.domain.model.Batch
import cz.ap7mt.eatit.domain.model.ConsumptionKind
import cz.ap7mt.eatit.domain.model.Location
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Batches in the inventory and taking pieces out of them. */
interface InventoryRepository {

    /** All batches; emits again after every change. */
    fun observeBatches(): Flow<List<Batch>>

    /** One batch, or null once it has been deleted. */
    fun observeBatch(id: Long): Flow<Batch?>

    /**
     * Adds pieces; merges with a batch of the same product, place and date. The product is checked
     * off on the shopping list. Returns the batch id.
     */
    suspend fun addBatch(productId: Long, location: Location, count: Int, expiryDate: LocalDate?): Long

    /** Corrects a batch. Nothing new was bought, so the shopping list stays as it is. */
    suspend fun updateBatch(id: Long, location: Location, count: Int, expiryDate: LocalDate?)

    /** Takes pieces out and records them in the history. Returns the pieces left, null if no batch. */
    suspend fun consume(batchId: Long, count: Int, kind: ConsumptionKind): Int?

    /** Removes a batch added by mistake, without history. */
    suspend fun deleteBatch(id: Long)
}
