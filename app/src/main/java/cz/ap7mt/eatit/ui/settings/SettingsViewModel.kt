package cz.ap7mt.eatit.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.ap7mt.eatit.domain.expiry.DigestNotifier
import cz.ap7mt.eatit.domain.model.Settings
import cz.ap7mt.eatit.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The switch of the daily digest: what the user wants together with what Android allows. */
enum class DigestSwitch {
    OFF,
    ON,
    /** The user wants the digest, but notifications of the app are blocked in Android. */
    BLOCKED,
}

data class SettingsUiState(
    val isLoading: Boolean = true,
    val digest: DigestSwitch = DigestSwitch.OFF,
    val thresholdDays: Int = Settings.DEFAULT_THRESHOLD_DAYS,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val notifier: DigestNotifier,
) : ViewModel() {

    // Android does not announce a change of this; the screen asks again when it is resumed.
    private val isAllowed = MutableStateFlow(notifier.isAllowed())

    // DataStore is the single source of truth: the screen shows what is stored,
    // and a choice goes to DataStore and comes back through this flow.
    val uiState: StateFlow<SettingsUiState> =
        combine(settingsRepository.settings, isAllowed) { settings, isAllowed ->
            SettingsUiState(
                isLoading = false,
                digest = when {
                    !settings.notificationsEnabled -> DigestSwitch.OFF
                    isAllowed -> DigestSwitch.ON
                    else -> DigestSwitch.BLOCKED
                },
                thresholdDays = settings.thresholdDays,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = SettingsUiState(),
        )

    /** One of [Settings.THRESHOLD_OPTIONS]. */
    fun setThresholdDays(days: Int) {
        viewModelScope.launch { settingsRepository.setThresholdDays(days) }
    }

    /**
     * Stores what the user wants, also when Android has just refused the permission: the digest
     * starts by itself once the user allows notifications in the system settings.
     */
    fun setNotificationsEnabled(enabled: Boolean) {
        refreshNotificationAccess()
        viewModelScope.launch { settingsRepository.setNotificationsEnabled(enabled) }
    }

    /** The user could have changed it in the system settings. */
    fun refreshNotificationAccess() {
        isAllowed.value = notifier.isAllowed()
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
