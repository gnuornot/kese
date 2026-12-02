package app.kese.feature.entry

/**
 * Hızlı ekleme klavyesinin tuttuğu ham metin: yalnızca rakam ve en fazla bir virgül, virgülden sonra en fazla 2 hane.
 * Ör. "1250,5" → ekranda "1.250,5", veritabanına 125050 kuruş.
 */
object AmountInput {
    private const val MAX_INT_DIGITS = 9

    fun append(current: String, key: Char): String = when {
        key == ',' -> when {
            current.contains(',') -> current
            current.isEmpty() -> "0,"
            else -> "$current,"
        }
        key.isDigit() -> {
            val comma = current.indexOf(',')
            when {
                comma >= 0 -> if (current.length - comma - 1 >= 2) current else current + key
                current == "0" -> key.toString()
                current.length >= MAX_INT_DIGITS -> current
                else -> current + key
            }
        }
        else -> current
    }

    fun backspace(current: String): String = current.dropLast(1)

    fun toMinor(input: String): Long {
        if (input.isEmpty()) return 0
        val whole = input.substringBefore(',').ifEmpty { "0" }.toLong()
        val frac = if (input.contains(',')) input.substringAfter(',').padEnd(2, '0').take(2).toLong() else 0L
        return whole * 100 + frac
    }

    /** "1250000,5" → "1.250.000,5" */
    fun display(input: String): String {
        if (input.isEmpty()) return "0"
        val whole = input.substringBefore(',').ifEmpty { "0" }
        val grouped = whole.reversed().chunked(3).joinToString(".").reversed()
        return if (input.contains(',')) "$grouped,${input.substringAfter(',')}" else grouped
    }

    /**
     * Serbest metin alanı için: "1.250,50", "1250,5", "-3.000" → kuruş. Geçersizse null.
     * Kredi kartı borcu gibi açılış bakiyeleri için eksi işaretine izin verir.
     */
    fun parseFree(text: String): Long? {
        val t = text.trim().replace(" ", "").replace("₺", "").replace("TL", "", ignoreCase = true)
        if (t.isEmpty()) return 0
        val negative = t.startsWith("-") || t.startsWith("−")
        val body = t.trimStart('-', '−')
        if (body.isEmpty() || body.any { !it.isDigit() && it != '.' && it != ',' }) return null
        if (body.count { it == ',' } > 1) return null
        val whole = body.substringBefore(',').replace(".", "").ifEmpty { "0" }.toLongOrNull() ?: return null
        val fracRaw = if (body.contains(',')) body.substringAfter(',') else ""
        if (fracRaw.length > 2) return null
        val minor = whole * 100 + fracRaw.padEnd(2, '0').ifEmpty { "00" }.toLong()
        return if (negative) -minor else minor
    }
}
