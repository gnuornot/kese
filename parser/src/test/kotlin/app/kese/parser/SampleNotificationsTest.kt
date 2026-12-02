package app.kese.parser

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * samples/ altındaki tüm .txt dosyalarını okur ve her örneği beklenen sonuçla karşılaştırır.
 * Yeni bir banka örneği eklemek için yalnızca .txt dosyasına blok eklemek yeterli.
 */
class SampleNotificationsTest {

    private val parser = NotificationParser()

    @Test
    fun allSamplesParseAsExpected() {
        val files = listOf("samples/synthetic/generic_tr.txt")
        val failures = mutableListOf<String>()
        var count = 0

        for (file in files) {
            val content = requireNotNull(javaClass.classLoader.getResource(file)) { "Bulunamadı: $file" }.readText()
            for (sample in parseSamples(content)) {
                count++
                val result = parser.parse(BankNotification(sample.pkg, sample.title, sample.text))
                val mismatch = compare(sample.expect, result)
                if (mismatch != null) failures += "[$file] ${sample.text}\n    → $mismatch"
            }
        }

        assertTrue("Hiç örnek okunamadı", count > 0)
        assertTrue("${failures.size}/$count örnek başarısız:\n" + failures.joinToString("\n"), failures.isEmpty())
    }

    private data class Sample(val pkg: String, val title: String?, val text: String, val expect: Map<String, String>)

    private fun parseSamples(content: String): List<Sample> =
        content.split(Regex("""(?m)^---\s*$""")).mapNotNull { block ->
            val fields = block.lines()
                .filter { it.isNotBlank() && !it.startsWith("#") }
                .associate { it.substringBefore(":").trim() to it.substringAfter(":").trim() }
            val text = fields["text"] ?: return@mapNotNull null
            Sample(fields.getValue("package"), fields["title"], text, parseExpect(fields.getValue("expect")))
        }

    /** "type=EXPENSE amount=89990 merchant=LC WAIKIKI card=1234" → map (değerlerde boşluk olabilir) */
    private fun parseExpect(s: String): Map<String, String> =
        Regex("""(\w+)=(.*?)(?=\s+\w+=|$)""").findAll(s).associate { it.groupValues[1] to it.groupValues[2].trim() }

    private fun compare(expect: Map<String, String>, result: ParseResult): String? {
        val expectedType = expect.getValue("type")
        if (expectedType == "IGNORE") {
            return if (result is ParseResult.Ignored) null else "yok sayılmalıydı ama okundu: $result"
        }
        if (result !is ParseResult.Parsed) return "okunmalıydı ama yok sayıldı: $result"
        val tx = result.transaction

        val actual = mapOf(
            "type" to tx.type.name,
            "amount" to tx.amountMinor.toString(),
            "currency" to tx.currency,
            "merchant" to (tx.merchant ?: "-"),
            "card" to (tx.cardLast4 ?: "-"),
            "installments" to (tx.installments?.toString() ?: "-"),
        )
        val diffs = expect.filterKeys { it in actual }.mapNotNull { (k, v) ->
            if (actual[k] != v) "$k: beklenen '$v', bulunan '${actual[k]}'" else null
        }
        return diffs.takeIf { it.isNotEmpty() }?.joinToString(", ")
    }
}
