package cz.ap7mt.eatit.domain.repository

/** The shopping list. */
interface ShoppingRepository {

    /** True when the product is on the list and not bought yet. */
    suspend fun hasUnchecked(productId: Long): Boolean

    /**
     * Puts a catalogue product on the list. Returns false when it is already
     * there and not bought yet: the list never gets the same product twice.
     */
    suspend fun addProduct(productId: Long, name: String): Boolean
}
