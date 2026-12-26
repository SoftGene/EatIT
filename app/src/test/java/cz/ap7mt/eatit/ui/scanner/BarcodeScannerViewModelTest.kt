package cz.ap7mt.eatit.ui.scanner

import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelStore
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BarcodeScannerViewModelTest {

    private val reader = FakeBarcodeReader()
    private val vm = BarcodeScannerViewModel(NoCamera, reader)

    @Test
    fun codeSeenTwiceIsAccepted() {
        vm.onCodesRead(listOf("8590014818781"))
        assertNull(vm.scannedCode.value)

        vm.onCodesRead(listOf("8590014818781"))
        assertEquals("8590014818781", vm.scannedCode.value)
    }

    @Test
    fun acceptedCodeIsNotReplacedByLaterOnes() {
        repeat(2) { vm.onCodesRead(listOf("8590014818781")) }
        repeat(2) { vm.onCodesRead(listOf("96385074")) }

        assertEquals("8590014818781", vm.scannedCode.value)
    }

    @Test
    fun valuesThatAreNotProductCodesAreIgnored() {
        repeat(2) { vm.onCodesRead(listOf("https://example.com", "12345", "96385074")) }

        assertEquals("96385074", vm.scannedCode.value)
    }

    @Test
    fun readerIsClosedWithTheScreen() {
        ViewModelStore().apply { put("scanner", vm) }.clear()

        assertEquals(1, reader.timesClosed)
    }

    private object NoCamera : ScannerCamera {
        override val isPresent = false
        override val state = MutableStateFlow(ScannerCameraState())
        override suspend fun run(lifecycleOwner: LifecycleOwner, onFrame: suspend (InputImage) -> Unit) = Unit
        override fun setTorch(on: Boolean) = Unit
    }

    private class FakeBarcodeReader : BarcodeReader {
        var timesClosed = 0
        override suspend fun read(image: InputImage): List<String> = emptyList()
        override fun close() {
            timesClosed++
        }
    }
}
