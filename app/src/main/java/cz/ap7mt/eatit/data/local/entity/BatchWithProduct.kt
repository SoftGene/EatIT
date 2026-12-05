package cz.ap7mt.eatit.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

/** A batch row together with its product row, loaded by Room in one transaction. */
data class BatchWithProduct(
    @Embedded val batch: BatchEntity,
    @Relation(parentColumn = "productId", entityColumn = "id")
    val product: ProductEntity,
)
