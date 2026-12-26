package cz.ap7mt.eatit.ui.stats

import androidx.lifecycle.SavedStateHandle
import cz.ap7mt.eatit.domain.model.Stats
import cz.ap7mt.eatit.domain.model.StatsPeriod
import cz.ap7mt.eatit.testing.FakeStatsRepository
import cz.ap7mt.eatit.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val recent = Stats(eaten = 3, thrown = 1)
    private val all = Stats(eaten = 30, thrown = 10)
    private val repository = FakeStatsRepository().apply {
        stats.getValue(StatsPeriod.LAST_30_DAYS).value = recent
        stats.getValue(StatsPeriod.ALL).value = all
    }

    private fun TestScope.viewModel(savedState: SavedStateHandle = SavedStateHandle()): StatsViewModel {
        val viewModel = StatsViewModel(repository, savedState)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        return viewModel
    }

    @Test
    fun startsWithLastThirtyDays() = runTest {
        assertEquals(StatsUiState(isLoading = false, StatsPeriod.LAST_30_DAYS, recent), viewModel().uiState.value)
    }

    @Test
    fun switchingPeriodShowsItsNumbers() = runTest {
        val vm = viewModel()

        vm.setPeriod(StatsPeriod.ALL)

        assertEquals(StatsUiState(isLoading = false, StatsPeriod.ALL, all), vm.uiState.value)
    }

    @Test
    fun newConsumptionUpdatesNumbers() = runTest {
        val vm = viewModel()

        repository.stats.getValue(StatsPeriod.LAST_30_DAYS).value = Stats(eaten = 4, thrown = 1)

        assertEquals(4, vm.uiState.value.stats.eaten)
    }

    @Test
    fun periodIsRestoredAfterProcessDeath() = runTest {
        val savedState = SavedStateHandle()
        viewModel(savedState).setPeriod(StatsPeriod.ALL)

        assertEquals(StatsPeriod.ALL, viewModel(savedState).uiState.value.period)
    }
}
