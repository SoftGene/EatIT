package cz.ap7mt.eatit.ui.settings

import android.Manifest
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.rule.GrantPermissionRule
import cz.ap7mt.eatit.MainActivity
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.di.FakeDigestNotifier
import cz.ap7mt.eatit.domain.model.Location
import cz.ap7mt.eatit.domain.repository.InventoryRepository
import cz.ap7mt.eatit.domain.repository.ProductRepository
import cz.ap7mt.eatit.domain.repository.SettingsRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import javax.inject.Inject

@HiltAndroidTest
class SettingsScreenTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    // With the permission already given, turning the digest on asks no question.
    @get:Rule(order = 1)
    val permissionRule: GrantPermissionRule =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            GrantPermissionRule.grant()
        }

    @get:Rule(order = 2)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var products: ProductRepository

    @Inject
    lateinit var inventory: InventoryRepository

    @Inject
    lateinit var settings: SettingsRepository

    @Inject
    lateinit var notifier: FakeDigestNotifier

    @Before
    fun inject() {
        hiltRule.inject()
    }

    private fun str(@StringRes id: Int): String = composeRule.activity.getString(id)

    private fun days(count: Int): String =
        composeRule.activity.resources.getQuantityString(R.plurals.settings_days, count, count)

    private val digestSwitch
        get() = composeRule.onNode(isToggleable() and hasText(str(R.string.settings_digest_title)))

    private fun waitForDigest(wanted: Boolean) = runBlocking {
        withTimeout(5_000) { settings.settings.first { it.notificationsEnabled == wanted } }
    }

    private fun openSettings() =
        composeRule.onNodeWithContentDescription(str(R.string.action_settings)).performClick()

    @Test
    fun defaultThresholdIsSelectedAndSourceIsShown() {
        openSettings()

        composeRule.onNodeWithText(days(2)).assertIsSelected()
        composeRule.onNodeWithText(str(R.string.settings_data_source)).assertIsDisplayed()
    }

    @Test
    fun digestIsTurnedOnAndOff() {
        openSettings()
        digestSwitch.assertIsOff()

        digestSwitch.performClick()
        waitForDigest(wanted = true)
        digestSwitch.assertIsOn()
        composeRule.onNodeWithText(str(R.string.settings_digest_blocked)).assertDoesNotExist()

        digestSwitch.performClick()
        waitForDigest(wanted = false)
        digestSwitch.assertIsOff()
    }

    @Test
    fun blockedNotificationsAreExplainedUntilTheUserAllowsThem() {
        notifier.allowed = false
        openSettings()
        composeRule.onNodeWithText(str(R.string.settings_digest_blocked)).assertDoesNotExist()

        digestSwitch.performClick()
        waitForDigest(wanted = true)
        digestSwitch.assertIsOff()
        composeRule.onNodeWithText(str(R.string.settings_digest_blocked)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.action_open_settings)).assertIsDisplayed()

        // The user leaves for the system settings, allows notifications and comes back.
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        notifier.allowed = true
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)

        digestSwitch.assertIsOn()
        composeRule.onNodeWithText(str(R.string.settings_digest_blocked)).assertDoesNotExist()
    }

    @Test
    fun longerThresholdMarksBatchAsSoon() {
        runBlocking {
            val cheese = products.createManual("Sýr", barcode = null)
            inventory.addBatch(cheese.id, Location.FRIDGE, count = 1, expiryDate = LocalDate.now().plusDays(4))
        }
        val inFourDays = composeRule.activity.resources.getQuantityString(R.plurals.status_in_days, 4, 4)
        composeRule.onNodeWithText("Sýr").assertIsDisplayed()
        composeRule.onNodeWithText(inFourDays, substring = true).assertDoesNotExist()

        openSettings()
        composeRule.onNodeWithText(days(5)).performClick()
        composeRule.onNodeWithContentDescription(str(R.string.action_back)).performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodes(hasText(inFourDays, substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
