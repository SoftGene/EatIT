package cz.ap7mt.eatit.domain.expiry

import java.text.Normalizer
import java.time.DateTimeException
import java.time.LocalDate
import java.time.YearMonth

/** Finds the expiry date in text recognised on packaging (spec, section 7). */
object ExpiryDateParser {

    // OCR reads the digit 0 as the letter O: 12.O3.2O27
    private val OCR_ZERO = Regex("""(?<=\d)[Oo]|[Oo](?=\d)""")

    // 12.03.2027, 1.3.27, 12/03/2027, 12 - 03 - 2027
    private val FULL_DATE =
        Regex("""(?<!\d)(\d{1,2})\s*[./-]\s*(\d{1,2})\s*[./-]\s*(\d{4}|\d{2})(?!\d)""")

    // 2027-03-12
    private val ISO_DATE = Regex("""(?<!\d)(\d{4})-(\d{1,2})-(\d{1,2})(?!\d)""")

    // 03/2027, 03.2027, 03-2027
    private val MONTH_YEAR_LONG = Regex("""(?<!\d)(\d{1,2})\s*[./-]\s*(\d{4})(?!\d)""")

    // 03/27 — slash only, so prices (12.30) and volumes (1.25) are not dates
    private val MONTH_YEAR_SHORT = Regex("""(?<!\d)(\d{1,2})\s*/\s*(\d{2})(?!\d)""")

    // Written in lower case without diacritics: the text is folded the same way.
    private val KEYWORDS = listOf(
        "spotrebujte do",
        "minimalni trvanlivost",
        "min. trvanlivost",
        "mhd",
        "dmt",
        "best before",
        "use by",
        "exp",
    )

    // Whole words only: no letter right before or right after the keyword.
    private val KEYWORD = Regex(
        KEYWORDS.joinToString(separator = "|", prefix = "(?<![a-z])(?:", postfix = ")(?![a-z])") { keyword ->
            keyword.split(" ").joinToString("""\s*""") { word -> Regex.escape(word) }
        }
    )

    /** A valid date found in the text and the position where it starts. */
    private class Candidate(val date: LocalDate, val start: Int)

    fun parse(text: String, today: LocalDate): LocalDate? {
        val normalized = OCR_ZERO.replace(text, "0")
        val validYears = (today.year - 1)..(today.year + 10)
        val candidates = findCandidates(normalized).filter { it.date.year in validYears }
        if (candidates.isEmpty()) return null

        // Positions in the folded text match the normalized text: folding keeps the length.
        val keyword = KEYWORD.find(foldForSearch(normalized))
        if (keyword != null) {
            val afterKeyword = candidates
                .filter { it.start > keyword.range.last }
                .minByOrNull { it.start }
            if (afterKeyword != null) return afterKeyword.date
        }
        return candidates.maxOf { it.date }
    }

    private fun findCandidates(text: String): List<Candidate> {
        val candidates = mutableListOf<Candidate>()
        // Ranges of every full date match, valid or not. A month/year match inside
        // one of them is a piece of a full date (03.2027 in 31.03.2027), not a date.
        val fullDateRanges = mutableListOf<IntRange>()

        for (match in FULL_DATE.findAll(text)) {
            fullDateRanges += match.range
            val (day, month, year) = match.destructured
            dateOrNull(expandYear(year), month.toInt(), day.toInt())
                ?.let { candidates += Candidate(it, match.range.first) }
        }
        for (match in ISO_DATE.findAll(text)) {
            fullDateRanges += match.range
            val (year, month, day) = match.destructured
            dateOrNull(year.toInt(), month.toInt(), day.toInt())
                ?.let { candidates += Candidate(it, match.range.first) }
        }
        for (match in MONTH_YEAR_LONG.findAll(text) + MONTH_YEAR_SHORT.findAll(text)) {
            if (fullDateRanges.any { it.overlaps(match.range) }) continue
            val (month, year) = match.destructured
            endOfMonthOrNull(expandYear(year), month.toInt())
                ?.let { candidates += Candidate(it, match.range.first) }
        }
        return candidates
    }

    /**
     * Lower case without diacritics, one output character per input character:
     * "MINIMÁLNÍ" becomes "minimalni".
     */
    private fun foldForSearch(text: String): String = buildString(text.length) {
        for (char in text) {
            val base = Normalizer.normalize(char.toString(), Normalizer.Form.NFD).first()
            append(base.lowercaseChar())
        }
    }

    /** "27" means 2027; four-digit years stay as they are. */
    private fun expandYear(year: String): Int =
        if (year.length == 2) 2000 + year.toInt() else year.toInt()

    /** Null for dates that do not exist, such as 31.02. */
    private fun dateOrNull(year: Int, month: Int, day: Int): LocalDate? =
        try {
            LocalDate.of(year, month, day)
        } catch (e: DateTimeException) {
            null
        }

    /** Last day of the month, or null for a month such as 13. */
    private fun endOfMonthOrNull(year: Int, month: Int): LocalDate? =
        try {
            YearMonth.of(year, month).atEndOfMonth()
        } catch (e: DateTimeException) {
            null
        }

    private fun IntRange.overlaps(other: IntRange): Boolean =
        first <= other.last && other.first <= last
}
