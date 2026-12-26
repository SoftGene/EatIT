package cz.ap7mt.eatit.ui.scanner

import android.util.Log
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/** ML Kit text recognition for Latin letters, Czech diacritics included. */
class MlKitTextReader @Inject constructor() : TextReader {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    override suspend fun read(image: InputImage): String =
        try {
            recognizer.process(image).await().text
        } catch (e: MlKitException) {
            // One unreadable frame is not a reason to stop: the next one comes in a moment.
            Log.w("TextReader", "Frame skipped", e)
            ""
        }

    override fun close() = recognizer.close()
}
