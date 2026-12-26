package cz.ap7mt.eatit.domain.repository

import cz.ap7mt.eatit.domain.model.ShoppingItem
import kotlinx.coroutines.flow.Flow

/** The shopping list. */
interface ShoppingRepository {

    /** Items to buy first, then the bought ones; the newest on top in both groups. */
    fun observeItems(): Flow<List<ShoppingItem>>

    /** True when the product is on the list and not bought yet. */
    suspend fun hasUnchecked(productId: Long): Boolean

    /**
     * Puts a catalogue product on the list. Returns false when it is already
     * there and not bought yet: the list never gets the same product twice.
     */
    suspend fun addProduct(productId: Long, name: String): Boolean

    /** Puts free text on the list, without a link to the catalogue. */
    suspend fun addText(name: String)

    /** "Koupeno" on or off. */
    suspend fun setChecked(id: Long, checked: Boolean)

    /** "Smazat koupené". */
    suspend fun deleteChecked()
}
