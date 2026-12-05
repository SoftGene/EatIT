package cz.ap7mt.eatit.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import cz.ap7mt.eatit.domain.model.ConsumptionKind
import java.time.Instant

/**
 * History of pieces that left the inventory: the source of the statistics.
 * It points to the product, not to the batch, because the batch may be gone.
 */
@Entity(
    tableName = "consumption_events",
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
data class ConsumptionEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val kind: ConsumptionKind,
    val count: Int,
    val at: Instant,
)
