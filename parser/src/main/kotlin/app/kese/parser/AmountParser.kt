package app.kese.parser

/** Metindeki para tutarı adayı. */
internal data class AmountCandidate(
    val amountMinor: Long,
    val currency: String,
    /** Metindeki başlangıç ve bitiş indeksi (orijinal metin üzerinde). */
    val start: Int,
    val end: Int,
)

internal object AmountParser {

    private const val CURRENCY = """TL|TRY|₺|USD|EUR|GBP|\$|€|£"""
    private const val NUMBER = """\d[\d.,]*\d|\d"""
    private const val NOT_LETTER = """(?![A-Za-zÇĞİÖŞÜçğıöşü])"""

    /** "1.250,00 TL", "211,98-tl", "9,99 USD", "1,999.99 TL" */
    private val SUFFIX = Regex("""(?iu)(?<![\d.,])($NUMBER)\s*-?\s*($CURRENCY)$NOT_LETTER""")

    /** "TL 1.250,00", "₺1.250,00" — yalnızca sonek biçimi hiç yoksa denenir. */
    private val PREFIX = Regex("""(?iu)(?<![A-Za-z])(TL|TRY|₺|\$|€)\s?($NUMBER)(?![\d.,]*\d)""")

    /** Bu sözcüklerden hemen sonra gelen tutar işlem tutarı değildir. */
    private val EXCLUDE_BEFORE = listOf("limit", "bakiye", "kalan", "borc", "puan", "varan", "asgari", "toplam borc")
    private const val CONTEXT_WINDOW = 28

    fun findAll(text: String): List<AmountCandidate> {
        val suffix = SUFFIX.findAll(text).mapNotNull { m ->
            val value = parseNumber(m.groupValues[1]) ?: return@mapNotNull null
            AmountCandidate(value, normalizeCurrency(m.groupValues[2]), m.range.first, m.range.last + 1)
        }.toList()
        if (suffix.isNotEmpty()) return suffix

        return PREFIX.findAll(text).mapNotNull { m ->
            val value = parseNumber(m.groupValues[2]) ?: return@mapNotNull null
            AmountCandidate(value, normalizeCurrency(m.groupValues[1]), m.range.first, m.range.last + 1)
        }.toList()
    }

    /** Limit/bakiye gibi bağlamlardaki tutarları eler. */
    fun isTransactionAmount(text: String, candidate: AmountCandidate): Boolean {
        val from = (candidate.start - CONTEXT_WINDOW).coerceAtLeast(0)
        val before = TurkishText.fold(text.substring(from, candidate.start))
        return EXCLUDE_BEFORE.none { before.contains(it) }
    }

    /**
     * Türk ve ABD biçimlerini birlikte çözer.
     * Kural: son ayırıcının ardından tam 1-2 rakam varsa o ondalıktır, diğer ayırıcılar binliktir.
     *   "1.250,00" → 125000   "1,999.99" → 199999   "15.887" → 1588700   "211,98" → 21198
     */
    fun parseNumber(raw: String): Long? {
        val s = raw.trim()
        if (s.isEmpty() || !s.first().isDigit()) return null
        val lastSep = maxOf(s.lastIndexOf('.'), s.lastIndexOf(','))

        val intPart: String
        val fracPart: String
        if (lastSep >= 0 && s.length - lastSep - 1 in 1..2) {
            intPart = s.substring(0, lastSep).filter { it.isDigit() }
            fracPart = s.substring(lastSep + 1).padEnd(2, '0')
        } else {
            intPart = s.filter { it.isDigit() }
            fracPart = "00"
        }
        if (intPart.isEmpty() && fracPart == "00") return null
        val whole = if (intPart.isEmpty()) 0L else intPart.toLongOrNull() ?: return null
        return whole * 100 + fracPart.toLong()
    }

    private fun normalizeCurrency(raw: String): String = when (raw.uppercase()) {
        "TL", "TRY", "₺" -> "TRY"
        "USD", "$" -> "USD"
        "EUR", "€" -> "EUR"
        "GBP", "£" -> "GBP"
        else -> raw.uppercase()
    }
}
