package cz.ap7mt.eatit.work

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import cz.ap7mt.eatit.domain.expiry.delayUntilDigest
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Duration
import java.time.ZonedDateTime
import javax.inject.Inject

/** Plans [ExpiryDigestWorker]: every 24 hours, for the first time at the nearest eight o'clock. */
class DigestScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val clock: Clock,
) {
    /** Called on every start of the app. KEEP: work that is already planned stays as it is. */
    fun schedule() {
        val request = PeriodicWorkRequestBuilder<ExpiryDigestWorker>(Duration.ofHours(24))
            .setInitialDelay(delayUntilDigest(ZonedDateTime.now(clock)))
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    companion object {
        const val WORK_NAME = "expiry_digest"
    }
}
