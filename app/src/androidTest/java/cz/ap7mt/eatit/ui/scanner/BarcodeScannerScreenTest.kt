package cz.ap7mt.eatit.ui.scanner

import android.Manifest
import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.rule.GrantPermissionRule
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.di.FakeScannerCamera
import cz.ap7mt.eatit.testing.BarcodeImages
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** The barcode scanner alone, without navigation: torch, vibration and the aiming hint. */
class BarcodeScannerScreenTest {

    @get:Rule(order = 0)
    val cameraPermission: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.CAMERA)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val camera = FakeScannerCamera()
    private val scanned = mutableListOf<String>()
    private val vibrations = mutableListOf<HapticFeedbackType>()

    @Before
    fun showScanner() {
        val viewModel = BarcodeScannerViewModel(camera, MlKitBarcodeReader())
        val haptics = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                vibrations += hapticFeedbackType
            }
        }
        composeRule.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                BarcodeScannerScreen(
                    onScanned = { scanned += it },
                    onBack = {},
                    onEnterManually = {},
                    viewModel = viewModel,
                )
            }
        }
        composeRule.waitUntil(5_000) { camera.isOpen }
    }

    private fun str(@StringRes id: Int): String = composeRule.activity.getString(id)

    @Test
    fun acceptedCodeVibratesOnceAndIsReportedOnce() {
        val picture = BarcodeImages.ean13("8590014818781")
        camera.show(picture)
        composeRule.waitForIdle()
        assertEquals(0, vibrations.size)

        repeat(3) { camera.show(picture) }
        composeRule.waitForIdle()

        assertEquals(1, vibrations.size)
        assertEquals(listOf("8590014818781"), scanned)
    }

    @Test
    fun torchButtonSwitchesLight() {
        camera.state.value = ScannerCameraState(hasTorch = true)

        composeRule.onNodeWithContentDescription(str(R.string.scanner_torch_on)).performClick()
        assertEquals(true, camera.state.value.isTorchOn)

        composeRule.onNodeWithContentDescription(str(R.string.scanner_torch_off)).performClick()
        assertEquals(false, camera.state.value.isTorchOn)
    }

    @Test
    fun cameraWithoutFlashHasNoTorchButton() {
        composeRule.onNodeWithText(str(R.string.scanner_barcode_hint)).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(str(R.string.scanner_torch_on)).assertDoesNotExist()
    }
}
