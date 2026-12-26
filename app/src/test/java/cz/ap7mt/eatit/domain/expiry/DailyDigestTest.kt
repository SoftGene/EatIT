package cz.ap7mt.eatit.domain.expiry

import cz.ap7mt.eatit.domain.model.Batch
import cz.ap7mt.eatit.domain.model.Settings
import cz.ap7mt.eatit.testing.TODAY
import cz.ap7mt.eatit.testing.batch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DailyDigestTest {

    private val on = Settings(notificationsEnabled = true)
    private val milkToday = batch(1, "Mléko", days = 0)

    private fun digest(settings: Settings, vararg batches: Batch): Digest? =
        digestToShow(settings, batches.toList(), TODAY)

    @Test
    fun nothingIsShownWhenNotificationsAreOff() {
        assertNull(digest(on.copy(notificationsEnabled = false), milkToday))
    }

    @Test
    fun nothingIsShownTwiceOnOneDay() {
        assertNull(digest(on.copy(lastDigestDay = TODAY), milkToday))
    }

    @Test
    fun nothingIsShownWhenNothingEnds() {
        assertNull(digest(on, batch(1, "Rýže", days = 30), batch(2, "Sůl", days = null)))
    }

    @Test
    fun firstDigestIsShown() {
        assertEquals(Digest(listOf("Mléko"), emptyList(), 0), digest(on, milkToday))
    }

    @Test
    fun yesterdaysDigestDoesNotStopTodays() {
        assertEquals(
            Digest(listOf("Mléko"), emptyList(), 0),
            digest(on.copy(lastDigestDay = TODAY.minusDays(1)), milkToday),
        )
    }

    @Test
    fun soonMeansTheThresholdFromSettings() {
        val cheese = batch(1, "Sýr", days = 4)

        assertNull(digest(on.copy(thresholdDays = 3), cheese))
        assertEquals(Digest(emptyList(), listOf("Sýr"), 0), digest(on.copy(thresholdDays = 5), cheese))
    }
}
