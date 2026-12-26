package cz.ap7mt.eatit.ui.stats

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.ap7mt.eatit.domain.model.Stats
import cz.ap7mt.eatit.domain.model.StatsPeriod
import cz.ap7mt.eatit.domain.repository.StatsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class StatsUiState(
    val isLoading: Boolean = true,
    val period: StatsPeriod = StatsPeriod.LAST_30_DAYS,
    val stats: Stats = Stats(),
)

@HiltViewModel
class StatsViewModel @Inject constructor(
    statsRepository: StatsRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    // The period and its numbers change together: flatMapLatest drops the old query on a switch.
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<StatsUiState> = savedStateHandle
        .getStateFlow(KEY_PERIOD, StatsPeriod.LAST_30_DAYS.name)
        .map(StatsPeriod::valueOf)
        .flatMapLatest { period ->
            statsRepository.observeStats(period).map { StatsUiState(isLoading = false, period = period, stats = it) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = StatsUiState(),
        )

    fun setPeriod(period: StatsPeriod) {
        savedStateHandle[KEY_PERIOD] = period.name
    }

    private companion object {
        const val KEY_PERIOD = "stats_period"
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
