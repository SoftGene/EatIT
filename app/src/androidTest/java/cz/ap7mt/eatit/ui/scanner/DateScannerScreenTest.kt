package cz.ap7mt.eatit.ui.scanner

import android.Manifest
import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.rule.GrantPermissionRule
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.di.FakeScannerCamera
import cz.ap7mt.eatit.testing.TextImages
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** The date scanner alone, without navigation: pictures go through the real ML Kit. */
class DateScannerScreenTest {

    @get:Rule(order = 0)
    val cameraPermission: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.CAMERA)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val camera = FakeScannerCamera()
    private val used = mutableListOf<LocalDate>()
    private var manualClicks = 0

    @Before
    fun showScanner() {
        val clock = Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"), ZoneOffset.UTC)
        val viewModel = DateScannerViewModel(camera, MlKitTextReader(), clock)
        composeRule.setContent {
            DateScannerScreen(
                onUseDate = { used += it },
                onBack = {},
                onEnterManually = { manualClicks++ },
                viewModel = viewModel,
            )
        }
        composeRule.waitUntil(5_000) { camera.isOpen }
    }

    private fun str(@StringRes id: Int, vararg args: Any): String = composeRule.activity.getString(id, *args)

    private fun found(date: LocalDate): String {
        val locale = composeRule.activity.resources.configuration.locales[0]
        val text = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(date)
        return str(R.string.scanner_date_found, text)
    }

    @Test
    fun beforeAnyDateThereIsNothingToUse() {
        composeRule.onNodeWithText(str(R.string.scanner_date_searching)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.action_use)).assertIsNotEnabled()

        composeRule.onNodeWithText(str(R.string.scanner_enter_manually)).performClick()
        assertEquals(1, manualClicks)
    }

    @Test
    fun foundDateIsOfferedAndUsedOnlyAfterConfirmation() {
        camera.show(TextImages.lines("Spotřebujte do:", "12.03.2027"))

        composeRule.onNodeWithText(found(LocalDate.of(2027, 3, 12))).assertIsDisplayed()
        assertEquals(emptyList<LocalDate>(), used)

        composeRule.onNodeWithText(str(R.string.action_use)).performClick()
        assertEquals(listOf(LocalDate.of(2027, 3, 12)), used)
    }
}
