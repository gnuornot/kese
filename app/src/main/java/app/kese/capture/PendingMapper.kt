package app.kese.capture

import app.kese.core.data.PendingTransactionEntity
import app.kese.core.data.TransactionType
import app.kese.parser.BankNotification
import app.kese.parser.ParsedTransaction
import app.kese.parser.TxType
import java.util.Locale

/** Ayrıştırıcı çıktısını Onay Kutusu kaydına çevirir. Saf Kotlin, birim testli. */
object PendingMapper {
    private val TR = Locale.forLanguageTag("tr-TR")

    fun toPending(notification: BankNotification, tx: ParsedTransaction): PendingTransactionEntity =
        PendingTransactionEntity(
            type = transactionType(tx.type),
            amountMinor = tx.amountMinor,
            currency = tx.currency,
            merchant = tx.merchant,
            cardLast4 = tx.cardLast4,
            installments = tx.installments,
            bankName = tx.bankName,
            sourcePackage = notification.packageName,
            postedAt = notification.postedAtMillis.takeIf { it > 0 } ?: System.currentTimeMillis(),
            confidence = tx.confidence.name,
        )

    fun transactionType(type: TxType): TransactionType = when (type) {
        TxType.INCOME, TxType.REFUND -> TransactionType.INCOME
        TxType.EXPENSE, TxType.CASH_ADVANCE, TxType.TRANSFER_OUT -> TransactionType.EXPENSE
    }

    /** Kural yoksa önerilecek varsayılan kategori adı. */
    fun fallbackCategory(type: TxType): String? = when (type) {
        TxType.REFUND -> "İade"
        else -> null
    }

    /**
     * Kural anahtarı: büyük/küçük harf ve Türkçe karakterden bağımsız.
     * "Migros  " / "MIGROS" / "migros" → "MIGROS", "lc waikiki" / "LC WAIKIKI" → "LC WAIKIKI"
     */
    fun merchantKey(merchant: String?): String? {
        val cleaned = merchant?.trim()?.replace(Regex("""\s+"""), " ")?.ifEmpty { null } ?: return null
        return asciiFold(cleaned.lowercase(TR)).uppercase(Locale.ROOT)
    }

    /**
     * Ekranda gösterim: "LC WAIKIKI" → "Lc Waikiki", "MIGROS" → "Migros", "İSTİNYE PARK" → "İstinye Park".
     * Banka bildirimlerindeki büyük "I" genellikle ASCII "i" anlamındadır, bu yüzden "ı"ya çevrilmez.
     */
    fun displayName(merchant: String?): String? =
        merchant?.trim()?.replace(Regex("""\s+"""), " ")
            ?.replace('İ', 'i')
            ?.lowercase(Locale.ROOT)
            ?.split(' ')
            ?.joinToString(" ") { word -> word.replaceFirstChar { it.titlecase(TR) } }
            ?.ifEmpty { null }

    private fun asciiFold(s: String): String = buildString(s.length) {
        for (c in s) {
            append(
                when (c) {
                    'ı' -> 'i'
                    'ş' -> 's'
                    'ğ' -> 'g'
                    'ü' -> 'u'
                    'ö' -> 'o'
                    'ç' -> 'c'
                    else -> c
                },
            )
        }
    }.replace("\u0307", "")
}
