package cz.ap7mt.eatit.di

import androidx.lifecycle.LifecycleOwner
import cz.ap7mt.eatit.ui.scanner.ScannerCamera
import cz.ap7mt.eatit.ui.scanner.ScannerCameraState
import dagger.Binds
import dagger.Module
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** UI tests never open the real camera: they talk to [FakeScannerCamera]. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [ScannerModule::class])
abstract class TestScannerModule {

    @Binds
    abstract fun bindScannerCamera(fake: FakeScannerCamera): ScannerCamera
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

    override suspend fun run(lifecycleOwner: LifecycleOwner) {
        isOpen = true
        timesOpened++
        try {
            awaitCancellation()
        } finally {
            isOpen = false
        }
    }
}
