package cz.ap7mt.eatit.ui.scanner

import android.util.Log
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/** ML Kit limited to the codes printed on groceries: fewer formats are faster and QR codes are ignored. */
class MlKitBarcodeReader @Inject constructor() : BarcodeReader {

    private val scanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
            )
            .build()
    )

    override suspend fun read(image: InputImage): List<String> =
        try {
            scanner.process(image).await().mapNotNull { it.rawValue }
        } catch (e: MlKitException) {
            // One unreadable frame is not a reason to stop: the next one comes in a moment.
            Log.w("BarcodeReader", "Frame skipped", e)
            emptyList()
        }

    override fun close() = scanner.close()
}
