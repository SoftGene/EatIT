package cz.ap7mt.eatit.domain.repository

import cz.ap7mt.eatit.domain.model.Settings
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface SettingsRepository {

    /** Current settings; emits again after every change. */
    val settings: Flow<Settings>

    /** One of [Settings.THRESHOLD_OPTIONS]. */
    suspend fun setThresholdDays(days: Int)

    suspend fun setNotificationsEnabled(enabled: Boolean)

    /** Remembers that the digest of [day] was shown, so it is not shown twice. */
    suspend fun setLastDigestDay(day: LocalDate)
}
