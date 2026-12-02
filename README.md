<img src="docs/brand/logo-a-kese.svg" width="88" alt="Kese logosu" align="right">

# Kese

Banka bildirimlerinden harcamaları kendiliğinden yakalayan, sade bir Android para yöneticisi.

Her kart harcamasını elle girmekten sıkıldığım için başladım. Kese telefona gelen banka bildirimlerini (uygulama bildirimi ya da SMS) okuyor, tutarı, işyerini ve kartı çıkarıp işlemi Onay Kutusu'na bırakıyor. Doğruysa tek dokunuşla onaylıyorsun.

Proje erken aşamada (v0.2). Elle gelir/gider/transfer girme, hesaplar ve bildirimden yakalama çalışıyor. Banka bildirim formatları henüz gerçek bildirimlerle tek tek doğrulanıyor.

## Neler var

- Nakit, banka ve kredi kartı hesapları; gelir, gider ve transfer
- Günlük görünüm, hızlı ekleme paneli
- Banka bildirimlerinden otomatik yakalama ve Onay Kutusu (onaylanmayan işlem bakiyeye girmez)
- Aynı harcamanın iki kez gelmesine karşı tekrar kontrolü
- Bir kez "Migros → Market" dersen sonrakiler kendiliğinden Market olarak gelir; kartın son 4 hanesi de hesapla eşleşir

Sırada takvim/aylık görünüm, bütçe, abonelik tespiti ve kredi kartı taksit takibi var. Ayrıntı: [docs/roadmap.md](docs/roadmap.md)

## Gizlilik

Sunucu yok, uygulama internet izni bile istemiyor. Bildirimler telefonda işleniyor; banka ve SMS dışındaki bildirimler hiçbir yere yazılmıyor. Ayrıntı: [PRIVACY.md](PRIVACY.md)

## Bankalar

Hedef, Türkiye'deki bütün bankaları desteklemek. Formatları gerçek bildirimlerle test ettikçe ekliyoruz; durum ve ayrıştırma yaklaşımı [docs/bank-notifications.md](docs/bank-notifications.md) içinde.

Bankanın bildirimleri tanınmıyorsa ya da yanlış okunuyorsa [banka desteği isteği](../../issues/new?template=bank_support.yml) açabilirsin. Kart numarasını ve adını maskelemeyi unutma.

## Geliştirme

Kotlin, Jetpack Compose (Material 3), Room, Coroutines/Flow. minSdk 26.

```bash
./gradlew check assembleDebug   # lint, testler, APK
./gradlew :parser:test          # yalnızca bildirim ayrıştırıcısı
```

Emülatörde otomatik yakalamayı denemek için (debug sürümü `com.android.shell` bildirimlerini banka bildirimi gibi işler):

```bash
adb shell cmd notification allow_listener app.kese/app.kese.capture.KeseNotificationListener
adb shell "cmd notification post -S bigtext -t 'Garanti BBVA' test1 \"1234 ile biten kartınızla MIGROS 245,50 TL harcama yaptınız.\""
```

Debug sürümünde Onay Kutusu'ndaki "Test bildirimi ekle" düğmesi de aynı işi görüyor.

Diğer belgeler: [mimari](docs/architecture.md), [tasarım sistemi](docs/design/design-system.md), [ekran maketleri](docs/design/mockups.html), [logo](docs/brand/logo-options.html).

## Katkı

[CONTRIBUTING.md](CONTRIBUTING.md). En çok işe yarayan katkı, kendi bankandan maskelenmiş bildirim örnekleri.

## Lisans

[MIT](LICENSE)
