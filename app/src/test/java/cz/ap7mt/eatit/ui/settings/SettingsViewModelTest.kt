package cz.ap7mt.eatit.ui.settings

import cz.ap7mt.eatit.domain.model.Settings
import cz.ap7mt.eatit.testing.FakeSettingsRepository
import cz.ap7mt.eatit.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settings = FakeSettingsRepository()

    private fun TestScope.viewModel(): SettingsViewModel {
        val viewModel = SettingsViewModel(settings)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        return viewModel
    }

    @Test
    fun showsStoredThreshold() = runTest {
        settings.state.value = Settings(thresholdDays = 5)

        val state = viewModel().uiState.value

        assertFalse(state.isLoading)
        assertEquals(5, state.thresholdDays)
    }

    @Test
    fun choosingThresholdStoresIt() = runTest {
        val vm = viewModel()

        vm.setThresholdDays(3)

        assertEquals(3, settings.state.value.thresholdDays)
        assertEquals(3, vm.uiState.value.thresholdDays)
    }
}
