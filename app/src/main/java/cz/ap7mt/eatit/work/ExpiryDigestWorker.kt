package cz.ap7mt.eatit.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import cz.ap7mt.eatit.domain.expiry.DigestNotifier
import cz.ap7mt.eatit.domain.expiry.digestToShow
import cz.ap7mt.eatit.domain.repository.InventoryRepository
import cz.ap7mt.eatit.domain.repository.SettingsRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate

/**
 * Runs once a day, also when the app is closed. WorkManager creates it through HiltWorkerFactory:
 * the first two parameters come from WorkManager, the rest from Hilt.
 */
@HiltWorker
class ExpiryDigestWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val settingsRepository: SettingsRepository,
    private val inventoryRepository: InventoryRepository,
    private val notifier: DigestNotifier,
    private val clock: Clock,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val today = LocalDate.now(clock)
        val digest = digestToShow(
            settings = settingsRepository.settings.first(),
            batches = inventoryRepository.observeBatches().first(),
            today = today,
        )
        // The day counts as done only when the user could really see the digest.
        if (digest != null && notifier.show(digest)) {
            settingsRepository.setLastDigestDay(today)
        }
        // A skipped day is not an error: the next run comes tomorrow.
        return Result.success()
    }
}
