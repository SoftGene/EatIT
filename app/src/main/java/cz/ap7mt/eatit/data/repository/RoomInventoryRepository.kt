package cz.ap7mt.eatit.data.repository

import cz.ap7mt.eatit.data.local.BatchDao
import cz.ap7mt.eatit.data.local.entity.BatchEntity
import cz.ap7mt.eatit.data.local.toDomain
import cz.ap7mt.eatit.domain.model.Batch
import cz.ap7mt.eatit.domain.model.ConsumptionKind
import cz.ap7mt.eatit.domain.model.Location
import cz.ap7mt.eatit.domain.repository.InventoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

class RoomInventoryRepository @Inject constructor(
    private val dao: BatchDao,
    private val clock: Clock,
) : InventoryRepository {

    override fun observeBatches(): Flow<List<Batch>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeBatch(id: Long): Flow<Batch?> =
        dao.observeById(id).map { it?.toDomain() }

    override suspend fun addBatch(productId: Long, location: Location, count: Int, expiryDate: LocalDate?): Long =
        dao.addOrMerge(
            BatchEntity(
                productId = productId,
                location = location,
                count = count,
                expiryDate = expiryDate,
                addedAt = Instant.now(clock),
            )
        )

    override suspend fun updateBatch(id: Long, location: Location, count: Int, expiryDate: LocalDate?) =
        dao.updateDetails(id, location, count, expiryDate)

    override suspend fun consume(batchId: Long, count: Int, kind: ConsumptionKind): Int? =
        dao.consume(batchId, count, kind, Instant.now(clock))

    override suspend fun deleteBatch(id: Long) = dao.deleteById(id)
}
