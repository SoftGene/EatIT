package cz.ap7mt.eatit.ui.scanner

import android.Manifest
import android.content.Context
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.util.Size
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.rule.GrantPermissionRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals

import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

/** The real CameraX code with the emulator's virtual camera. Skipped on a device without one. */
class CameraXScannerCameraTest {

    @get:Rule(order = 0)
    val cameraPermission: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.CAMERA)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var camera: CameraXScannerCamera

    private val framesInWork = AtomicInteger()
    private val frameSizes = CopyOnWriteArrayList<Size>()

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
    fun openCameraSendsFramesAndLeavingReleasesIt() {
        val isShown = mutableStateOf(true)
        composeRule.setContent {
            val state by camera.state.collectAsState()
            if (isShown.value) {
                ScannerScaffold(
                    title = "",
                    access = CameraAccess.GRANTED,
                    cameraState = state,
                    onRunCamera = { owner ->
                        camera.run(owner) { image ->
                            assertEquals("frames must come one at a time", 1, framesInWork.incrementAndGet())
                            delay(20)
                            frameSizes += Size(image.width, image.height)
                            framesInWork.decrementAndGet()
                        }
                    },
                    aim = Aim(hint = "", aspectRatio = 1f),
                    onToggleTorch = {},
                    onAllow = {},
                    onBack = {},
                    onEnterManually = {},
                )
            }
        }
        composeRule.waitUntil(20_000) { camera.state.value.surfaceRequest != null && camerasInUse.isNotEmpty() }
        // A frame that is not closed blocks the next one, so a steady stream means that all were closed.
        composeRule.waitUntil(20_000) { frameSizes.size >= 10 }
        val frame = frameSizes.first()
        assertTrue("too small: $frame", frame.width >= 1280)
        // Same shape, same field of view: whatever the user sees can be read.
        val shown = camera.state.value.surfaceRequest!!.resolution
        assertEquals("preview $shown, frame $frame", shown.width * frame.height, shown.height * frame.width)

        // The emulator pretends to have a flash; on a device without one there is nothing to switch.
        if (camera.state.value.hasTorch) {
            composeRule.runOnUiThread { camera.setTorch(true) }
            composeRule.waitUntil(20_000) { camera.state.value.isTorchOn }
        }

        isShown.value = false

        composeRule.waitUntil(20_000) { camerasInUse.isEmpty() }
        assertEquals("the closed camera shows nothing", ScannerCameraState(), camera.state.value)
    }

    @Test
    fun cameraIsReleasedWhenCancelledFromAnotherThread() {
        val job = CoroutineScope(Dispatchers.Default).launch {
            camera.run(composeRule.activity) {}
        }
        composeRule.waitUntil(20_000) { camerasInUse.isNotEmpty() }

        runBlocking { job.cancelAndJoin() }

        composeRule.waitUntil(20_000) { camerasInUse.isEmpty() }
    }
}
