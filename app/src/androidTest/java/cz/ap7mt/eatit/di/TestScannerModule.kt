package cz.ap7mt.eatit.di

import android.graphics.Bitmap
import androidx.lifecycle.LifecycleOwner
import com.google.mlkit.vision.common.InputImage
import cz.ap7mt.eatit.ui.scanner.BarcodeReader
import cz.ap7mt.eatit.ui.scanner.MlKitBarcodeReader
import cz.ap7mt.eatit.ui.scanner.MlKitTextReader
import cz.ap7mt.eatit.ui.scanner.ScannerCamera
import cz.ap7mt.eatit.ui.scanner.TextReader
import cz.ap7mt.eatit.ui.scanner.ScannerCameraState
import dagger.Binds
import dagger.Module
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import javax.inject.Inject
import javax.inject.Singleton

/** UI tests never open the real camera: [FakeScannerCamera] shows pictures to the real ML Kit. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [ScannerModule::class])
abstract class TestScannerModule {

    @Binds
    abstract fun bindScannerCamera(fake: FakeScannerCamera): ScannerCamera

    @Binds
    abstract fun bindBarcodeReader(impl: MlKitBarcodeReader): BarcodeReader

    @Binds
    abstract fun bindTextReader(impl: MlKitTextReader): TextReader
}

/** One for all screens of a test. [isOpen] is true while a screen holds the camera. */
@Singleton
class FakeScannerCamera @Inject constructor() : ScannerCamera {

    override var isPresent: Boolean = true
    override val state = MutableStateFlow(ScannerCameraState())

    @Volatile
    var isOpen: Boolean = false
        private set

    @Volatile
    var timesOpened: Int = 0
        private set

    private var onFrame: suspend (InputImage) -> Unit = {}

    override suspend fun run(lifecycleOwner: LifecycleOwner, onFrame: suspend (InputImage) -> Unit) {
        this.onFrame = onFrame
        isOpen = true
        timesOpened++
        try {
            awaitCancellation()
        } finally {
            isOpen = false
        }
    }

    override fun setTorch(on: Boolean) = state.update { it.copy(isTorchOn = on) }

    /** One frame that shows [picture]; returns when the screen is done with it. */
    fun show(picture: Bitmap) = runBlocking(Dispatchers.Main) { onFrame(InputImage.fromBitmap(picture, 0)) }
}
