package app.kese.parser

/** Android'den gelen ham bildirim. Bu modül Android'e bağımlı olmadığı için kendi tipini kullanır. */
data class BankNotification(
    val packageName: String,
    val title: String?,
    val text: String,
    val postedAtMillis: Long = 0L,
)

enum class TxType { EXPENSE, INCOME, REFUND, TRANSFER_OUT, CASH_ADVANCE }

enum class Confidence { HIGH, MEDIUM, LOW }

data class ParsedTransaction(
    val type: TxType,
    /** Kuruş cinsinden tutar. 1.250,00 TL → 125000 */
    val amountMinor: Long,
    /** ISO 4217: TRY, USD, EUR... */
    val currency: String,
    /** Temizlenmiş işyeri adı (ör. "MIGROS"), ya da gelen paralarda gönderen. Bilinmiyorsa null. */
    val merchant: String?,
    val cardLast4: String?,
    val installments: Int? = null,
    /** Yurt dışı harcamada orijinal tutar (TL karşılığı da varsa). */
    val foreignAmountMinor: Long? = null,
    val foreignCurrency: String? = null,
    val bankName: String? = null,
    val confidence: Confidence,
)

enum class IgnoreReason { NOT_A_BANK, OTP, PROMOTION, NOT_A_TRANSACTION, NO_AMOUNT }

sealed interface ParseResult {
    data class Parsed(val transaction: ParsedTransaction) : ParseResult
    data class Ignored(val reason: IgnoreReason) : ParseResult
}
