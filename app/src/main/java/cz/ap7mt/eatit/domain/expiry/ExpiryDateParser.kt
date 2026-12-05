package cz.ap7mt.eatit.domain.expiry

import java.time.DateTimeException
import java.time.LocalDate

/** Finds the expiry date in text recognised on packaging (spec, section 7). */
object ExpiryDateParser {

    // 12.03.2027, 1.3.27, 12/03/2027, 12 - 03 - 2027
    private val FULL_DATE =
        Regex("""(?<!\d)(\d{1,2})\s*[./-]\s*(\d{1,2})\s*[./-]\s*(\d{4}|\d{2})(?!\d)""")

    // 2027-03-12
    private val ISO_DATE = Regex("""(?<!\d)(\d{4})-(\d{1,2})-(\d{1,2})(?!\d)""")

    /** A valid date found in the text and the position where it starts. */
    private class Candidate(val date: LocalDate, val start: Int)

    fun parse(text: String, today: LocalDate): LocalDate? {
        val candidates = findCandidates(text)
        return candidates.maxOfOrNull { it.date }
    }

    private fun findCandidates(text: String): List<Candidate> {
        val candidates = mutableListOf<Candidate>()
        for (match in FULL_DATE.findAll(text)) {
            val (day, month, year) = match.destructured
            dateOrNull(expandYear(year), month.toInt(), day.toInt())
                ?.let { candidates += Candidate(it, match.range.first) }
        }
        for (match in ISO_DATE.findAll(text)) {
            val (year, month, day) = match.destructured
            dateOrNull(year.toInt(), month.toInt(), day.toInt())
                ?.let { candidates += Candidate(it, match.range.first) }
        }
        return candidates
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
}
