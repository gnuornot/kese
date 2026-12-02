package app.kese.core.designsystem

import java.text.NumberFormat
import java.util.Locale

object MoneyFormat {
    private val TR = Locale.forLanguageTag("tr-TR")

    /** 125000 → "1.250,00 ₺". [signed] true ise gelirde "+", giderde "−" (U+2212) eklenir. */
    fun format(amountMinor: Long, signed: Boolean = false, isIncome: Boolean = false): String {
        val nf = NumberFormat.getNumberInstance(TR).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        val body = nf.format(kotlin.math.abs(amountMinor) / 100.0) + " ₺"
        if (!signed || amountMinor == 0L) return body
        return (if (isIncome) "+" else "−") + body
    }

    /** Takvim hücresi gibi dar yerler için kuruşsuz: 125050 → "1.250", 99 → "1" (yukarı yuvarlar). */
    fun formatCompact(amountMinor: Long): String {
        val lira = (kotlin.math.abs(amountMinor) + 99) / 100
        return NumberFormat.getIntegerInstance(TR).format(lira)
    }
}
