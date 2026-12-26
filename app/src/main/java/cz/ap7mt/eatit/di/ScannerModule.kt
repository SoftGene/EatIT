package cz.ap7mt.eatit.di

import cz.ap7mt.eatit.ui.scanner.BarcodeReader
import cz.ap7mt.eatit.ui.scanner.CameraXScannerCamera
import cz.ap7mt.eatit.ui.scanner.MlKitBarcodeReader
import cz.ap7mt.eatit.ui.scanner.MlKitTextReader
import cz.ap7mt.eatit.ui.scanner.ScannerCamera
import cz.ap7mt.eatit.ui.scanner.TextReader
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** The real camera and ML Kit. Each scanner screen gets its own instances and closes them. */
@Module
@InstallIn(SingletonComponent::class)
abstract class ScannerModule {

    @Binds
    abstract fun bindScannerCamera(impl: CameraXScannerCamera): ScannerCamera

    @Binds
    abstract fun bindBarcodeReader(impl: MlKitBarcodeReader): BarcodeReader

    @Binds
    abstract fun bindTextReader(impl: MlKitTextReader): TextReader
}
