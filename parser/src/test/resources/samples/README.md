# Bildirim örnekleri (test verisi)

Her `.txt` dosyası `---` ile ayrılmış örneklerden oluşur:

```
package: <bildirimi gönderen uygulama>
title: <bildirim başlığı>
text: <bildirim metni>
expect: type=<EXPENSE|INCOME|REFUND|TRANSFER_OUT|CASH_ADVANCE|IGNORE> amount=<kuruş> currency=<TRY|USD|EUR> merchant=<işyeri veya -> card=<son 4 veya ->
```

Klasörler:

- `synthetic/`: araştırmadaki kalıplardan türetilmiş **yapay** örnekler. Genel ayrıştırıcıyı test etmek için kullanılır, gerçek banka formatı olduğu iddia edilmez.
- `<banka>/`: topluluktan gelen **maskelenmiş gerçek** örnekler (ör. `garanti/`, `akbank/`).
- `private/`: `.gitignore`'da. Maskelenmemiş kendi örneklerini burada denersin, repoya girmez.
