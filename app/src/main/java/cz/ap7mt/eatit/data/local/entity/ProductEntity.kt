package cz.ap7mt.eatit.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import cz.ap7mt.eatit.domain.model.ProductSource
import java.time.Instant

/** Row of the product catalogue. Products are never deleted: history points to them. */
@Entity(
    tableName = "products",
    indices = [Index(value = ["barcode"], unique = true)],
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val barcode: String?,
    val name: String,
    val brand: String?,
    val imageUrl: String?,
    val source: ProductSource,
    val createdAt: Instant,
)
