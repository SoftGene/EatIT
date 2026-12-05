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

    // --- Task 10: month/year, OCR noise, year range ---

    @Test
    fun monthAndYearGiveLastDayOfMonth() {
        assertEquals(date(2027, 3, 31), parse("03/2027"))
    }

    @Test
    fun monthAndYearWithDot() {
        assertEquals(date(2027, 3, 31), parse("03.2027"))
    }

    @Test
    fun monthAndTwoDigitYearWithSlashInLeapYear() {
        assertEquals(date(2028, 2, 29), parse("02/28"))
    }

    @Test
    fun februaryOfCommonYearHas28Days() {
        assertEquals(date(2027, 2, 28), parse("02/2027"))
    }

    @Test
    fun readsCapitalLetterOAsZero() {
        assertEquals(date(2027, 3, 12), parse("12.O3.2O27"))
    }

    @Test
    fun readsSmallLetterOAsZero() {
        assertEquals(date(2027, 10, 31), parse("1o/2o27"))
    }

    @Test
    fun rejectsYearTooFarInThePast() {
        assertNull(parse("12.03.2019"))
    }

    @Test
    fun acceptsLastYear() {
        assertEquals(date(2025, 3, 12), parse("12.03.2025"))
    }

    @Test
    fun acceptsTenYearsAhead() {
        assertEquals(date(2036, 12, 31), parse("31.12.2036"))
    }

    @Test
    fun rejectsYearMoreThanTenYearsAhead() {
        assertNull(parse("01.01.2037"))
    }

    @Test
    fun ignoresPricesAndVolumes() {
        assertNull(parse("Objem 1.25 l, cena 12.30 Kč"))
    }

    // --- Task 11: keywords ---

    @Test
    fun prefersDateAfterKeywordOverLaterDate() {
        assertEquals(date(2027, 1, 10), parse("EXP 10.01.2027 LOT 15.03.2027"))
    }

    @Test
    fun keywordIgnoresCaseAndDiacritics() {
        assertEquals(date(2027, 1, 10), parse("MINIMÁLNÍ TRVANLIVOST DO: 10.01.2027 L: 15.03.2027"))
    }

    @Test
    fun usesFirstKeywordWhenThereAreSeveral() {
        assertEquals(
            date(2026, 12, 5),
            parse("Spotřebujte do: 05.12.2026 Min. trvanlivost: 20.01.2027"),
        )
    }

    @Test
    fun skipsInvalidDateAfterKeyword() {
        assertEquals(date(2027, 3, 12), parse("DMT 31.02.2027 12.03.2027 15.06.2027"))
    }

    @Test
    fun keywordWorksWithMonthAndYear() {
        assertEquals(date(2027, 3, 31), parse("Best before 03/2027 L 15.08.2027"))
    }

    @Test
    fun keywordWorksWithOcrNoise() {
        assertEquals(date(2027, 1, 10), parse("EXP 1O.O1.2O27 L 15.03.2027"))
    }

    @Test
    fun keywordMustBeWholeWord() {
        assertEquals(date(2026, 12, 15), parse("Expedice 01.12.2026 / 15.12.2026"))
    }

    @Test
    fun fallsBackToLatestDateWhenNothingFollowsKeyword() {
        assertEquals(date(2027, 3, 12), parse("15.01.2027 12.03.2027 MHD"))
    }
}
