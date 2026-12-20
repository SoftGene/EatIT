package cz.ap7mt.eatit.ui.inventory

/** The digits under a barcode, typed by hand when the code cannot be scanned. */
object BarcodeInput {

    /** EAN-8 / UPC-E, UPC-A and EAN-13: the codes the scanner reads too. */
    private val LENGTHS = setOf(8, 12, 13)

    /** Keeps digits only (pasted text may have spaces or dashes), at most 13. */
    fun clean(text: String): String = text.filter { it in '0'..'9' }.take(LENGTHS.max())

    fun isValid(digits: String): Boolean = digits.length in LENGTHS && digits.all { it in '0'..'9' }
}
