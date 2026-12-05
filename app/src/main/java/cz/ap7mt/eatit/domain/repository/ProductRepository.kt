package cz.ap7mt.eatit.domain.repository

import cz.ap7mt.eatit.domain.model.Product

/** The local product catalogue. */
interface ProductRepository {

    suspend fun getById(id: Long): Product?

    suspend fun findByBarcode(barcode: String): Product?

    /** A product typed in by hand earlier under the same name, if there is one. */
    suspend fun findManualByName(name: String): Product?

    /** Up to a few products whose name contains [query], for suggestions. */
    suspend fun search(query: String): List<Product>

    /** Adds a product typed in by hand and returns it with its new id. */
    suspend fun createManual(name: String, barcode: String?): Product
}
