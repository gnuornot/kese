# Mimari

## Klasör yapısı (hedef)

```
kese/
├── app/                          # Uygulama girişi: MainActivity, navigasyon, Hilt kurulumu
├── core/
│   ├── model/                    # Saf Kotlin veri sınıfları: Transaction, Account, Category, Money...
│   ├── database/                 # Room: entity, DAO, migration (SQLCipher ile şifreli)
│   ├── data/                     # Repository'ler, veritabanı ile domain arasındaki köprü
│   ├── designsystem/             # Tema, renk/tipografi token'ları, ortak Compose bileşenleri
│   └── common/                   # Para biçimlendirme (1.250,00 ₺), tarih, yardımcılar
├── capture/                      # Android tarafı: NotificationListenerService, izin akışı,
│                                 # tekrar engeli, bildirimi Onay Kutusu'na taslak olarak yazma
├── parser/                       # SAF KOTLIN (JVM) — banka bildirimi ayrıştırıcıları
│   ├── src/main/kotlin/.../bank/   # Her banka için bir dosya: GarantiParser.kt, AkbankParser.kt...
│   ├── src/main/kotlin/.../generic # Bilinmeyen format için genel Türkçe ayrıştırıcı
│   └── src/test/resources/samples/ # Maskelenmiş örnek bildirimler (test verisi)
├── feature/
│   ├── daily/                    # Günlük / Takvim / Ay ekranları
│   ├── inbox/                    # Onay Kutusu
│   ├── accounts/                 # Hesaplar, kart detayı, taksit ve ekstre
│   ├── plan/                     # Bütçe, istatistik, abonelikler
│   ├── entry/                    # Hızlı işlem ekleme / düzenleme
│   ├── onboarding/               # İlk açılış, bildirim izni açıklaması
│   └── settings/                 # Kategoriler, kurallar, kilit, yedek
├── docs/                         # Tasarım, mimari, banka formatları, yol haritası
├── .github/                      # CI, issue ve PR şablonları
└── gradle/libs.versions.toml     # Bağımlılık sürümleri (version catalog)
```

`parser` modülünün saf Kotlin olması bilinçli bir tercih: Android emülatörü olmadan, saniyeler içinde yüzlerce örnek bildirimle test edilebiliyor. Katkıların çoğu buraya gelecek.

## Otomatik yakalama veri akışı

```
Banka uygulaması / SMS uygulaması bildirimi
        │
        ▼
capture: KeseNotificationListener.onNotificationPosted()
        │  paket adı etkin bankalarda mı? değilse → at
        ▼
parser: BankParserRegistry.parse(packageName, title, text, postedAt)
        │  → ParsedTransaction(amount, currency, merchant, type, cardLast4, confidence)
        │  → ya da Ignored(OTP | KAMPANYA | BİLİNMİYOR)
        ▼
capture: Deduplicator  (aynı banka + tutar + kart, ±3 dk → tekrar)
        ▼
core/data: rules uygulanır
        │  • kart son 4 → hesap
        │  • işyeri normalizasyonu ("MIGROS TIC.A.S. 1234 IST" → "Migros")
        │  • işyeri → kategori kuralı
        ▼
core/database: PendingTransaction (Onay Kutusu)
        │
        ├─► Kese bildirimi: "Migros −245,50 ₺ · Market   [Onayla] [Düzenle]"
        └─► feature/inbox ekranı
                 │ Onayla
                 ▼
            Transaction (bakiye ve bütçeye işlenir) → bütçe kontrolü → gerekirse uyarı
```

## Temel ilkeler

- **Onaylanmamış işlem hiçbir toplama girmez.**
- **Para her zaman `Long` kuruş olarak tutulur**, `Double` kullanılmaz.
- **Tek yönlü veri akışı:** ViewModel → `StateFlow<UiState>` → Compose.
- **Ağ yok:** `INTERNET` izni yok (yedekleme eklenene kadar).
