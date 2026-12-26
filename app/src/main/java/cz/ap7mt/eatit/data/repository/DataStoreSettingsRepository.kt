package cz.ap7mt.eatit.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import cz.ap7mt.eatit.domain.model.Settings
import cz.ap7mt.eatit.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate
import javax.inject.Inject

class DataStoreSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    override val settings: Flow<Settings> = dataStore.data
        // A damaged or unreadable file must not crash the app: fall back to defaults.
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { prefs ->
            Settings(
                notificationsEnabled = prefs[NOTIFICATIONS_ENABLED] ?: false,
                thresholdDays = prefs[EXPIRY_THRESHOLD_DAYS] ?: Settings.DEFAULT_THRESHOLD_DAYS,
                lastDigestDay = prefs[LAST_DIGEST_EPOCH_DAY]?.let(LocalDate::ofEpochDay),
            )
        }

    override suspend fun setThresholdDays(days: Int) {
        require(days in Settings.THRESHOLD_OPTIONS) { "Unsupported threshold: $days" }
        dataStore.edit { prefs -> prefs[EXPIRY_THRESHOLD_DAYS] = days }
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[NOTIFICATIONS_ENABLED] = enabled }
    }

    override suspend fun setLastDigestDay(day: LocalDate) {
        dataStore.edit { prefs -> prefs[LAST_DIGEST_EPOCH_DAY] = day.toEpochDay() }
    }

    private companion object {
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val EXPIRY_THRESHOLD_DAYS = intPreferencesKey("expiry_threshold_days")
        val LAST_DIGEST_EPOCH_DAY = longPreferencesKey("last_digest_epoch_day")
    }
}
