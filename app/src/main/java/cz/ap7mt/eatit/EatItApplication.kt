package cz.ap7mt.eatit

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import cz.ap7mt.eatit.work.DigestScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/** Entry point of the Hilt dependency graph; created once per app process. */
@HiltAndroidApp
class EatItApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var digestScheduler: DigestScheduler

    /** WorkManager asks for this when it is first used, so workers can get their dependencies from Hilt. */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        // Hilt fills the fields above in super.onCreate().
        super.onCreate()
        digestScheduler.schedule()
    }
}
