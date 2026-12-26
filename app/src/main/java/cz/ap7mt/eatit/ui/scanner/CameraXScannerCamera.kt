package cz.ap7mt.eatit.ui.scanner

import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.InitializationException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.lifecycle.LifecycleOwner
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

/** The back camera through CameraX. */
class CameraXScannerCamera @Inject constructor(
    @ApplicationContext private val context: Context,
) : ScannerCamera {

    override val isPresent: Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA)

    private val _state = MutableStateFlow(ScannerCameraState())
    override val state: StateFlow<ScannerCameraState> = _state.asStateFlow()

    // After a rotation the new screen may start before the old one has let the camera go.
    private val oneAtATime = Mutex()

    override suspend fun run(lifecycleOwner: LifecycleOwner) = oneAtATime.withLock {
        val preview = Preview.Builder().build().apply {
            setSurfaceProvider { request -> _state.update { it.copy(surfaceRequest = request) } }
        }
        val provider = try {
            ProcessCameraProvider.awaitInstance(context).apply {
                bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview)
            }
        } catch (e: InitializationException) {
            return@withLock fail(e)
        } catch (e: IllegalArgumentException) {
            // The device reports a camera, but not one that can do this.
            return@withLock fail(e)
        }
        try {
            awaitCancellation()
        } finally {
            provider.unbind(preview)
            _state.value = ScannerCameraState()
        }
    }

    private fun fail(e: Exception) {
        Log.w("ScannerCamera", "Cannot open the camera", e)
        _state.value = ScannerCameraState(isFailed = true)
    }
}
