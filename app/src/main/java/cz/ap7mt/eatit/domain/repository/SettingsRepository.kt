package cz.ap7mt.eatit.domain.repository

import cz.ap7mt.eatit.domain.model.Settings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {

    /** Current settings; emits again after every change. */
    val settings: Flow<Settings>

    /** One of [Settings.THRESHOLD_OPTIONS]. */
    suspend fun setThresholdDays(days: Int)
}
