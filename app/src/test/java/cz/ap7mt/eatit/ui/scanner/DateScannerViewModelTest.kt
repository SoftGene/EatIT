package cz.ap7mt.eatit.ui.scanner

import androidx.lifecycle.ViewModelStore
import com.google.mlkit.vision.common.InputImage
import cz.ap7mt.eatit.testing.NoCamera
import cz.ap7mt.eatit.testing.TEST_CLOCK
import cz.ap7mt.eatit.testing.TODAY
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class DateScannerViewModelTest {

    private val reader = FakeTextReader()
    private val vm = DateScannerViewModel(NoCamera, reader, TEST_CLOCK)

    @Test
    fun textWithoutDateFindsNothing() {
        vm.onTextRead("Jogurt bílý 150 g")

        assertNull(vm.foundDate.value)
    }

    @Test
    fun expiryDateIsFoundInText() {
        vm.onTextRead("Vyrobeno 1.11.2026\nSpotřebujte do 12.3.2027")

        assertEquals(LocalDate.of(2027, 3, 12), vm.foundDate.value)
    }

    @Test
    fun yearsAreCheckedAgainstTheClock() {
        vm.onTextRead("12.3.${TODAY.year + 11}")
        assertNull(vm.foundDate.value)

        vm.onTextRead("12.3.${TODAY.year + 10}")
        assertEquals(LocalDate.of(TODAY.year + 10, 3, 12), vm.foundDate.value)
    }

    @Test
    fun foundDateStaysWhenPackageLeavesThePicture() {
        vm.onTextRead("12.3.2027")

        vm.onTextRead("")

        assertEquals(LocalDate.of(2027, 3, 12), vm.foundDate.value)
    }

    @Test
    fun newerDateReplacesTheOldOne() {
        vm.onTextRead("12.3.2027")

        vm.onTextRead("15.1.2027")

        assertEquals(LocalDate.of(2027, 1, 15), vm.foundDate.value)
    }

    @Test
    fun readerIsClosedWithTheScreen() {
        ViewModelStore().apply { put("scanner", vm) }.clear()

        assertEquals(1, reader.timesClosed)
    }

    private class FakeTextReader : TextReader {
        var timesClosed = 0
        override suspend fun read(image: InputImage): String = ""
        override fun close() {
            timesClosed++
        }
    }
}
