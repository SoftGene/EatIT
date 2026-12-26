package cz.ap7mt.eatit.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StatsTest {

    @Test
    fun shareIsThrownOutOfEverythingConsumed() {
        assertEquals(0.25, Stats(eaten = 3, thrown = 1).thrownShare!!, 0.0001)
    }

    @Test
    fun nothingThrownIsZeroShare() {
        assertEquals(0.0, Stats(eaten = 3, thrown = 0).thrownShare!!, 0.0001)
    }

    @Test
    fun everythingThrownIsFullShare() {
        assertEquals(1.0, Stats(eaten = 0, thrown = 2).thrownShare!!, 0.0001)
    }

    @Test
    fun nothingConsumedHasNoShare() {
        assertNull(Stats().thrownShare)
    }
}
