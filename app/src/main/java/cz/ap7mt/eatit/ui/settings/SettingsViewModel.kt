package cz.ap7mt.eatit.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.ap7mt.eatit.domain.model.Settings
import cz.ap7mt.eatit.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val isLoading: Boolean = true,
    val thresholdDays: Int = Settings.DEFAULT_THRESHOLD_DAYS,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    // DataStore is the single source of truth: the screen shows what is stored,
    // and a choice goes to DataStore and comes back through this flow.
    val uiState: StateFlow<SettingsUiState> = settingsRepository.settings
        .map { SettingsUiState(isLoading = false, thresholdDays = it.thresholdDays) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = SettingsUiState(),
        )

    /** One of [Settings.THRESHOLD_OPTIONS]. */
    fun setThresholdDays(days: Int) {
        viewModelScope.launch { settingsRepository.setThresholdDays(days) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
