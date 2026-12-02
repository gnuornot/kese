package app.kese

import app.kese.core.data.TransactionEntity
import app.kese.core.data.TransactionType
import app.kese.core.data.TransactionWithDetails
import app.kese.core.designsystem.MoneyFormat
import app.kese.feature.daily.DailyViewModel
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class MonthSummaryTest {

    private val zone = ZoneId.of("Europe/Istanbul")

    private fun tx(type: TransactionType, amount: Long, date: LocalDate, hour: Int = 12) = TransactionWithDetails(
        tx = TransactionEntity(
            type = type,
            amountMinor = amount,
            accountId = 1,
            toAccountId = if (type == TransactionType.TRANSFER) 2 else null,
            occurredAt = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli(),
        ),
        categoryName = null,
        categoryEmoji = null,
        accountName = "Nakit",
        toAccountName = null,
    )

    @Test
    fun groupsByDayNewestFirstAndIgnoresTransfers() {
        val d1 = LocalDate.of(2026, 12, 1)
        val d2 = LocalDate.of(2026, 12, 2)
        val list = listOf(
            tx(TransactionType.EXPENSE, 24550, d2),
            tx(TransactionType.INCOME, 125000, d2, hour = 9),
            tx(TransactionType.EXPENSE, 1200, d1),
            tx(TransactionType.TRANSFER, 50000, d1),
        )
        val s = DailyViewModel.summarizeMonth(YearMonth.of(2026, 12), list, zone)

        assertEquals(125000L, s.incomeMinor)
        assertEquals(25750L, s.expenseMinor)
        assertEquals(listOf(d2, d1), s.groups.map { it.first })
        assertEquals(24550L, s.days.getValue(d2).expenseMinor)
        assertEquals(125000L, s.days.getValue(d2).incomeMinor)
        assertEquals(1200L, s.days.getValue(d1).expenseMinor)
    }

    @Test
    fun lateNightBelongsToLocalDay() {
        val d = LocalDate.of(2026, 12, 2)
        val s = DailyViewModel.summarizeMonth(YearMonth.of(2026, 12), listOf(tx(TransactionType.EXPENSE, 100, d, hour = 23)), zone)
        assertEquals(setOf(d), s.days.keys)
    }

    @Test
    fun compactFormat() {
        assertEquals("1.251", MoneyFormat.formatCompact(125050))
        assertEquals("1", MoneyFormat.formatCompact(99))
        assertEquals("246", MoneyFormat.formatCompact(24550))
    }
}
