package cz.ap7mt.eatit.data.repository

import cz.ap7mt.eatit.data.local.ProductDao
import cz.ap7mt.eatit.data.local.entity.ProductEntity
import cz.ap7mt.eatit.data.local.toDomain
import cz.ap7mt.eatit.domain.model.Product
import cz.ap7mt.eatit.domain.model.ProductSource
import cz.ap7mt.eatit.domain.repository.ProductRepository
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

class RoomProductRepository @Inject constructor(
    private val dao: ProductDao,
    private val clock: Clock,
) : ProductRepository {

    override suspend fun getById(id: Long): Product? = dao.findById(id)?.toDomain()

    override suspend fun findByBarcode(barcode: String): Product? = dao.findByBarcode(barcode)?.toDomain()

    override suspend fun findManualByName(name: String): Product? = dao.findManualByName(name)?.toDomain()

    override suspend fun search(query: String): List<Product> =
        dao.search(query, limit = SUGGESTION_LIMIT).map { it.toDomain() }

    override suspend fun createManual(name: String, barcode: String?): Product {
        val entity = ProductEntity(
            barcode = barcode,
            name = name,
            brand = null,
            imageUrl = null,
            source = ProductSource.MANUAL,
            createdAt = Instant.now(clock),
        )
        val id = dao.insert(entity)
        return entity.copy(id = id).toDomain()
    }

    private companion object {
        const val SUGGESTION_LIMIT = 5
    }
}
