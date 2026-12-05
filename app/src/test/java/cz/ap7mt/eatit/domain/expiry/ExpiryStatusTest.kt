package cz.ap7mt.eatit.domain.expiry

import cz.ap7mt.eatit.domain.model.ExpiryStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ExpiryStatusTest {

    private val today = LocalDate.of(2026, 12, 1)
    private val threshold = 2

    private fun statusIn(days: Long): ExpiryStatus =
        expiryStatus(today.plusDays(days), today, threshold)

    @Test
    fun yesterdayIsExpired() {
        assertEquals(ExpiryStatus.EXPIRED, statusIn(-1))
    }

    @Test
    fun todayIsToday() {
        assertEquals(ExpiryStatus.TODAY, statusIn(0))
    }

    @Test
    fun tomorrowIsSoon() {
        assertEquals(ExpiryStatus.SOON, statusIn(1))
    }

    @Test
    fun lastDayOfThresholdIsSoon() {
        assertEquals(ExpiryStatus.SOON, statusIn(2))
    }

    @Test
    fun dayAfterThresholdIsOk() {
        assertEquals(ExpiryStatus.OK, statusIn(3))
    }

    @Test
    fun missingDateIsNoDate() {
        assertEquals(ExpiryStatus.NO_DATE, expiryStatus(null, today, threshold))
    }

    @Test
    fun countsDaysAcrossYearBoundary() {
        val newYearsEve = LocalDate.of(2026, 12, 31)
        val result = expiryStatus(LocalDate.of(2027, 1, 2), newYearsEve, threshold)
        assertEquals(ExpiryStatus.SOON, result)
    }
}
