package cz.ap7mt.eatit.ui.scanner

import android.Manifest
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.rule.GrantPermissionRule
import cz.ap7mt.eatit.MainActivity
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.di.FakeScannerCamera
import cz.ap7mt.eatit.domain.repository.InventoryRepository
import cz.ap7mt.eatit.testing.TextImages
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject

/** The form → the date scanner → back to the form, with a fake camera and the real ML Kit. */
@HiltAndroidTest
class ScanDateTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val cameraPermission: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.CAMERA)

    @get:Rule(order = 2)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var camera: FakeScannerCamera

    @Inject
    lateinit var inventory: InventoryRepository

    // The app uses the real clock here, so the date has to be in the future on any day.
    private val nextYear = LocalDate.now().year + 1
    private val march = LocalDate.of(nextYear, 3, 12)
    private val april = LocalDate.of(nextYear, 4, 25)

    @Before
    fun openFormWithName() {
        hiltRule.inject()
        composeRule.onNodeWithContentDescription(str(R.string.screen_add_batch)).performClick()
        composeRule.onNodeWithText(str(R.string.add_manually)).performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput("Jogurt")
        composeRule.onNodeWithContentDescription(str(R.string.form_increase)).performClick()
    }

    private fun str(@StringRes id: Int, vararg args: Any): String = composeRule.activity.getString(id, *args)

    private fun formatted(date: LocalDate): String {
        val locale = composeRule.activity.resources.configuration.locales[0]
        return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(date)
    }

    private fun openScanner() {
        composeRule.onNodeWithText(str(R.string.form_scan_date)).performScrollTo().performClick()
        composeRule.waitUntil(5_000) { camera.isOpen }
    }

    private fun show(date: LocalDate) =
        camera.show(TextImages.lines("Spotřebujte do:", DateTimeFormatter.ofPattern("dd.MM.yyyy").format(date)))

    private fun useFoundDate() {
        composeRule.onNodeWithText(str(R.string.action_use)).performClick()
        composeRule.waitUntil(5_000) { !camera.isOpen }
    }

    private fun assertFormShows(date: LocalDate) {
        composeRule.onNodeWithText(formatted(date)).assertIsDisplayed()
        composeRule.onNodeWithText("Jogurt").assertExists()
    }

    @Test
    fun scannedDateReturnsToFormAndIsSaved() {
        openScanner()
        show(march)
        useFoundDate()

        assertFormShows(march)
        composeRule.onNodeWithText(str(R.string.action_save)).performScrollTo().performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText(str(R.string.filter_all)).fetchSemanticsNodes().isNotEmpty()
        }

        val saved = runBlocking { inventory.observeBatches().first() }.single()
        assertEquals(march, saved.expiryDate)
        assertEquals(2, saved.count)
    }

    @Test
    fun foundDateAndDraftSurviveRotationOfScanner() {
        openScanner()
        show(march)

        composeRule.activityRule.scenario.recreate()
        composeRule.waitUntil(5_000) { camera.isOpen && camera.timesOpened == 2 }
        useFoundDate()

        assertFormShows(march)
    }

    @Test
    fun scannedDateIsTakenOnlyOnce() {
        openScanner()
        show(march)
        useFoundDate()
        // The user changes their mind: an old result must not bring the date back.
        composeRule.onNodeWithContentDescription(str(R.string.form_clear_date)).performClick()

        composeRule.activityRule.scenario.recreate()

        composeRule.onNodeWithText(str(R.string.form_pick_date)).assertIsDisplayed()
        composeRule.onNodeWithText(formatted(march)).assertDoesNotExist()
    }

    @Test
    fun secondScanReplacesTheDate() {
        openScanner()
        show(march)
        useFoundDate()

        openScanner()
        show(april)
        useFoundDate()

        assertFormShows(april)
    }

    @Test
    fun sameDateCanBeScannedAgainAfterClearing() {
        openScanner()
        show(march)
        useFoundDate()
        composeRule.onNodeWithContentDescription(str(R.string.form_clear_date)).performClick()

        openScanner()
        show(march)
        useFoundDate()

        assertFormShows(march)
    }

    @Test
    fun leavingScannerKeepsFormAsItWas() {
        openScanner()
        show(march)

        composeRule.onNodeWithContentDescription(str(R.string.action_back)).performClick()

        composeRule.onNodeWithText(str(R.string.form_pick_date)).assertIsDisplayed()
        composeRule.onNodeWithText("Jogurt").assertExists()
    }

    @Test
    fun manualEntryOpensCalendarOnce() {
        openScanner()

        composeRule.onNodeWithText(str(R.string.scanner_enter_manually)).performClick()

        composeRule.waitUntil(5_000) { composeRule.onAllNodes(isDialog()).fetchSemanticsNodes().isNotEmpty() }
        composeRule.onNodeWithText(str(R.string.action_cancel)).performClick()
        composeRule.onNode(isDialog()).assertDoesNotExist()

        composeRule.activityRule.scenario.recreate()

        composeRule.onNodeWithText(str(R.string.form_pick_date)).assertIsDisplayed()
        composeRule.onNode(isDialog()).assertDoesNotExist()
    }
}
