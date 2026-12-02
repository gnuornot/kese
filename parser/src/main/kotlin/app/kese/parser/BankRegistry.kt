package app.kese.parser

data class Bank(
    val id: String,
    val displayName: String,
    val packageNames: Set<String>,
)

class BankRegistry(
    val banks: List<Bank>,
    private val smsApps: Set<String>,
) {
    private val byPackage: Map<String, Bank> = banks.flatMap { b -> b.packageNames.map { it to b } }.toMap()

    fun bankFor(packageName: String): Bank? = byPackage[packageName]

    fun isSmsApp(packageName: String): Boolean = packageName in smsApps

    companion object {
        // NOT: Paket adları cihazda / Play Store'da doğrulanacak. Bkz. docs/bank-notifications.md
        val DEFAULT = BankRegistry(
            banks = listOf(
                Bank("garanti", "Garanti BBVA", setOf("com.garanti.cepsubesi")),
                Bank("isbank", "İş Bankası", setOf("com.pozitron.iscep")),
                Bank("akbank", "Akbank", setOf("com.akbank.android.apps.akbank_direkt")),
                Bank("yapikredi", "Yapı Kredi", setOf("com.ykb.android")),
                Bank("ziraat", "Ziraat Bankası", setOf("com.ziraat.ziraatmobil")),
                Bank("enpara", "Enpara", setOf("finansbank.enpara")),
                Bank("qnb", "QNB", setOf("com.finansbank.mobile.cepsube")),
                Bank("vakifbank", "VakıfBank", setOf("com.vakifbank.mobile")),
                Bank("halkbank", "Halkbank", setOf("com.tmobtech.halkbank")),
                Bank("denizbank", "DenizBank", setOf("com.denizbank.mobildeniz")),
                Bank("teb", "TEB", setOf("com.teb")),
                Bank("ing", "ING", setOf("com.ingbanktr.ingmobil")),
                Bank("papara", "Papara", setOf("com.mobillium.papara")),
            ),
            smsApps = setOf(
                "com.google.android.apps.messaging",
                "com.samsung.android.messaging",
                "com.android.mms",
                "com.android.messaging",
                "com.miui.mms",
                "com.huawei.message",
                "com.oneplus.mms",
            ),
        )
    }
}
