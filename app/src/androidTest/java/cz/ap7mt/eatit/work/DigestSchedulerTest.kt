package cz.ap7mt.eatit.work

import android.content.Context
import androidx.hilt.work.HiltWorkerFactory
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import cz.ap7mt.eatit.di.FakeDigestNotifier
import cz.ap7mt.eatit.domain.model.Location
import cz.ap7mt.eatit.domain.repository.InventoryRepository
import cz.ap7mt.eatit.domain.repository.ProductRepository
import cz.ap7mt.eatit.domain.repository.SettingsRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject

/**
 * HiltTestApplication has no WorkManager of its own (the default initializer is removed from
 * the manifest), so the test starts one the same way as EatItApplication: with the Hilt factory.
 */
@HiltAndroidTest
class DigestSchedulerTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var products: ProductRepository

    @Inject
    lateinit var inventory: InventoryRepository

    @Inject
    lateinit var settings: SettingsRepository

    @Inject
    lateinit var notifier: FakeDigestNotifier

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun startWorkManager() {
        hiltRule.inject()
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder().setWorkerFactory(workerFactory).build(),
        )
    }

    private fun scheduleAt(localTime: String) {
        val zone = ZoneId.of("Europe/Prague")
        val now = LocalDateTime.parse(localTime).atZone(zone).toInstant()
        DigestScheduler(context, Clock.fixed(now, zone)).schedule()
    }

    private fun scheduledWork(): List<WorkInfo> =
        WorkManager.getInstance(context).getWorkInfosForUniqueWork(DigestScheduler.WORK_NAME).get()

    @Test
    fun digestIsPlannedDailyFromTheNearestEight() {
        scheduleAt("2026-12-01T06:30")

        val work = scheduledWork().single()
        assertEquals(WorkInfo.State.ENQUEUED, work.state)
        assertEquals(Duration.ofMinutes(90).toMillis(), work.initialDelayMillis)
        assertEquals(Duration.ofHours(24).toMillis(), work.periodicityInfo?.repeatIntervalMillis)
    }

    @Test
    fun laterStartOfTheAppKeepsThePlan() {
        scheduleAt("2026-12-01T06:30")
        val first = scheduledWork().single()

        scheduleAt("2026-12-01T21:00")

        val second = scheduledWork().single()
        assertEquals(first.id, second.id)
        assertEquals(first.initialDelayMillis, second.initialDelayMillis)
    }

    @Test
    fun plannedWorkRunsTheDigestWorker() = runBlocking {
        settings.setNotificationsEnabled(true)
        val milk = products.createManual("Mléko", barcode = null)
        inventory.addBatch(milk.id, Location.FRIDGE, count = 1, expiryDate = LocalDate.now())
        scheduleAt("2026-12-01T06:30")

        WorkManagerTestInitHelper.getTestDriver(context)!!.setInitialDelayMet(scheduledWork().single().id)

        withTimeout(5_000) { settings.settings.first { it.lastDigestDay == LocalDate.now() } }
        assertEquals(listOf("Mléko"), notifier.shown.single().endingToday)
    }
}
