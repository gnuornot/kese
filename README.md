<img src="docs/brand/logo-a-kese.svg" width="88" alt="Kese logosu" align="right">

# Kese

> Banka bildirimlerinden harcamalarını otomatik yakalayan, sade ve gizlilik odaklı Android para yöneticisi.
>
> *A privacy-first Android money manager that auto-captures spending from Turkish bank notifications.*

**Durum:** 🚧 Erken geliştirme (v0.2). Elle gelir/gider/transfer, hesaplar ve banka bildirimlerinden otomatik yakalama + Onay Kutusu çalışıyor. Banka formatları henüz gerçek bildirimlerle doğrulanmadı.

## Neden?

Klasik para yönetimi uygulamaları iyi çalışıyor ama her kart harcamasını tek tek elle girmek yorucu. Kese, telefonuna gelen banka bildirimlerini (push veya SMS) okuyup tutarı, işyerini ve kartı çıkarır ve işlemi **Onay Kutusu**'na taslak olarak düşürür. Tek dokunuşla onaylarsın.

## Özellikler (planlanan)

- **Temel para yönetimi:** nakit, banka ve kredi kartı hesapları, gelir/gider/transfer, kategoriler, günlük/takvim/aylık görünüm
- **Otomatik yakalama:** Android `NotificationListenerService` ile desteklenen bankaların bildirimlerini okur
- **Onay Kutusu:** yakalanan işlemler onaylanana kadar bakiye ve bütçeye katılmaz
- **Öğrenen kurallar:** "Migros → Market" gibi eşlemeleri bir kez söylersin, sonrası otomatik
- **Kart eşleme:** kartın son 4 hanesi → uygulamadaki hesap
- **Abonelik tespiti:** düzenli tekrar eden harcamaları bulur
- **Anlık bütçe uyarısı:** harcama yakalandığı anda bütçe durumunu bildirir
- **Kredi kartı takibi:** taksitler, ekstre kesim ve son ödeme günü
- **Gizlilik:** sunucu yok, veriler yalnızca cihazda; PIN/biyometrik kilit, şifreli yedek

## Gizlilik

Kese'nin sunucusu yoktur. Bildirim içeriği telefonda işlenir ve cihaz dışına gönderilmez. Ayrıntılar: [PRIVACY.md](PRIVACY.md)

## Desteklenen bankalar

Hedef listesi ve bildirim formatları: [docs/bank-notifications.md](docs/bank-notifications.md).
Bankan listede yoksa [banka desteği isteği](../../issues/new?template=bank_support.yml) açabilirsin.

## Teknoloji

Kotlin · Jetpack Compose (Material 3) · Room · Hilt · Coroutines/Flow · minSdk 26

Mimari ve klasör yapısı: [docs/architecture.md](docs/architecture.md)

## Belgeler

| Belge | İçerik |
|---|---|
| [docs/design/mockups.html](docs/design/mockups.html) | Tarayıcıda açılan ekran maketleri (3 görsel yön) |
| [docs/brand/logo-options.html](docs/brand/logo-options.html) | Logo seçenekleri |
| [docs/design/design-system.md](docs/design/design-system.md) | Renk, tipografi, bileşen ve etkileşim kuralları |
| [docs/architecture.md](docs/architecture.md) | Modüller, veri akışı, klasör yapısı |
| [docs/bank-notifications.md](docs/bank-notifications.md) | Banka bildirim formatları ve ayrıştırma stratejisi |
| [docs/roadmap.md](docs/roadmap.md) | Sürüm planı |

## Geliştirme

```bash
./gradlew check assembleDebug      # lint + testler + APK
./gradlew :parser:test             # yalnızca bildirim ayrıştırıcısı
```

**Otomatik yakalamayı emülatörde denemek** (test sürümü `com.android.shell` bildirimlerini banka bildirimi sayar):

```bash
adb shell cmd notification allow_listener app.kese/app.kese.capture.KeseNotificationListener
adb shell "cmd notification post -S bigtext -t 'Garanti BBVA' test1 \"1234 ile biten kartınızla MIGROS 245,50 TL harcama yaptınız.\""
```

Test sürümünde Onay Kutusu'ndaki **Test bildirimi ekle** düğmesi de aynı işi yapar.

## Katkı

Katkı rehberi: [CONTRIBUTING.md](CONTRIBUTING.md). En değerli katkı, **kendi bankandan maskelenmiş bildirim örnekleri** göndermek.

## Lisans

[MIT](LICENSE)
