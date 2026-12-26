package cz.ap7mt.eatit.testing

import androidx.lifecycle.LifecycleOwner
import com.google.mlkit.vision.common.InputImage
import cz.ap7mt.eatit.ui.scanner.ScannerCamera
import cz.ap7mt.eatit.ui.scanner.ScannerCameraState
import kotlinx.coroutines.flow.MutableStateFlow

/** For scanner ViewModels: tests give them the text or the codes directly. */
object NoCamera : ScannerCamera {
    override val isPresent = false
    override val state = MutableStateFlow(ScannerCameraState())
    override suspend fun run(lifecycleOwner: LifecycleOwner, onFrame: suspend (InputImage) -> Unit) = Unit
    override fun setTorch(on: Boolean) = Unit
}
