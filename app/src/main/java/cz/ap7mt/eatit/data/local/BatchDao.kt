package cz.ap7mt.eatit.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import cz.ap7mt.eatit.data.local.entity.BatchEntity
import cz.ap7mt.eatit.data.local.entity.BatchWithProduct
import cz.ap7mt.eatit.data.local.entity.ConsumptionEventEntity
import cz.ap7mt.eatit.domain.model.ConsumptionKind
import cz.ap7mt.eatit.domain.model.Location
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

/**
 * Batches and the consumption history. An abstract class, not an interface,
 * so that multi-step operations can have a body and run in one transaction.
 */
@Dao
abstract class BatchDao {

    @Transaction
    @Query("SELECT * FROM batches")
    abstract fun observeAll(): Flow<List<BatchWithProduct>>

    @Transaction
    @Query("SELECT * FROM batches WHERE id = :id")
    abstract fun observeById(id: Long): Flow<BatchWithProduct?>

    @Query("SELECT * FROM batches WHERE id = :id")
    abstract suspend fun findById(id: Long): BatchEntity?

    /** `IS` instead of `=` so that two missing dates (NULL) also match. */
    @Query(
        "SELECT * FROM batches WHERE productId = :productId AND location = :location " +
            "AND expiryDate IS :expiryDate LIMIT 1"
    )
    abstract suspend fun findMatching(productId: Long, location: Location, expiryDate: LocalDate?): BatchEntity?

    @Insert
    abstract suspend fun insert(batch: BatchEntity): Long

    @Query("UPDATE batches SET count = :count WHERE id = :id")
    abstract suspend fun updateCount(id: Long, count: Int)

    @Query("UPDATE batches SET location = :location, count = :count, expiryDate = :expiryDate WHERE id = :id")
    abstract suspend fun updateDetails(id: Long, location: Location, count: Int, expiryDate: LocalDate?)

    @Query("DELETE FROM batches WHERE id = :id")
    abstract suspend fun deleteById(id: Long)

    @Query("UPDATE shopping_items SET checked = 1 WHERE productId = :productId")
    abstract suspend fun checkOffShopping(productId: Long)

    @Insert
    abstract suspend fun insertEvent(event: ConsumptionEventEntity)

    /**
     * Saves a new batch. If a batch of the same product with the same place and
     * expiry date exists, its count grows instead. Returns the id of the batch.
     */
    @Transaction
    open suspend fun addOrMerge(batch: BatchEntity): Long {
        val existing = findMatching(batch.productId, batch.location, batch.expiryDate)
        return if (existing == null) {
            insert(batch)
        } else {
            updateCount(existing.id, existing.count + batch.count)
            existing.id
        }
    }

    /**
     * New pieces are at home: saves the batch and marks its product as bought on the shopping list.
     * One transaction, so a saved batch never leaves its product waiting to be bought.
     */
    @Transaction
    open suspend fun restock(batch: BatchEntity): Long {
        val id = addOrMerge(batch)
        checkOffShopping(batch.productId)
        return id
    }

    /**
     * Takes up to [count] pieces out of a batch and records them in the history.
     * A batch that reaches zero is deleted. Returns the pieces left, or null when
     * the batch does not exist.
     */
    @Transaction
    open suspend fun consume(batchId: Long, count: Int, kind: ConsumptionKind, at: Instant): Int? {
        val batch = findById(batchId) ?: return null
        val taken = count.coerceIn(1, batch.count)
        insertEvent(ConsumptionEventEntity(productId = batch.productId, kind = kind, count = taken, at = at))
        val left = batch.count - taken
        if (left == 0) deleteById(batchId) else updateCount(batchId, left)
        return left
    }
}
