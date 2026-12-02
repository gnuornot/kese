# Gizlilik

Kese'nin temel ilkesi: **senin finansal verin yalnızca senin telefonunda kalır.**

## Ne okunur?

Bildirim erişimi açıldığında Android tüm bildirimleri uygulamaya iletir. Kese bunları şu şekilde işler:

1. Bildirimi gönderen uygulamanın paket adına bakılır.
2. Paket adı, kullanıcının **etkinleştirdiği** banka uygulamalarından ya da SMS uygulamasından değilse bildirim hemen atılır, hiçbir yere yazılmaz.
3. Banka bildiriminden yalnızca şunlar çıkarılır: tutar, para birimi, işyeri adı, işlem türü, saat ve kartın son 4 hanesi.
4. Tek kullanımlık şifre (OTP), kampanya ve güvenlik bildirimleri tanınır ve **kaydedilmez**.
5. Ham bildirim metni yalnızca kullanıcı "bu bildirimi tanıt" ekranını kullanırsa ve yalnızca cihazda saklanır.

## Ne gönderilir?

Hiçbir şey. Kese'nin sunucusu, analitik SDK'sı, reklam SDK'sı veya çökme raporlama servisi yoktur. Uygulama `INTERNET` izni istemez.

> Not: Google Drive'a şifreli yedek özelliği eklenirse, yedek dosyası kullanıcının kendi şifresiyle cihazda şifrelenip kullanıcının kendi Drive hesabına yüklenir. Bu durumda `INTERNET` izni eklenecek ve bu belge güncellenecek.

## Veri nerede?

Uygulamanın özel depolama alanındaki şifreli bir SQLite veritabanında. Uygulama kaldırıldığında silinir.

## İzni nasıl kapatırım?

*Ayarlar → Bildirimler → Bildirim erişimi → Kese* kapat. Ya da uygulama içinden *Ayarlar → Otomatik yakalama*.
