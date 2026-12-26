package cz.ap7mt.eatit.ui.scanner

import android.Manifest
import android.content.Context
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.rule.GrantPermissionRule
import org.junit.Assert.assertNull
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.ConcurrentHashMap

/** The real CameraX code with the emulator's virtual camera. Skipped on a device without one. */
class CameraXScannerCameraTest {

    @get:Rule(order = 0)
    val cameraPermission: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.CAMERA)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var camera: CameraXScannerCamera

    /** Cameras that some app holds right now, as the system reports them. */
    private val camerasInUse: MutableSet<String> = ConcurrentHashMap.newKeySet()

    @Before
    fun setUp() {
        camera = CameraXScannerCamera(composeRule.activity.applicationContext)
        assumeTrue(camera.isPresent)
        val manager = composeRule.activity.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        manager.registerAvailabilityCallback(
            object : CameraManager.AvailabilityCallback() {
                override fun onCameraAvailable(cameraId: String) {
                    camerasInUse -= cameraId
                }

                override fun onCameraUnavailable(cameraId: String) {
                    camerasInUse += cameraId
                }
            },
            Handler(Looper.getMainLooper()),
        )
    }

    @Test
    fun previewOpensCameraAndLeavingReleasesIt() {
        val isShown = mutableStateOf(true)
        composeRule.setContent {
            val state by camera.state.collectAsState()
            if (isShown.value) {
                ScannerScaffold(
                    title = "",
                    access = CameraAccess.GRANTED,
                    cameraState = state,
                    onRunCamera = camera::run,
                    onAllow = {},
                    onBack = {},
                    onEnterManually = {},
                )
            }
        }
        composeRule.waitUntil(20_000) { camera.state.value.surfaceRequest != null && camerasInUse.isNotEmpty() }

        isShown.value = false

        composeRule.waitUntil(20_000) { camerasInUse.isEmpty() }
        assertNull(camera.state.value.surfaceRequest)
    }
}
