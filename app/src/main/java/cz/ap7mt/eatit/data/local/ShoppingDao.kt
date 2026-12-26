package cz.ap7mt.eatit.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import cz.ap7mt.eatit.data.local.entity.ShoppingItemEntity
import kotlinx.coroutines.flow.Flow

/** The shopping list. An abstract class for the same reason as [BatchDao]: a transaction needs a body. */
@Dao
abstract class ShoppingDao {

    /** To buy first, then bought; the newest on top in both groups. */
    @Query("SELECT * FROM shopping_items ORDER BY checked, createdAt DESC, id DESC")
    abstract fun observeAll(): Flow<List<ShoppingItemEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM shopping_items WHERE productId = :productId AND checked = 0)")
    abstract suspend fun hasUnchecked(productId: Long): Boolean

    @Insert
    abstract suspend fun insert(item: ShoppingItemEntity): Long

    @Query("UPDATE shopping_items SET checked = :checked WHERE id = :id")
    abstract suspend fun setChecked(id: Long, checked: Boolean)

    @Query("DELETE FROM shopping_items WHERE checked = 1")
    abstract suspend fun deleteChecked()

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
