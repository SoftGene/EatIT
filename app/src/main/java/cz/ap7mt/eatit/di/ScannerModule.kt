package cz.ap7mt.eatit.di

import cz.ap7mt.eatit.ui.scanner.CameraXScannerCamera
import cz.ap7mt.eatit.ui.scanner.ScannerCamera
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** The real camera. Tests replace this module with fakes. */
@Module
@InstallIn(SingletonComponent::class)
abstract class ScannerModule {

    @Binds
    abstract fun bindScannerCamera(impl: CameraXScannerCamera): ScannerCamera
}
