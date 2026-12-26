package cz.ap7mt.eatit.ui.scanner

import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class BarcodeScannerViewModel @Inject constructor(
    private val camera: ScannerCamera,
) : ViewModel() {

    val hasCamera: Boolean = camera.isPresent
    val cameraState: StateFlow<ScannerCameraState> = camera.state

    /** Runs while the preview is on the screen. */
    suspend fun runCamera(lifecycleOwner: LifecycleOwner) = camera.run(lifecycleOwner)
}
