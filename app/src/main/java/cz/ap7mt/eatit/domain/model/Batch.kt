package cz.ap7mt.eatit.domain.model

import java.time.Instant
import java.time.LocalDate

/**
 * Pieces of one product with the same storage place and expiry date.
 * A batch always has count >= 1; a batch that reaches zero is deleted.
 */
data class Batch(
    val id: Long,
    val product: Product,
    val location: Location,
    val count: Int,
    val expiryDate: LocalDate?,
    val addedAt: Instant,
)
