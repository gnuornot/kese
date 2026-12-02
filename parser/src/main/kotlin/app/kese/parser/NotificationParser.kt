package app.kese.parser

/** Bankaya özel ayrıştırıcı. Genel ayrıştırıcı bir formatı yanlış okuyorsa o banka için yazılır. */
interface BankParser {
    /** Bu bildirimi tanıyorsa sonucu döner, tanımıyorsa null (genel ayrıştırıcıya düşer). */
    fun parse(text: String): ParseResult?
}

/**
 * Giriş noktası. Üç katman:
 *  1. Bankaya özel ayrıştırıcı (varsa)
 *  2. Kullanıcı şablonu (ileride — "Bu bildirimi tanıt")
 *  3. Genel Türkçe ayrıştırıcı
 */
class NotificationParser(
    private val registry: BankRegistry = BankRegistry.DEFAULT,
    private val bankParsers: Map<String, BankParser> = emptyMap(),
) {

    fun parse(notification: BankNotification): ParseResult {
        val bank = registry.bankFor(notification.packageName)
        val isSms = registry.isSmsApp(notification.packageName)
        if (bank == null && !isSms) return ParseResult.Ignored(IgnoreReason.NOT_A_BANK)

        val text = notification.text.trim()
        bank?.let { bankParsers[it.id]?.parse(text) }?.let { return it }

        return when (val result = GenericTurkishParser.parse(text)) {
            is ParseResult.Parsed -> ParseResult.Parsed(
                result.transaction.copy(bankName = bank?.displayName ?: notification.title),
            )
            is ParseResult.Ignored -> result
        }
    }
}

object GenericTurkishParser {

    fun parse(text: String): ParseResult {
        val folded = TurkishText.fold(text)

        val type = when (val c = Classifier.classify(folded)) {
            is Classification.Ignore -> return ParseResult.Ignored(c.reason)
            is Classification.Transaction -> c.type
        }

        val candidates = AmountParser.findAll(text).filter { AmountParser.isTransactionAmount(text, it) }
        if (candidates.isEmpty()) return ParseResult.Ignored(IgnoreReason.NO_AMOUNT)

        val tryAmount = candidates.firstOrNull { it.currency == "TRY" }
        val foreign = candidates.firstOrNull { it.currency != "TRY" }
        val main = tryAmount ?: foreign!!

        val merchant = MerchantExtractor.extract(text, candidates.minOf { it.start })
        val card = CardExtractor.extract(folded)

        val confidence = when {
            merchant != null && card != null -> Confidence.HIGH
            merchant != null || card != null -> Confidence.MEDIUM
            else -> Confidence.LOW
        }

        return ParseResult.Parsed(
            ParsedTransaction(
                type = type,
                amountMinor = main.amountMinor,
                currency = main.currency,
                merchant = merchant,
                cardLast4 = card,
                installments = InstallmentExtractor.extract(folded),
                foreignAmountMinor = foreign?.takeIf { tryAmount != null }?.amountMinor,
                foreignCurrency = foreign?.takeIf { tryAmount != null }?.currency,
                confidence = confidence,
            ),
        )
    }
}
