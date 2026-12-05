package cz.ap7mt.eatit.domain.expiry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ExpiryDateParserTest {

    private val today = LocalDate.of(2026, 12, 1)

    private fun parse(text: String): LocalDate? = ExpiryDateParser.parse(text, today)

    private fun date(year: Int, month: Int, day: Int): LocalDate = LocalDate.of(year, month, day)

    // --- Task 9: full dates ---

    @Test
    fun parsesDayMonthYear() {
        assertEquals(date(2027, 3, 12), parse("12.03.2027"))
    }

    @Test
    fun parsesDayAndMonthWithoutLeadingZero() {
        assertEquals(date(2027, 3, 1), parse("1.3.2027"))
    }

    @Test
    fun acceptsSlashAsSeparator() {
        assertEquals(date(2027, 3, 12), parse("12/03/2027"))
    }

    @Test
    fun acceptsDashAsSeparator() {
        assertEquals(date(2027, 3, 12), parse("12-03-2027"))
    }

    @Test
    fun allowsSpacesAroundSeparators() {
        assertEquals(date(2027, 3, 12), parse("12. 03. 2027"))
    }

    @Test
    fun parsesTwoDigitYear() {
        assertEquals(date(2027, 3, 12), parse("12.03.27"))
    }

    @Test
    fun parsesIsoDate() {
        assertEquals(date(2027, 3, 12), parse("2027-03-12"))
    }

    @Test
    fun findsDateInsideText() {
        assertEquals(date(2027, 3, 12), parse("Šarže L123, datum 12.03.2027"))
    }

    @Test
    fun rejectsNonExistentDate() {
        assertNull(parse("31.02.2027"))
    }

    @Test
    fun returnsNullWhenThereIsNoDate() {
        assertNull(parse("Mléko polotučné 1 l"))
    }

    @Test
    fun picksLatestOfSeveralDates() {
        assertEquals(date(2026, 12, 15), parse("01.12.2026 15.12.2026"))
    }
}
