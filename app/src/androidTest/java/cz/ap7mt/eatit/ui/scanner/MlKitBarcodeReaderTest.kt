package cz.ap7mt.eatit.ui.scanner

import android.graphics.Bitmap
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import cz.ap7mt.eatit.testing.BarcodeImages
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

/** The real bundled ML Kit on drawn barcodes. */
class MlKitBarcodeReaderTest {

    private val reader = MlKitBarcodeReader()

    @After
    fun tearDown() = reader.close()

    private fun read(bitmap: Bitmap): List<String> = runBlocking { reader.read(InputImage.fromBitmap(bitmap, 0)) }

    @Test
    fun readsEan13() {
        assertEquals(listOf("8590014818781"), read(BarcodeImages.ean13("8590014818781")))
    }

    @Test
    fun readsEan8() {
        assertEquals(listOf("96385074"), read(BarcodeImages.ean8("96385074")))
    }

    @Test
    fun readsUpcA() {
        assertEquals(listOf("036000291452"), read(BarcodeImages.upcA("036000291452")))
    }

    @Test
    fun ignoresCodesThatAreNotOnProducts() {
        val box = BarcodeImages.itf("12345678")
        // The picture itself is fine: ML Kit without the format limit reads it.
        val anyFormat = BarcodeScanning.getClient().use { scanner ->
            runBlocking { scanner.process(InputImage.fromBitmap(box, 0)).await().map { it.rawValue } }
        }
        assertEquals(listOf("12345678"), anyFormat)

        assertEquals(emptyList<String>(), read(box))
    }

    @Test
    fun pictureWithoutCodeGivesNothing() {
        assertEquals(emptyList<String>(), read(Bitmap.createBitmap(640, 480, Bitmap.Config.ARGB_8888)))
    }
}
