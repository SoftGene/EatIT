package cz.ap7mt.eatit.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import cz.ap7mt.eatit.data.local.entity.ShoppingItemEntity

/** The shopping list. An abstract class for the same reason as [BatchDao]: a transaction needs a body. */
@Dao
abstract class ShoppingDao {

    @Query("SELECT EXISTS(SELECT 1 FROM shopping_items WHERE productId = :productId AND checked = 0)")
    abstract suspend fun hasUnchecked(productId: Long): Boolean

    @Insert
    abstract suspend fun insert(item: ShoppingItemEntity): Long

    /**
     * Adds a product unless it is already on the list and not bought. The check and the insert
     * are one transaction, so two quick taps cannot add it twice. Returns true when it was added.
     */
    @Transaction
    open suspend fun addProduct(item: ShoppingItemEntity): Boolean {
        if (item.productId != null && hasUnchecked(item.productId)) return false
        insert(item)
        return true
    }
}
