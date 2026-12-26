package cz.ap7mt.eatit.domain.expiry

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId

class DigestScheduleTest {

    private val prague = ZoneId.of("Europe/Prague")

    private fun delayFrom(localTime: String): Duration =
        delayUntilDigest(LocalDateTime.parse(localTime).atZone(prague))

    @Test
    fun beforeEightItIsToday() {
        assertEquals(Duration.ofMinutes(90), delayFrom("2026-12-01T06:30"))
    }

    @Test
    fun exactlyAtEightItIsNow() {
        assertEquals(Duration.ZERO, delayFrom("2026-12-01T08:00"))
    }

    @Test
    fun afterEightItIsTomorrow() {
        assertEquals(Duration.ofHours(24).minusSeconds(1), delayFrom("2026-12-01T08:00:01"))
        assertEquals(Duration.ofHours(9), delayFrom("2026-12-31T23:00"))
    }

    @Test
    fun nightWithoutAnHourIsShorter() {
        // 28 March 2027: 2:00 becomes 3:00.
        assertEquals(Duration.ofHours(11), delayFrom("2027-03-27T20:00"))
        assertEquals(Duration.ofHours(6), delayFrom("2027-03-28T01:00"))
    }

    @Test
    fun nightWithAnExtraHourIsLonger() {
        // 31 October 2027: 3:00 becomes 2:00.
        assertEquals(Duration.ofHours(13), delayFrom("2027-10-30T20:00"))
        assertEquals(Duration.ofHours(8), delayFrom("2027-10-31T01:00"))
    }
}
