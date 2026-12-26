package cz.ap7mt.eatit.ui.settings

import cz.ap7mt.eatit.domain.model.Settings
import cz.ap7mt.eatit.testing.FakeDigestNotifier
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
    private val notifier = FakeDigestNotifier()

    private fun TestScope.viewModel(): SettingsViewModel {
        val viewModel = SettingsViewModel(settings, notifier)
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

    @Test
    fun digestIsOffUntilTheUserWantsIt() = runTest {
        assertEquals(DigestSwitch.OFF, viewModel().uiState.value.digest)
    }

    @Test
    fun blockedNotificationsDoNotMatterWhileTheDigestIsOff() = runTest {
        notifier.allowed = false

        assertEquals(DigestSwitch.OFF, viewModel().uiState.value.digest)
    }

    @Test
    fun turningTheDigestOnAndOffStoresIt() = runTest {
        val vm = viewModel()

        vm.setNotificationsEnabled(true)
        assertEquals(DigestSwitch.ON, vm.uiState.value.digest)
        assertEquals(Settings(notificationsEnabled = true), settings.state.value)

        vm.setNotificationsEnabled(false)
        assertEquals(DigestSwitch.OFF, vm.uiState.value.digest)
        assertEquals(Settings(notificationsEnabled = false), settings.state.value)
    }

    @Test
    fun refusedPermissionBlocksTheDigest() = runTest {
        val vm = viewModel()

        notifier.allowed = false
        vm.setNotificationsEnabled(true)

        assertEquals(DigestSwitch.BLOCKED, vm.uiState.value.digest)
    }

    @Test
    fun permissionRevokedLaterIsSeenOnReturn() = runTest {
        settings.state.value = Settings(notificationsEnabled = true)
        val vm = viewModel()
        assertEquals(DigestSwitch.ON, vm.uiState.value.digest)

        notifier.allowed = false
        vm.refreshNotificationAccess()

        assertEquals(DigestSwitch.BLOCKED, vm.uiState.value.digest)
    }

    @Test
    fun permissionGivenInSystemSettingsTurnsTheDigestOn() = runTest {
        settings.state.value = Settings(notificationsEnabled = true)
        notifier.allowed = false
        val vm = viewModel()
        assertEquals(DigestSwitch.BLOCKED, vm.uiState.value.digest)

        notifier.allowed = true
        vm.refreshNotificationAccess()

        assertEquals(DigestSwitch.ON, vm.uiState.value.digest)
    }
}
