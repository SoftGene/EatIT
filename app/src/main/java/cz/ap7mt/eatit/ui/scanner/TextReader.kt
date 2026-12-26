package cz.ap7mt.eatit.ui.scanner

import com.google.mlkit.vision.common.InputImage

/** Reads printed text in a picture. An interface, so ViewModel tests can run without ML Kit. */
interface TextReader : AutoCloseable {

    /** All text in [image], line by line; empty when there is none. */
    suspend fun read(image: InputImage): String
}
