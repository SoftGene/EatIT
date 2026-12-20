package cz.ap7mt.eatit.testing

import cz.ap7mt.eatit.data.local.ProductDao
import cz.ap7mt.eatit.data.local.entity.ProductEntity

/** The product table in a list, with the unique barcode index Room would enforce. */
class FakeProductDao : ProductDao {

    val rows = mutableListOf<ProductEntity>()

    override suspend fun insert(product: ProductEntity): Long {
        check(product.barcode == null || rows.none { it.barcode == product.barcode }) { "UNIQUE constraint failed" }
        val id = rows.size + 1L
        rows += product.copy(id = id)
        return id
    }

    override suspend fun insertIfAbsent(product: ProductEntity): Long =
        if (product.barcode != null && rows.any { it.barcode == product.barcode }) -1 else insert(product)

    override suspend fun findById(id: Long): ProductEntity? = rows.find { it.id == id }

    override suspend fun findByBarcode(barcode: String): ProductEntity? = rows.find { it.barcode == barcode }

    override suspend fun findManualByName(name: String): ProductEntity? =
        rows.find { it.barcode == null && it.name.equals(name, ignoreCase = true) }

    override suspend fun search(query: String, limit: Int): List<ProductEntity> =
        rows.filter { it.name.contains(query, ignoreCase = true) }.take(limit)
}
