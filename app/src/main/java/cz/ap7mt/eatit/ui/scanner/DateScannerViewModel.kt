package cz.ap7mt.eatit.ui.scanner

import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import cz.ap7mt.eatit.domain.expiry.ExpiryDateParser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class DateScannerViewModel @Inject constructor(
    private val camera: ScannerCamera,
    private val reader: TextReader,
    private val clock: Clock,
) : ViewModel() {

    val hasCamera: Boolean = camera.isPresent
    val cameraState: StateFlow<ScannerCameraState> = camera.state

    private val _foundDate = MutableStateFlow<LocalDate?>(null)

    /**
     * The last date found. It stays when the next frames show none, so the user
     * can put the package away and still press "Použít".
     */
    val foundDate: StateFlow<LocalDate?> = _foundDate.asStateFlow()

    /** Runs while the preview is on the screen. */
    suspend fun runCamera(lifecycleOwner: LifecycleOwner) = camera.run(lifecycleOwner) { image ->
        onTextRead(reader.read(image))
    }

    fun toggleTorch() = camera.setTorch(!cameraState.value.isTorchOn)

    /** The text of the next frame. */
    fun onTextRead(text: String) {
        ExpiryDateParser.parse(text, LocalDate.now(clock))?.let { _foundDate.value = it }
    }

    override fun onCleared() = reader.close()
}
