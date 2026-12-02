package app.kese.parser

internal object CardExtractor {
    private val PATTERNS = listOf(
        Regex("""(?:sonu\s*)?(\d{4})\s*ile\s*biten"""),
        Regex("""[*•x]{2,}\s*(\d{4})(?!\d)"""),
        Regex("""kapat\s+(\d{4})(?!\d)"""),
    )

    fun extract(folded: String): String? =
        PATTERNS.firstNotNullOfOrNull { it.find(folded)?.groupValues?.get(1) }
}

internal object InstallmentExtractor {
    private val PATTERN = Regex("""(\d{1,2})\s*taksit""")

    fun extract(folded: String): Int? =
        PATTERN.find(folded)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 2..36 }
}

/**
 * İşyeri adını, işlem tutarından hemen önceki bölgeden çıkarır.
 * Bölge: son "kartınızla / kartınızdan / hesabınıza..." ifadesinden tutarın başlangıcına kadar.
 */
internal object MerchantExtractor {

    private val ANCHORS = Regex(
        """(?iu)(kartınızla|kartınızdan|kartınıza|kartınız ile|kartinizla|kartinizdan|kartiniza|hesabınıza|hesabınızdan|hesabiniza|hesabinizdan|kartınla|kartından)""",
    )

    private val SENTENCE_END = Regex("""(?<=[a-zçğıöşü][.!?])\s+""")
    private val DATE = Regex("""\d{1,2}[./-]\d{1,2}[./-]\d{2,4}""")
    private val TIME = Regex("""(?iu)\d{1,2}:\d{2}(?::\d{2})?(?:\s*['’]?\s*[dt][ae])?""")
    private val NOISE_WORDS = Regex("""(?iu)\b(tarihinde|saatinde|saat|tarih)\b""")

    private val TRAILING = Regex(
        """(?iu)\s+(firmasında|firmasindan|firmasından|firmasinda|adına|adina|üzerinden|uzerinden|işyerinde|isyerinde|işyerinden|tarafından|tarafindan|tutarında|tutarinda|ile)$""",
    )
    private val APOSTROPHE_SUFFIX = Regex("""(?iu)\s*['’](dan|den|tan|ten|da|de|ta|te|a|e|ya|ye)$""")
    private val LEADING = Regex("""(?iu)^(ile|harcama|alışveriş)\s+""")

    fun extract(text: String, amountStart: Int): String? {
        if (amountStart <= 0) return null
        val before = text.substring(0, amountStart)
        val anchorEnd = ANCHORS.findAll(before).lastOrNull()?.range?.last?.plus(1) ?: 0

        var region = before.substring(anchorEnd)
        // Önceki cümleden kalan kısmı at. Yalnızca küçük harften sonraki nokta cümle sonudur;
        // "TIC.A.S." veya "NETFLIX.COM" gibi büyük harfli kısaltmalar bölünmez.
        region = SENTENCE_END.split(region).last()
        region = DATE.replace(region, " ")
        region = TIME.replace(region, " ")
        region = NOISE_WORDS.replace(region, " ")
        region = region.replace(Regex("""\s+"""), " ").trim().trim(',', ';', ':', '-')

        var prev: String
        do {
            prev = region
            region = TRAILING.replace(region, "").trim()
            region = APOSTROPHE_SUFFIX.replace(region, "").trim()
            region = LEADING.replace(region, "").trim()
        } while (region != prev)

        return MerchantNormalizer.clean(region)
    }
}

internal object MerchantNormalizer {

    /** Ödeme aracıları: "IYZICO/KITAPYURDU" → "KITAPYURDU" */
    private val GATEWAY_PREFIX = Regex("""(?iu)^(iyzico|iyz|paytr|moka|papara|param|craftgate|sipay|ozan|stripe|paypal)\s*[*/\\-]\s*""")

    private val LEGAL_TOKENS = setOf(
        "tic", "ticas", "ticaret", "as", "ltd", "ltdsti", "sti", "san", "ve", "paz", "pazarlama",
        "gida", "ins", "hiz", "hizm", "ith", "ihr", "anonim", "sirketi", "limited",
    )

    private val CITIES = setOf(
        "istanbul", "ist", "ankara", "ank", "izmir", "izm", "bursa", "antalya", "adana", "konya", "kocaeli",
        "gaziantep", "mersin", "kayseri", "eskisehir", "samsun", "trabzon", "denizli", "sakarya", "tr", "tur",
        "turkey", "turkiye",
    )

    fun clean(raw: String): String? {
        var s = GATEWAY_PREFIX.replace(raw.trim(), "")
        val tokens = s.split(' ').filter { it.isNotBlank() }.toMutableList()

        // Sondan: şehir, sayı, şirket türü
        while (tokens.isNotEmpty()) {
            val key = TurkishText.fold(tokens.last()).replace(".", "").replace(",", "")
            if (key in CITIES || key in LEGAL_TOKENS || key.all { it.isDigit() }) {
                tokens.removeAt(tokens.lastIndex)
            } else {
                break
            }
        }
        s = tokens.joinToString(" ").trim().trimEnd('.', ',', '-', '*')
        if (s.isEmpty() || s.all { it.isDigit() || it.isWhitespace() }) return null
        return s
    }
}
