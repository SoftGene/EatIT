package cz.ap7mt.eatit.ui.scanner

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import cz.ap7mt.eatit.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Every permission state, without the system dialog: it cannot be refused from a test. */
class ScannerScaffoldTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val clicks = mutableListOf<String>()

    private fun str(@StringRes id: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private fun show(access: CameraAccess, cameraState: ScannerCameraState = ScannerCameraState()) =
        composeRule.setContent {
            ScannerScaffold(
                title = "Skener",
                access = access,
                cameraState = cameraState,
                onRunCamera = { clicks += "camera" },
                aim = Aim(hint = "", aspectRatio = 1f),
                onToggleTorch = {},
                onAllow = { clicks += "allow" },
                onBack = { clicks += "back" },
                onEnterManually = { clicks += "manual" },
            )
        }

    private fun click(@StringRes id: Int) = composeRule.onNodeWithText(str(id)).performClick()

    @Test
    fun deniedPermissionIsExplainedAndCanBeAskedAgain() {
        show(CameraAccess.DENIED)

        composeRule.onNodeWithText(str(R.string.scanner_permission_title)).assertIsDisplayed()
        click(R.string.action_allow)
        click(R.string.scanner_enter_manually)

        assertEquals(listOf("allow", "manual"), clicks)
    }

    @Test
    fun blockedPermissionLeadsToSettings() {
        show(CameraAccess.BLOCKED)

        composeRule.onNodeWithText(str(R.string.scanner_permission_blocked)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.action_allow)).assertDoesNotExist()
        click(R.string.action_open_settings)
        click(R.string.scanner_enter_manually)

        assertEquals(listOf("allow", "manual"), clicks)
    }

    @Test
    fun deviceWithoutCameraOffersOnlyManualEntry() {
        show(CameraAccess.NO_CAMERA)

        composeRule.onNodeWithText(str(R.string.scanner_no_camera)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.action_allow)).assertDoesNotExist()
        click(R.string.scanner_enter_manually)

        assertEquals(listOf("manual"), clicks)
    }

    @Test
    fun unansweredQuestionStillOffersManualEntry() {
        show(CameraAccess.NOT_ASKED)

        click(R.string.scanner_enter_manually)

        assertEquals(listOf("manual"), clicks)
    }

    @Test
    fun brokenCameraSaysSo() {
        show(CameraAccess.GRANTED, ScannerCameraState(isFailed = true))

        composeRule.onNodeWithText(str(R.string.scanner_camera_failed)).assertIsDisplayed()
        click(R.string.scanner_enter_manually)

        assertEquals(listOf("manual"), clicks)
    }

    @Test
    fun grantedPermissionOpensCamera() {
        show(CameraAccess.GRANTED)

        composeRule.waitForIdle()
        assertEquals(listOf("camera"), clicks)
    }
}
