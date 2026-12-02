package app.kese

import app.kese.capture.PendingMapper
import app.kese.core.data.TransactionType
import app.kese.parser.BankNotification
import app.kese.parser.NotificationParser
import app.kese.parser.ParseResult
import app.kese.parser.TxType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PendingMapperTest {

    @Test
    fun typeMapping() {
        assertEquals(TransactionType.INCOME, PendingMapper.transactionType(TxType.REFUND))
        assertEquals(TransactionType.INCOME, PendingMapper.transactionType(TxType.INCOME))
        assertEquals(TransactionType.EXPENSE, PendingMapper.transactionType(TxType.CASH_ADVANCE))
        assertEquals("İade", PendingMapper.fallbackCategory(TxType.REFUND))
        assertNull(PendingMapper.fallbackCategory(TxType.EXPENSE))
    }

    @Test
    fun merchantKeyAndDisplay() {
        assertEquals("LC WAIKIKI", PendingMapper.merchantKey("  lc   waikiki "))
        assertEquals("Lc Waikiki", PendingMapper.displayName("LC WAIKIKI"))
        assertEquals("Migros", PendingMapper.displayName("MIGROS"))
        assertEquals("İstinye Park", PendingMapper.displayName("İSTİNYE PARK"))
        assertNull(PendingMapper.merchantKey(" "))
    }

    @Test
    fun endToEndFromNotification() {
        val n = BankNotification(
            "com.garanti.cepsubesi",
            "Garanti BBVA",
            "1234 ile biten kartınızla MIGROS 245,50 TL harcama yaptınız.",
            postedAtMillis = 1_000L,
        )
        val tx = (NotificationParser().parse(n) as ParseResult.Parsed).transaction
        val p = PendingMapper.toPending(n, tx)
        assertEquals(TransactionType.EXPENSE, p.type)
        assertEquals(24550L, p.amountMinor)
        assertEquals("MIGROS", p.merchant)
        assertEquals("1234", p.cardLast4)
        assertEquals("Garanti BBVA", p.bankName)
        assertEquals(1_000L, p.postedAt)
    }
}
