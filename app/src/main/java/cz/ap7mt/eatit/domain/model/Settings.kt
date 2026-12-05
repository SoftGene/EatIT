package cz.ap7mt.eatit.domain.model

/** User settings stored on the device. */
data class Settings(
    val notificationsEnabled: Boolean = false,
    val thresholdDays: Int = DEFAULT_THRESHOLD_DAYS,
) {
    companion object {
        const val DEFAULT_THRESHOLD_DAYS = 2

        /** Values offered for "warn N days ahead". */
        val THRESHOLD_OPTIONS = listOf(1, 2, 3, 5)
    }
}
