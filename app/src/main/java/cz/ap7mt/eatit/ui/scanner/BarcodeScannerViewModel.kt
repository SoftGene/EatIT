package cz.ap7mt.eatit.ui.scanner

import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import cz.ap7mt.eatit.ui.inventory.BarcodeInput
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class BarcodeScannerViewModel @Inject constructor(
    private val camera: ScannerCamera,
    private val reader: BarcodeReader,
) : ViewModel() {

    val hasCamera: Boolean = camera.isPresent
    val cameraState: StateFlow<ScannerCameraState> = camera.state

    private val _scannedCode = MutableStateFlow<String?>(null)

    private val repeatedCode = RepeatedCode()

    /** The accepted code. It is set once: later frames cannot change it. */
    val scannedCode: StateFlow<String?> = _scannedCode.asStateFlow()

    /** Runs while the preview is on the screen. */
    suspend fun runCamera(lifecycleOwner: LifecycleOwner) = camera.run(lifecycleOwner) { image ->
        if (_scannedCode.value == null) onCodesRead(reader.read(image))
    }

    fun toggleTorch() = camera.setTorch(!cameraState.value.isTorchOn)

    /** The barcodes of the next frame. */
    fun onCodesRead(codes: List<String>) {
        if (_scannedCode.value != null) return
        _scannedCode.value = repeatedCode.next(codes.filter(BarcodeInput::isValid))
    }

    override fun onCleared() = reader.close()
}
