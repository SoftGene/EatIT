package cz.ap7mt.eatit.data.repository

import cz.ap7mt.eatit.data.local.ProductDao
import cz.ap7mt.eatit.data.local.entity.ProductEntity
import cz.ap7mt.eatit.data.local.toDomain
import cz.ap7mt.eatit.data.remote.OpenFoodFactsApi
import cz.ap7mt.eatit.data.remote.toProduct
import cz.ap7mt.eatit.domain.model.Product
import cz.ap7mt.eatit.domain.model.ProductLookup
import cz.ap7mt.eatit.domain.model.ProductSource
import cz.ap7mt.eatit.domain.repository.ProductRepository
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

class RoomProductRepository @Inject constructor(
    private val dao: ProductDao,
    private val api: OpenFoodFactsApi,
    private val clock: Clock,
) : ProductRepository {

    override suspend fun getById(id: Long): Product? = dao.findById(id)?.toDomain()

    override suspend fun findByBarcode(barcode: String): Product? = dao.findByBarcode(barcode)?.toDomain()

    override suspend fun lookUp(barcode: String): ProductLookup {
        dao.findByBarcode(barcode)?.let { return ProductLookup.Found(it.toDomain()) }

        val response = try {
            api.getProduct(barcode)
        } catch (e: HttpException) {
            return when (e.code()) {
                HTTP_NOT_FOUND -> ProductLookup.NotFound
                HTTP_TOO_MANY_REQUESTS -> ProductLookup.RateLimited
                else -> ProductLookup.ServerError
            }
        } catch (_: SerializationException) {
            return ProductLookup.ParseError
        } catch (_: IOException) {
            // No network, refused connection, timeout. Coroutine cancellation is not an IOException
            // and goes through.
            return ProductLookup.NoConnection
        }

        val product = response.toProduct(barcode) ?: return ProductLookup.NotFound
        return ProductLookup.Found(save(product))
    }

    /** Saves a product from OFF; if the same barcode was saved meanwhile, that row wins. */
    private suspend fun save(product: Product): Product {
        val entity = ProductEntity(
            barcode = product.barcode,
            name = product.name,
            brand = product.brand,
            imageUrl = product.imageUrl,
            source = product.source,
            createdAt = Instant.now(clock),
        )
        val id = dao.insertIfAbsent(entity)
        return if (id == -1L) dao.findByBarcode(product.barcode!!)!!.toDomain() else entity.copy(id = id).toDomain()
    }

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
        const val HTTP_NOT_FOUND = 404
        const val HTTP_TOO_MANY_REQUESTS = 429
    }
}
