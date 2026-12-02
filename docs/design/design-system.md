# Tasarım Sistemi

> Durum: **kesinleşti, A · Sakin Defter seçildi** (29 Kasım 2026).
> Maketler: [mockups.html](mockups.html), tarayıcıda aç. Logo seçenekleri: [../brand/logo-options.html](../brand/logo-options.html)

Bu öneriler Claude ve OpenAI Codex'in ayrı ayrı ürettiği tasarım fikirlerinin birleşimidir.

## Görsel yönler

| Yön | Kime | Zemin / Metin / Vurgu | Yazı tipi | Köşe | Yoğunluk |
|---|---|---|---|---|---|
| **A · Sakin Defter** ✅ *seçildi* | Geniş kitle | `#F7F8F4` / `#1C2622` / `#245C49` | Roboto | 16 dp | Orta |
| **B · Hesap Cetveli** | Çok hesap/kart yönetenler | `#F4F6FA` / `#172033` / `#304FB0` | Inter | 8 dp | Yüksek |
| **C · Açık Sayfa** | Yeni başlayanlar, okunabilirlik önceliği olanlar | `#FFF8F0` / `#30251E` / `#8A442C` | Atkinson Hyperlegible | 20 dp | Düşük |

Koyu tema (A): zemin `#121614`, yüzey `#1C2320`, metin `#E5EDE7`, vurgu `#7FC4A6`.

## Sakin Defter token'ları

| Token | Açık | Koyu |
|---|---|---|
| `background` | `#F7F8F4` | `#121614` |
| `surface` | `#FFFFFF` | `#1C2320` |
| `surfaceVariant` | `#EEF1EA` | `#242C28` |
| `onSurface` (metin) | `#1C2622` | `#E5EDE7` |
| `onSurfaceVariant` (ikincil metin) | `#5B6862` | `#9AA8A1` |
| `primary` (vurgu) | `#245C49` | `#7FC4A6` |
| `primaryContainer` | `#DCEAE3` | `#23392F` |
| `outline` (ayraç) | `#E1E6DF` | `#2C3531` |
| `income` | `#1E7A4C` | `#7FD3A4` |
| `pending` / `pendingContainer` | `#8A5A00` / `#FBF0D9` | `#F0C46B` / `#3A3020` |
| `error` (uyarı) | `#B3261E` | `#F2B8B5` |

Yazı tipi: Roboto (Android varsayılanı). Köşe: kart 16 dp, düğme 11 dp, çip tam yuvarlak. Satır yüksekliği min. 56 dp.

## Logo

**Seçilen: A · Kese** ([logo-a-kese.svg](../brand/logo-a-kese.svg)). Ağzı bağlı para kesesi + kehribar bildirim noktası.

- Zemin `#245C49`, simge `#F7F8F4`, bağ `#DCEAE3`, nokta `#F0C46B`
- Android uyarlanabilir ikon: `app/src/main/res/drawable/ic_launcher_foreground.xml` (tüm parçalar 66 dp güvenli alanda)
- Android 13+ temalı ikon: `ic_launcher_monochrome.xml`
- Kehribar nokta yalnızca "yeni / onay bekliyor" anlamında kullanılır, logoda da bu fikri taşır

## Bilgi mimarisi

Alt gezinme, 4 sekme:

| Sekme | İçerik |
|---|---|
| **Günlük** | Gün / Takvim / Ay görünümleri, günün toplamları, işlem listesi |
| **Onay** | Otomatik yakalanan, onay bekleyen işlemler. Rozet bekleyen sayısını gösterir |
| **Hesaplar** | Bakiyeler, kart detayı (ekstre, son ödeme, taksitler), kart son 4 hane eşleme |
| **Plan** | Bütçeler, istatistik, abonelikler |

**Ayarlar** üst çubuktaki dişli simgesinden açılır: kategoriler, işyeri kuralları, bildirim erişimi, kilit, yedek.

## Renk anlamları

| Anlam | Kural |
|---|---|
| Gider | Ana metin rengi + `−` işareti |
| Gelir | Yeşil + `+` işareti |
| Transfer | Çift ok simgesi + "Transfer" etiketi |
| Onay bekliyor | Kehribar (amber) zemin üzerinde metin |
| Uyarı / bütçe aşımı | Kırmızı. **Yalnızca bunun için.** |
| Otomatik yakalandı | İşlem satırında küçük vurgu rengi nokta |

Renk asla tek bilgi taşıyıcısı değildir: her zaman işaret, simge veya etiketle desteklenir.

## Para biçimi

- `1.250,00 ₺`: binlik ayırıcı nokta, ondalık virgül, simge sonda boşlukla
- Tabular (sabit genişlikli) rakamlar, tutarlar sağa hizalı
- Kod tarafında `Long` kuruş, gösterimde `NumberFormat` (`tr-TR`)

## Bileşen kuralları

**İşlem satırı:** avatar (işyeri baş harfleri veya kategori simgesi), işyeri adı, `kategori · hesap · saat`, sağda tutar. Min. yükseklik 56 dp (A).

**Onay kartı:**
- Başlık: işyeri + tutar. Alt satır: `<Banka> bildirimi · saat`
- Çipler: kart, önerilen kategori (vurgu), taksit, eksik bilgi (amber)
- Aksiyonlar: `Yok say` (metin), `Düzenle` (ikincil), `Onayla` (birincil)
- Hesap belirsizse birincil aksiyon `Hesap seç` olur. Belirsiz kayıt tek dokunuşla kaydedilmez.
- Kategori değiştirilirse: "**X için bu kategoriyi hatırla**" (varsayılan açık)
- Sağa kaydır → onayla, sola kaydır → yok say. Her ikisinin de düğme karşılığı ve "Geri al" snackbar'ı var.

**Hızlı ekleme (alt panel):**
`+ İşlem` → sayı klavyesi açık gelir → tutar → `Kaydet`. Üç dokunuş.
Varsayılanlar: Gider, bugün, son kullanılan hesap, kategori isteğe bağlı (son kullanılan önerilir).

## Onboarding / bildirim izni

1. "Harcamalarını nasıl eklemek istersin?" → **Otomatik yakalamayı kur** / **Elle başla**
2. Uygulama içi açıklama ekranı (Google Play "prominent disclosure"): ne okunur, ne saklanır, cihaz dışına çıkmaz, nasıl kapatılır
3. **Kabul et ve ayarları aç** → sistem Bildirim erişimi ekranı. Geri tuşu onay sayılmaz.
4. Dönüşte durum ekranı: "Bildirim erişimi açık. Sonraki banka harcaman Onay Kutusu'na düşecek."
5. Banka seçimi: hangi bankaların bildirimleri işlensin? (yüklü banka uygulamaları otomatik işaretli)
6. Xiaomi/Samsung/Huawei ise pil optimizasyonu rehberi

## Erişilebilirlik

- Dokunma alanı ≥ 48×48 dp
- Metin kontrastı ≥ 4,5:1, iki temada da kontrol edilir
- Büyük yazı tipinde satır kesilmez, yüksekliği artar
- TalkBack: "Migros, gider, 245 lira 50 kuruş, Bonus kart, onay bekliyor"

## Kaçınılacaklar

1. Onay bekleyen taslakları toplamlara katmak
2. Ana ekranı grafik ve özet kartlarıyla doldurmak (grafikler Plan sekmesinde)
3. Hesap belirsizken tek dokunuşla kaydetmek
4. Aksiyonları yalnızca kaydırma hareketine bağlamak
5. Bildirim iznini zorunlu tutmak veya belirsiz anlatmak
