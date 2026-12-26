package cz.ap7mt.eatit.ui.scanner

import org.junit.Assert.assertEquals
import org.junit.Test

class RepeatedCodeTest {

    /** What the rule answers to each of the [frames], in order. */
    private fun answers(vararg frames: List<String>): List<String?> {
        val rule = RepeatedCode()
        return frames.map { rule.next(it) }
    }

    @Test
    fun codeCountsInTheSecondFrameInARow() {
        assertEquals(listOf(null, MILK), answers(listOf(MILK), listOf(MILK)))
    }

    @Test
    fun emptyFrameStartsOver() {
        assertEquals(listOf(null, null, null, MILK), answers(listOf(MILK), emptyList(), listOf(MILK), listOf(MILK)))
    }

    @Test
    fun misreadFrameStartsOver() {
        assertEquals(listOf(null, null, null, MILK), answers(listOf(MILK), listOf(JUICE), listOf(MILK), listOf(MILK)))
    }

    @Test
    fun twoCodesInOneFrameAreNotTwoFrames() {
        assertEquals(listOf<String?>(null), answers(listOf(MILK, MILK)))
    }

    @Test
    fun ofSeveralCodesTheRepeatedOneCounts() {
        assertEquals(listOf(null, JUICE), answers(listOf(MILK, JUICE), listOf(JUICE)))
    }

    private companion object {
        const val MILK = "8594001021499"
        const val JUICE = "8590014818781"
    }
}
