package app.kese.parser

import org.junit.Assert.assertEquals
import org.junit.Test

class AmountParserTest {

    @Test
    fun turkishFormat() {
        assertEquals(125000L, AmountParser.parseNumber("1.250,00"))
        assertEquals(21198L, AmountParser.parseNumber("211,98"))
        assertEquals(123456789L, AmountParser.parseNumber("1.234.567,89"))
    }

    @Test
    fun usFormat() {
        assertEquals(199999L, AmountParser.parseNumber("1,999.99"))
        assertEquals(999L, AmountParser.parseNumber("9.99"))
    }

    @Test
    fun noDecimals() {
        assertEquals(1588700L, AmountParser.parseNumber("15.887"))
        assertEquals(50000L, AmountParser.parseNumber("500"))
        assertEquals(100000000L, AmountParser.parseNumber("1.000.000"))
    }

    @Test
    fun singleDecimalDigit() {
        assertEquals(1250L, AmountParser.parseNumber("12,5"))
    }

    @Test
    fun limitAmountIsExcluded() {
        val text = "SHELL 1.400,00 TL harcama yaptınız. Kalan kullanılabilir limitiniz 9.999,99 TL'dir."
        val candidates = AmountParser.findAll(text).filter { AmountParser.isTransactionAmount(text, it) }
        assertEquals(listOf(140000L), candidates.map { it.amountMinor })
    }

    @Test
    fun attachedLowercaseCurrency() {
        val c = AmountParser.findAll("Trendyol'dan 211,98-tl sipariş").single()
        assertEquals(21198L, c.amountMinor)
        assertEquals("TRY", c.currency)
    }
}
