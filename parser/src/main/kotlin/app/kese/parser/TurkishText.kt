package app.kese.parser

import java.util.Locale

internal object TurkishText {
    private val TR = Locale.forLanguageTag("tr-TR")

    /**
     * Anahtar kelime karşılaştırması için metni sadeleştirir:
     * Türkçe küçük harfe çevirir, ı/ş/ğ/ü/ö/ç harflerini ASCII karşılıklarına indirir.
     * "İŞLEM YAPILDI" → "islem yapildi"
     */
    fun fold(s: String): String = buildString(s.length) {
        for (c in s.lowercase(TR)) {
            append(
                when (c) {
                    'ı' -> 'i'
                    'ş' -> 's'
                    'ğ' -> 'g'
                    'ü' -> 'u'
                    'ö' -> 'o'
                    'ç' -> 'c'
                    'â' -> 'a'
                    'î' -> 'i'
                    'û' -> 'u'
                    '’', '‘', '`' -> '\''
                    '̇' -> continue // "i̇" birleşik noktası
                    else -> c
                },
            )
        }
    }
}
