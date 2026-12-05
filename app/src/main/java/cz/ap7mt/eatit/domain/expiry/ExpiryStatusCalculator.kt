package cz.ap7mt.eatit.domain.expiry

import cz.ap7mt.eatit.domain.model.ExpiryStatus
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Expiry status of a batch (spec, section 8).
 *
 * @param thresholdDays how many days ahead counts as "soon" (setting, 1–5)
 */
fun expiryStatus(expiryDate: LocalDate?, today: LocalDate, thresholdDays: Int): ExpiryStatus {
    if (expiryDate == null) return ExpiryStatus.NO_DATE
    val days = ChronoUnit.DAYS.between(today, expiryDate)
    return when {
        days < 0 -> ExpiryStatus.EXPIRED
        days == 0L -> ExpiryStatus.TODAY
        days <= thresholdDays -> ExpiryStatus.SOON
        else -> ExpiryStatus.OK
    }
}
