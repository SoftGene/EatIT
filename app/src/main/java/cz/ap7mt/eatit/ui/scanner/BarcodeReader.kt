package cz.ap7mt.eatit.ui.scanner

import com.google.mlkit.vision.common.InputImage

/** Finds product barcodes in a picture. An interface, so ViewModel tests can run without ML Kit. */
interface BarcodeReader : AutoCloseable {

    /** The digits of every product barcode in [image]; empty when there is none. */
    suspend fun read(image: InputImage): List<String>
}
