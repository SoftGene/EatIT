package cz.ap7mt.eatit.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import cz.ap7mt.eatit.data.local.entity.ProductEntity

@Dao
interface ProductDao {

    @Insert
    suspend fun insert(product: ProductEntity): Long

    /** Returns -1 instead of failing when a product with the same barcode is already there. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(product: ProductEntity): Long

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun findById(id: Long): ProductEntity?

    @Query("SELECT * FROM products WHERE barcode = :barcode")
    suspend fun findByBarcode(barcode: String): ProductEntity?

    /** A product typed in by hand earlier with the same name (case ignored for ASCII letters). */
    @Query("SELECT * FROM products WHERE barcode IS NULL AND name = :name COLLATE NOCASE LIMIT 1")
    suspend fun findManualByName(name: String): ProductEntity?

    /** Suggestions for the name field: products whose name contains [query]. */
    @Query("SELECT * FROM products WHERE name LIKE '%' || :query || '%' ORDER BY name COLLATE NOCASE LIMIT :limit")
    suspend fun search(query: String, limit: Int): List<ProductEntity>
}
