# Banka Bildirimleri ve Ayrıştırma Stratejisi

## Araştırma sonucu (Kasım 2026)

Türk bankaları harcama bildirimi şablonlarını **resmi olarak yayınlamıyor**. Açık kaynakta (GitHub) Türk banka SMS/push bildirimi ayrıştıran bir proje de bulunamadı. Var olanlar PDF ekstre okuyucular, örneğin `Ekstrem` ve `Harcama-Takibi`. Bunlar ileride *ekstre içe aktarma* özelliği için referans olabilir.

Gerçek metin parçalarının tek kamuya açık kaynağı, müşterilerin şikayet sitelerine kopyaladığı bildirimler. Bunlardan çıkan ortak kalıplar:

| Gözlenen kalıp (özet)                                                       | Çıkarım                                                                                       |
| --------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------- |
| `<son 4> ile biten kartınızla ... TL tutarında harcama yaptınız`            | En yaygın iskelet: kart son 4 + tutar + "harcama" fiili                                       |
| `sonu <son 4> ile biten kartınızdan ...`                                    | "sonu" öneki olabilir, "kartınızla" / "kartınızdan" ikisi de var                              |
| `<İŞYERİ> firmasında <tutar> TL tutarında harcama`                          | İşyeri "...firmasında", "...'dan/'den", "...'de" eklerinden sonra veya önce gelebilir         |
| `1,999.99 TL` ve `15.887 TL` ve `211,98-tl`                                 | **Tutar biçimi tutarlı değil:** ABD biçimi, kuruşsuz, birleşik "-tl"                          |
| `<Banka> kartınızla harcama yaptınız`                                       | Bazı bankalar kartın son 4 hanesini yazmıyor                                                  |
| Bazı bankaların (ör. QNB) bildiriminde işyeri adı yok                       | **İşyeri boş olabilir.** Onay Kutusu "İşyeri bilinmiyor" ile göstermeli                       |
| `İşlem size ait değilse ... arayın` / `KAPAT <son 4> yazıp ...'ye gönderin` | Bildirim sonundaki güvenlik kuyruğu atılmalı. İçindeki son 4 hane kart eşlemeye yardımcı olur |

> Not: Bunlar ikincil kaynaklardan derlendi, doğrulanmış şablonlar değil. Kesin formatlar gerçek bildirimlerle (proje sahibinin kendi telefonu ve topluluk katkıları) doğrulanacak.

## Strateji: üç katmanlı ayrıştırıcı

```
1. Bankaya özel ayrıştırıcı   (yüksek güven)  → bilinen şablon tam eşleşirse
2. Kullanıcı şablonu          (yüksek güven)  → "Bu bildirimi tanıt" ile öğretilmiş kalıp
3. Genel Türkçe ayrıştırıcı   (orta/düşük)    → anahtar kelime + tutar + işyeri sezgisi
```

Güven düşükse işlem yine Onay Kutusu'na düşer ama eksik alanlar amber çiple işaretlenir. Hiçbir şey yakalanmazsa bildirim **"Tanınmayan banka bildirimi"** olarak kullanıcıya önerilir: *Bunu tanıtmak ister misin?*

### Genel ayrıştırıcı kuralları

**1. Sınıflandırma (anahtar kelimeler, küçük harf ve Türkçe karakter normalizasyonu sonrası):**

| Tür | Tetikleyiciler | Hariç tutanlar |
|---|---|---|
| Gider | `harcama`, `alışveriş`, `ödeme yapıldı`, `işlem yapıldı`, `çekildi`, `provizyon` | `iade`, `iptal` |
| İade (gelir) | `iade`, `iptal edildi`, `geri ödendi` | |
| Gelen para | `hesabınıza ... gönderildi/yatırıldı`, `gelen havale/eft/fast` | |
| Giden transfer | `havale/eft/fast ... gönderildi` (hesabınızdan) | |
| Nakit avans | `nakit avans` | |
| **Yok say** | `şifre`, `doğrulama kodu`, `onay kodu`, `tek kullanımlık`, `OTP`, `kampanya`, `fırsat`, `puan kazan`, `kredi teklifi` | |

**2. Tutar:** `(?:TL|₺|TRY)?\s*([0-9][0-9.,]*)\s*(?:-?\s*(?:TL|₺|TRY))?` ile adaylar bulunur. Ondalık ayırıcı kuralı şöyle: son ayırıcının ardından **tam 2 rakam** geliyorsa o ondalıktır, diğer ayırıcılar binliktir. Değilse hepsi binliktir. Örnekler:
- `1.250,00` → 1250.00
- `1,999.99` → 1999.99
- `15.887` → 15887
- `211,98-tl` → 211.98

Birden fazla tutar varsa (ör. "kalan limitiniz 9.999,99 TL") `limit`, `bakiye`, `kalan`, `toplam borç` sözcüklerine yakın olanlar elenir.

Döviz: `USD`, `EUR`, `$`, `€`. Orijinal tutar saklanır, TL karşılığı bildirimde varsa o da alınır.

**3. Kart:** `(?:sonu\s*)?(\d{4})\s*ile\s*biten` veya `\*{2,}\s*(\d{4})` veya `KAPAT\s+(\d{4})`

**4. İşyeri:** sırayla şu kalıplar denenir:
- `(.+?)(?:'?[dt][ae]n|'?[dt][ae])\s+[0-9.,]+\s*TL` → "MIGROS'tan 245,50 TL"
- `(.+?)\s+firmasında`
- `([A-ZÇĞİÖŞÜ0-9 .*/&-]{3,})\s+(?:[0-9.,]+\s*TL)`: büyük harfli blok

Sonra normalizasyon: `TIC.`, `A.Ş.`, `LTD`, `ŞTİ`, şube numaraları ve şehir adları atılır, ödeme aracısı önekleri (`IYZICO/`, `PAYTR*`, `MOKA/`, `PAPARA*`) ayrılıp gerçek işyeri kısmı alınır.

**5. Saat:** bildirimin `postTime` değeri esas alınır. Metinde tarih/saat varsa ve farklıysa metindeki kullanılır (gecikmeli bildirimler için).

### Tekrar engeli

Aynı **(tutar, kart son 4 veya banka)** ±3 dakika içinde ikinci kez gelirse (push + SMS veya bildirimin güncellenmesi) tekrar sayılır. `StatusBarNotification.key` aynıysa ve metin değişmediyse doğrudan atılır.

## Hedef bankalar ve uygulama paket adları

> Paket adları **doğrulanacak**. Play Store `id=` değerinden ve gerçek cihazdan teyit edilmeli.

| Banka | Paket adı (doğrulanacak) | Durum |
|---|---|---|
| Garanti BBVA | `com.garanti.cepsubesi` | doğrulanmadı |
| İş Bankası (İşCep) | `com.pozitron.iscep` | doğrulanmadı |
| Akbank | `com.akbank.android.apps.akbank_direkt` | doğrulanmadı |
| Yapı Kredi | `com.ykb.android` | doğrulanmadı |
| Ziraat Bankası | `com.ziraat.ziraatmobil` | doğrulanmadı |
| Enpara | `finansbank.enpara` | doğrulanmadı |
| QNB | `com.finansbank.mobile.cepsube` | doğrulanmadı |
| VakıfBank | `com.vakifbank.mobile` | doğrulanmadı |
| Halkbank | `com.tmobtech.halkbank` | doğrulanmadı |
| DenizBank | `com.denizbank.mobildeniz` | doğrulanmadı |
| TEB | `com.teb` | doğrulanmadı |
| ING | `com.ingbanktr.ingmobil` | doğrulanmadı |
| Papara | `com.mobillium.papara` | doğrulanmadı |

**SMS:** Varsayılan SMS uygulamasının bildirimi de dinlenir (`com.google.android.apps.messaging`, `com.samsung.android.messaging` vb.). Bildirim başlığı gönderici adıdır (ör. `GARANTiBBVA`) ve bankayı tanımak için kullanılır. Bu yöntemle `READ_SMS` izni gerekmez.

## Kaynaklar

- Şikayetvar: banka harcama bildirimi alıntıları içeren kullanıcı şikayetleri (ör. [Garanti BBVA kredi kartı mesaj](https://www.sikayetvar.com/garanti-bbva/kredi-karti/mesaj-geldi), [Denizbank işlem SMS](https://www.sikayetvar.com/denizbank/islem/sms), [Apple COM/BILL](https://www.sikayetvar.com/apple/apple-combill-onayim-olmadan-kartimdan-para-cekildi), [QNB bildirim](https://www.sikayetvar.com/qnb-turkiye/kredi-karti-harcamalarim-icin-bildirim-alamiyorum-guvenligim-tehlikede), [Trendyol SMS](https://www.sikayetvar.com/trendyol/trendyol-siparis-vermedigim-halde-tarafima-sms-gelmesi), [Enpara harcama itirazı](https://www.sikayetvar.com/enpara/harcama-itirazi))
- [Dijitalportal: banka bildirimi doğrulama](https://dijitalportal.com/banka-odeme-bildirimi-gibi-gorunen-mesajlari-dogrulama-yontemi/)
- PDF ekstre ayrıştırıcılar: [Ekstrem](https://github.com/mhmmtbg/Ekstrem), [Harcama-Takibi](https://github.com/hhakanguner-droid/Harcama-Takibi)
