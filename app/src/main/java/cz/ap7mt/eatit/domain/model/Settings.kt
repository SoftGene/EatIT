package cz.ap7mt.eatit.domain.model

import java.time.LocalDate

/** User settings stored on the device. */
data class Settings(
    /** The user wants the daily digest. Whether Android lets the app show it is a separate question. */
    val notificationsEnabled: Boolean = false,
    val thresholdDays: Int = DEFAULT_THRESHOLD_DAYS,
    /** The last day the digest was shown, null before the first one. */
    val lastDigestDay: LocalDate? = null,
) {
    companion object {
        const val DEFAULT_THRESHOLD_DAYS = 2

        /** Values offered for "warn N days ahead". */
        val THRESHOLD_OPTIONS = listOf(1, 2, 3, 5)
    }
}
