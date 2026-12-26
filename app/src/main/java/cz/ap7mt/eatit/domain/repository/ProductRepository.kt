package cz.ap7mt.eatit.domain.repository

import cz.ap7mt.eatit.domain.model.Product
import cz.ap7mt.eatit.domain.model.ProductLookup

/** The local product catalogue. */
interface ProductRepository {

    suspend fun getById(id: Long): Product?

    suspend fun findByBarcode(barcode: String): Product?

    /**
     * The product for a scanned or typed barcode: the catalogue first (works offline),
     * then Open Food Facts; a product found there is saved to the catalogue.
     */
    suspend fun lookUp(barcode: String): ProductLookup

    /** A product typed in by hand earlier under the same name, if there is one. */
    suspend fun findManualByName(name: String): Product?

    /** Up to a few products whose name contains [query], for suggestions. */
    suspend fun search(query: String): List<Product>

    /** Adds a product typed in by hand and returns it with its new id. */
    suspend fun createManual(name: String, barcode: String?): Product
}

private const val MIN_SUGGESTION_QUERY = 2

/** Suggestions under a name field: nothing until two characters are typed. */
suspend fun ProductRepository.suggestionsFor(typed: String): List<Product> {
    val query = typed.trim()
    return if (query.length < MIN_SUGGESTION_QUERY) emptyList() else search(query)
}
