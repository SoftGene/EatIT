package cz.ap7mt.eatit.ui.scanner

import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import android.util.Size
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.InitializationException
import androidx.camera.core.Preview
import androidx.camera.core.TorchState
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.Observer
import com.google.mlkit.vision.common.InputImage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** The back camera through CameraX. */
class CameraXScannerCamera @Inject constructor(
    @ApplicationContext private val context: Context,
) : ScannerCamera {

    override val isPresent: Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA)

    private val _state = MutableStateFlow(ScannerCameraState())
    override val state: StateFlow<ScannerCameraState> = _state.asStateFlow()

    private var openCamera: Camera? = null

    // After a rotation the new screen may start before the old one has let the camera go.
    private val oneAtATime = Mutex()

    override suspend fun run(lifecycleOwner: LifecycleOwner, onFrame: suspend (InputImage) -> Unit) =
        oneAtATime.withLock {
            coroutineScope { keepOpen(lifecycleOwner, onFrame) }
        }

    private suspend fun CoroutineScope.keepOpen(
        lifecycleOwner: LifecycleOwner,
        onFrame: suspend (InputImage) -> Unit,
    ) {
        val preview = Preview.Builder().build().apply {
            setSurfaceProvider { request -> _state.update { it.copy(surfaceRequest = request) } }
        }
        val analysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setResolutionSelector(FRAME_SIZE)
            .build()
        analysis.setAnalyzer(ContextCompat.getMainExecutor(context)) { frame ->
            // UNDISPATCHED: the block starts even when the screen is just closing,
            // so there is no way to skip the frame.close() inside.
            launch(start = CoroutineStart.UNDISPATCHED) { readFrame(frame, onFrame) }
        }
        val provider: ProcessCameraProvider
        val camera: Camera
        try {
            provider = ProcessCameraProvider.awaitInstance(context)
            camera = provider.bindToLifecycle(
                lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis,
            )
        } catch (e: InitializationException) {
            return fail(e)
        } catch (e: IllegalArgumentException) {
            // The device reports a camera, but not one that can do this.
            return fail(e)
        }
        // The system can turn the light off by itself (the app goes to the background),
        // so the button follows the real state, not our last request.
        val torchObserver = Observer<Int> { torch ->
            _state.update { it.copy(isTorchOn = torch == TorchState.ON) }
        }
        openCamera = camera
        _state.update { it.copy(hasTorch = camera.cameraInfo.hasFlashUnit()) }
        camera.cameraInfo.torchState.observeForever(torchObserver)
        try {
            awaitCancellation()
        } finally {
            openCamera = null
            camera.cameraInfo.torchState.removeObserver(torchObserver)
            analysis.clearAnalyzer()
            provider.unbind(preview, analysis)
            _state.value = ScannerCameraState()
        }
    }

    /** CameraX sends the next frame only after this one is closed. */
    @OptIn(ExperimentalGetImage::class)
    private suspend fun readFrame(frame: ImageProxy, onFrame: suspend (InputImage) -> Unit) {
        try {
            val image = frame.image ?: return
            // Not cancellable: ML Kit still reads the image after a cancelled await,
            // and closing the frame under its hands is not allowed.
            withContext(NonCancellable) {
                onFrame(InputImage.fromMediaImage(image, frame.imageInfo.rotationDegrees))
            }
        } finally {
            frame.close()
        }
    }

    override fun setTorch(on: Boolean) {
        openCamera?.takeIf { it.cameraInfo.hasFlashUnit() }?.cameraControl?.enableTorch(on)
    }

    private fun fail(e: Exception) {
        Log.w("ScannerCamera", "Cannot open the camera", e)
        _state.value = ScannerCameraState(isFailed = true)
    }

    private companion object {
        /** The default 640×480 is too coarse for small print and thin bars. */
        val FRAME_SIZE: ResolutionSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY)
            .setResolutionStrategy(
                ResolutionStrategy(Size(1280, 720), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)
            )
            .build()
    }
}
