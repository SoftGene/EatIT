package cz.ap7mt.eatit.work

import android.content.Context
import androidx.hilt.work.HiltWorkerFactory
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker.Result
import androidx.work.testing.TestListenableWorkerBuilder
import cz.ap7mt.eatit.di.FakeDigestNotifier
import cz.ap7mt.eatit.domain.expiry.Digest
import cz.ap7mt.eatit.domain.model.Location
import cz.ap7mt.eatit.domain.repository.InventoryRepository
import cz.ap7mt.eatit.domain.repository.ProductRepository
import cz.ap7mt.eatit.domain.repository.SettingsRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import javax.inject.Inject

/** The real worker from the real Hilt factory, with the test database and [FakeDigestNotifier]. */
@HiltAndroidTest
class ExpiryDigestWorkerTest {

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

    private val today: LocalDate = LocalDate.now()
    private val milkToday = Digest(endingToday = listOf("Mléko"), endingSoon = emptyList(), moreCount = 0)

    @Before
    fun inject() {
        hiltRule.inject()
    }

    private suspend fun add(name: String, days: Long) {
        val product = products.createManual(name, barcode = null)
        inventory.addBatch(product.id, Location.FRIDGE, count = 1, expiryDate = today.plusDays(days))
    }

    private suspend fun runWorker(): Result {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return TestListenableWorkerBuilder<ExpiryDigestWorker>(context)
            .setWorkerFactory(workerFactory)
            .build()
            .doWork()
    }

    private suspend fun lastDigestDay(): LocalDate? = settings.settings.first().lastDigestDay

    @Test
    fun whatEndsIsShownAndTheDayIsRecorded() = runBlocking {
        settings.setNotificationsEnabled(true)
        add("Mléko", days = 0)
        add("Rýže", days = 30)

        assertEquals(Result.success(), runWorker())

        assertEquals(listOf(milkToday), notifier.shown)
        assertEquals(today, lastDigestDay())
    }

    @Test
    fun secondRunOnTheSameDayShowsNothing() = runBlocking {
        settings.setNotificationsEnabled(true)
        add("Mléko", days = 0)

        runWorker()
        assertEquals(Result.success(), runWorker())

        assertEquals(listOf(milkToday), notifier.shown)
    }

    @Test
    fun nothingIsShownWhenNotificationsAreOff() = runBlocking {
        add("Mléko", days = 0)

        assertEquals(Result.success(), runWorker())

        assertEquals(emptyList<Digest>(), notifier.shown)
        assertEquals(null, lastDigestDay())
    }

    @Test
    fun dayWithNothingEndingIsNotRecorded() = runBlocking {
        settings.setNotificationsEnabled(true)
        add("Rýže", days = 30)

        assertEquals(Result.success(), runWorker())

        assertEquals(emptyList<Digest>(), notifier.shown)
        assertEquals(null, lastDigestDay())
    }

    @Test
    fun dayBlockedByAndroidIsNotRecorded() = runBlocking {
        settings.setNotificationsEnabled(true)
        add("Mléko", days = 0)
        notifier.isAllowed = false

        assertEquals(Result.success(), runWorker())
        assertEquals(null, lastDigestDay())

        // Allowed again on the same day: the digest is not lost.
        notifier.isAllowed = true
        runWorker()
        assertEquals(listOf(milkToday), notifier.shown)
        assertEquals(today, lastDigestDay())
    }
}
