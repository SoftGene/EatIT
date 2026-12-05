package cz.ap7mt.eatit.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class ConvertersTest {

    private val converters = Converters()

    @Test
    fun localDateIsStoredAsEpochDay() {
        assertEquals(1L, converters.localDateToEpochDay(LocalDate.of(1970, 1, 2)))
    }

    @Test
    fun localDateSurvivesRoundTrip() {
        val date = LocalDate.of(2027, 3, 12)
        assertEquals(date, converters.epochDayToLocalDate(converters.localDateToEpochDay(date)))
    }

    @Test
    fun instantSurvivesRoundTripWithMillisecondPrecision() {
        val instant = Instant.parse("2026-12-01T08:15:30.123Z")
        assertEquals(instant, converters.epochMilliToInstant(converters.instantToEpochMilli(instant)))
    }

    @Test
    fun nullStaysNull() {
        assertNull(converters.localDateToEpochDay(null))
        assertNull(converters.epochDayToLocalDate(null))
        assertNull(converters.instantToEpochMilli(null))
        assertNull(converters.epochMilliToInstant(null))
    }
}
