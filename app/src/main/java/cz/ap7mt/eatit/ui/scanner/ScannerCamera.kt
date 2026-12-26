package cz.ap7mt.eatit.ui.scanner

import androidx.camera.core.SurfaceRequest
import androidx.lifecycle.LifecycleOwner
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.flow.StateFlow

data class ScannerCameraState(
    /** CameraX asks for a surface to draw the preview on; null while the camera is closed. */
    val surfaceRequest: SurfaceRequest? = null,
    /** The camera could not be opened. */
    val isFailed: Boolean = false,
    val hasTorch: Boolean = false,
    val isTorchOn: Boolean = false,
)

/** The camera behind the scanner screens. An interface, so tests can run without a camera. */
interface ScannerCamera {
    val isPresent: Boolean
    val state: StateFlow<ScannerCameraState>

    /**
     * Keeps the camera open until the calling coroutine is cancelled, then releases it.
     * [onFrame] gets one frame at a time; frames that come while it is busy are skipped.
     */
    suspend fun run(lifecycleOwner: LifecycleOwner, onFrame: suspend (InputImage) -> Unit)

    /** Does nothing while the camera is closed or when it has no flash. */
    fun setTorch(on: Boolean)
}
