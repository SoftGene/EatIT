package cz.ap7mt.eatit.domain.model

/**
 * Limits for product names and brands. Open Food Facts can be edited by anyone, and a row over
 * 2 MB can be written to the database but not read back, so the app would crash at every start.
 */
object ProductText {

    /** Enough for the long names in Open Food Facts; a list shows two lines anyway. */
    const val MAX_LENGTH = 150

    /** Cuts [text] to [MAX_LENGTH], never in the middle of an emoji. */
    fun limit(text: String): String = when {
        text.length <= MAX_LENGTH -> text
        text[MAX_LENGTH - 1].isHighSurrogate() -> text.take(MAX_LENGTH - 1)
        else -> text.take(MAX_LENGTH)
    }

    /** Text from outside as one short line without invisible characters; null when nothing is left. */
    fun clean(text: String?): String? = text
        ?.replace(INVISIBLE, "")
        ?.replace(SPACES, " ")
        ?.trim()
        ?.let(::limit)
        ?.trimEnd()
        ?.takeIf { it.isNotEmpty() }

    /** Format characters (Unicode category Cf): zero-width ones and those that turn the text direction. */
    private val INVISIBLE = Regex("""\p{Cf}+""")

    /** Spaces, line breaks and control characters. */
    private val SPACES = Regex("""[\s\p{Z}\p{Cc}]+""")
}
