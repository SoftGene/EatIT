package cz.ap7mt.eatit.ui.scanner

import android.Manifest
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.rule.GrantPermissionRule
import cz.ap7mt.eatit.MainActivity
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.di.FakeScannerCamera
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import javax.inject.Inject

/** "+" → "Skenovat" → the scanner → the form, with a fake camera. */
@HiltAndroidTest
class ScanBarcodeTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val cameraPermission: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.CAMERA)

    @get:Rule(order = 2)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var camera: FakeScannerCamera

    @Before
    fun openScanner() {
        hiltRule.inject()
        composeRule.onNodeWithContentDescription(str(R.string.screen_add_batch)).performClick()
        composeRule.onNodeWithText(str(R.string.add_scan)).performClick()
        composeRule.waitUntil(5_000) { camera.isOpen }
    }

    private fun str(@StringRes id: Int, vararg args: Any): String = composeRule.activity.getString(id, *args)

    private fun goBack() = composeRule.onNodeWithContentDescription(str(R.string.action_back)).performClick()

    @Test
    fun leavingScannerReleasesCamera() {
        composeRule.onNodeWithText(str(R.string.scanner_barcode_title)).assertIsDisplayed()

        goBack()

        composeRule.waitUntil(5_000) { !camera.isOpen }
        composeRule.onNodeWithText(str(R.string.inventory_empty_title)).assertIsDisplayed()
    }

    @Test
    fun manualEntryReplacesScannerWithEmptyForm() {
        composeRule.onNodeWithText(str(R.string.scanner_enter_manually)).performClick()

        composeRule.onNodeWithText(str(R.string.form_name)).assertIsDisplayed()
        composeRule.waitUntil(5_000) { !camera.isOpen }

        goBack()
        composeRule.onNodeWithText(str(R.string.inventory_empty_title)).assertIsDisplayed()
    }

    @Test
    fun cameraIsOpenedAgainAfterRotation() {
        composeRule.activityRule.scenario.recreate()

        composeRule.waitUntil(5_000) { camera.isOpen && camera.timesOpened == 2 }
        composeRule.onNodeWithText(str(R.string.scanner_barcode_title)).assertIsDisplayed()
    }
}
