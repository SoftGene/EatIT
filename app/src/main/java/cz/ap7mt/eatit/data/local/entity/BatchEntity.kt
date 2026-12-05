package cz.ap7mt.eatit.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import cz.ap7mt.eatit.domain.model.Location
import java.time.Instant
import java.time.LocalDate

/** Pieces of one product in one place with one expiry date. A batch with 0 pieces is deleted. */
@Entity(
    tableName = "batches",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index(value = ["productId"])],
)
data class BatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val location: Location,
    val count: Int,
    val expiryDate: LocalDate?,
    val addedAt: Instant,
)
