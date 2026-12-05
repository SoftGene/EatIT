package cz.ap7mt.eatit.domain.expiry

import cz.ap7mt.eatit.domain.model.Batch
import cz.ap7mt.eatit.domain.model.ExpiryStatus
import java.time.LocalDate

/**
 * Content of the daily notification. The notification layer turns it into text
 * with string resources ("Dnes končí: …", "Brzy končí: …", "+2 další").
 */
data class Digest(
    val endingToday: List<String>,
    val endingSoon: List<String>,
    val moreCount: Int,
)

object DigestBuilder {
    const val MAX_ITEMS = 5

    /** Null when nothing ends today or soon: then no notification is shown. */
    fun build(batches: List<Batch>, today: LocalDate, thresholdDays: Int): Digest? {
        val endingSoon = batches
            .map { batch -> batch to expiryStatus(batch.expiryDate, today, thresholdDays) }
            .filter { (_, status) -> status == ExpiryStatus.TODAY || status == ExpiryStatus.SOON }
            .sortedWith(
                compareBy<Pair<Batch, ExpiryStatus>>(
                    { it.second },
                    { it.first.expiryDate },
                    { it.first.product.name },
                )
            )
        if (endingSoon.isEmpty()) return null

        val shown = endingSoon.take(MAX_ITEMS)
        return Digest(
            endingToday = shown.filter { it.second == ExpiryStatus.TODAY }.map { label(it.first) },
            endingSoon = shown.filter { it.second == ExpiryStatus.SOON }.map { label(it.first) },
            moreCount = endingSoon.size - shown.size,
        )
    }

    private fun label(batch: Batch): String =
        if (batch.count > 1) "${batch.product.name} ×${batch.count}" else batch.product.name
}
