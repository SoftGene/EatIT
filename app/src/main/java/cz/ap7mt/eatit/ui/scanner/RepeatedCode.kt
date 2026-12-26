package cz.ap7mt.eatit.ui.scanner

/**
 * A single frame can be misread, for example when it is blurred. A code counts
 * only when two frames in a row show the same value.
 */
class RepeatedCode {

    private var previous: Set<String> = emptySet()

    /** Takes the codes of the next frame; returns the one that the frame before had too. */
    fun next(codes: List<String>): String? {
        val repeated = codes.firstOrNull { it in previous }
        previous = codes.toSet()
        return repeated
    }
}
