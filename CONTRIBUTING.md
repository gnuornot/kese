# Katkı Rehberi

## En kolay katkı: banka bildirimi örneği

Ayrıştırıcıların doğru çalışması gerçek bildirim formatlarına bağlı. Bankanın bildirimlerini paylaşmak için [banka desteği isteği](../../issues/new?template=bank_support.yml) aç.

**Paylaşmadan önce mutlaka maskele:**

| Gerçek | Maskelenmiş |
|---|---|
| Ad Soyad | `AD SOYAD` |
| Kartın son 4 hanesi | `1234` |
| IBAN / hesap no | `TR00 0000 ...` |
| Bakiye / limit | `9.999,99` |

Tutarı, işyeri adını, tarih/saat biçimini ve **noktalama işaretlerini olduğu gibi bırak**. Ayrıştırıcı bunlara bakıyor.

## Kod katkısı

1. Issue aç veya var olan bir issue'ya yorum yaz.
2. `main`'den dal oluştur: `feat/...`, `fix/...`, `parser/<banka>`
3. Yeni bir banka ayrıştırıcısı ekliyorsan `parser/src/test/resources/samples/<banka>/` altına örnekleri ve testleri ekle.
4. `./gradlew check` geçmeli.
5. PR aç.

### Commit mesajları

[Conventional Commits](https://www.conventionalcommits.org/): `feat(parser): add Enpara card spend`, `fix(inbox): ...`

### Kod stili

- Kotlin resmi stil + ktlint, `.editorconfig` ile
- Compose bileşenleri `core/designsystem` içindeki token'ları kullanır; renk veya boyut sabit yazılmaz
- `parser` modülü saf Kotlin'dir, Android bağımlılığı eklenmez
