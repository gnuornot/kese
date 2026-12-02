package app.kese

import app.kese.feature.entry.AmountInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AmountInputTest {

    private fun type(keys: String) = keys.fold("") { acc, c -> AmountInput.append(acc, c) }

    @Test
    fun typingDigitsAndComma() {
        assertEquals("1250,5", type("1250,5"))
        assertEquals(125050L, AmountInput.toMinor(type("1250,5")))
    }

    @Test
    fun atMostTwoDecimalsAndOneComma() {
        assertEquals("12,34", type("12,345"))
        assertEquals("12,3", type("12,,3"))
    }

    @Test
    fun leadingCommaAndZero() {
        assertEquals("0,5", type(",5"))
        assertEquals("7", type("07"))
        assertEquals(50L, AmountInput.toMinor("0,5"))
    }

    @Test
    fun display() {
        assertEquals("1.250.000,5", AmountInput.display("1250000,5"))
        assertEquals("0", AmountInput.display(""))
        assertEquals("999", AmountInput.display("999"))
    }

    @Test
    fun parseFree() {
        assertEquals(125050L, AmountInput.parseFree("1.250,50"))
        assertEquals(-300000L, AmountInput.parseFree("-3.000"))
        assertEquals(0L, AmountInput.parseFree(""))
        assertNull(AmountInput.parseFree("12,345"))
        assertNull(AmountInput.parseFree("abc"))
    }
}
