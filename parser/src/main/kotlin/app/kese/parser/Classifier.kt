package app.kese.parser

internal sealed interface Classification {
    data class Transaction(val type: TxType) : Classification
    data class Ignore(val reason: IgnoreReason) : Classification
}

/** Katlanmış (fold edilmiş) metin üzerinde çalışır. */
internal object Classifier {

    private val OTP = listOf(
        "sifre", "dogrulama kodu", "onay kodu", "guvenlik kodu", "tek kullanimlik", "otp", "3d secure kodu",
    )

    private val PROMO = listOf(
        "firsat", "kampanya", "kacirma", "puan kazan", "kredi teklif", "hediye", "indirim", "ozel teklif",
        "basvur", "cekilis",
    )

    /** Gerçekleşmiş bir işlemi anlatan güçlü ifade. Kampanya metinlerini işlemden ayırır. */
    private val STRONG_TX = Regex(
        """(harcama|islem|alisveris|odeme|iade|cekim)[a-z]*\s+(yap|gerceklest|edil|al)|gonderildi|yatirildi|cekildi|iade edildi|iptal edildi""",
    )

    fun classify(folded: String): Classification {
        if (OTP.any { folded.contains(it) }) return Classification.Ignore(IgnoreReason.OTP)

        val strong = STRONG_TX.containsMatchIn(folded)
        if (!strong) {
            return if (PROMO.any { folded.contains(it) }) {
                Classification.Ignore(IgnoreReason.PROMOTION)
            } else {
                Classification.Ignore(IgnoreReason.NOT_A_TRANSACTION)
            }
        }

        val type = when {
            folded.contains("iade") || folded.contains("iptal edil") -> TxType.REFUND
            folded.contains("nakit avans") -> TxType.CASH_ADVANCE
            folded.contains("hesabiniza") && (
                folded.contains("gonderildi") || folded.contains("yatirildi") || folded.contains("geldi")
                ) -> TxType.INCOME
            Regex("""gelen (havale|eft|fast)""").containsMatchIn(folded) -> TxType.INCOME
            folded.contains("hesabinizdan") && Regex("""havale|eft|fast""").containsMatchIn(folded) -> TxType.TRANSFER_OUT
            else -> TxType.EXPENSE
        }
        return Classification.Transaction(type)
    }
}
