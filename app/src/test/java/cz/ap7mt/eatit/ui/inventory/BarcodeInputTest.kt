package cz.ap7mt.eatit.ui.inventory

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeInputTest {

    @Test
    fun keepsOnlyDigits() {
        assertEquals("8590014818781", BarcodeInput.clean(" 859 0014-818781\n"))
    }

    @Test
    fun cutsAfterThirteenDigits() {
        assertEquals("1234567890123", BarcodeInput.clean("12345678901234567"))
    }

    @Test
    fun acceptsEan8UpcAAndEan13() {
        assertTrue(BarcodeInput.isValid("96385074"))
        assertTrue(BarcodeInput.isValid("012345678905"))
        assertTrue(BarcodeInput.isValid("8590014818781"))
    }

    @Test
    fun rejectsOtherLengths() {
        assertFalse(BarcodeInput.isValid(""))
        assertFalse(BarcodeInput.isValid("1234567"))
        assertFalse(BarcodeInput.isValid("123456789"))
        assertFalse(BarcodeInput.isValid("12345678901"))
    }
}
