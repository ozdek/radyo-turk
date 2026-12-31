# Sürüm yayınlama / Releasing

Bir sürüm, `v` ile başlayan bir etiket (tag) atılınca `.github/workflows/release.yml` tarafından derlenir, imzalanır ve GitHub Releases'a konur.

## Bir kez yapılacaklar (imza anahtarı)
**Kısa yol:** kendi bilgisayarınızda (JDK, `gh auth login` yapılmış GitHub CLI ve openssl ile) depoda şunu çalıştırın;
anahtarı üretir, şifreleri `~/dayi-radyo-signing/` altına yazar ve aşağıdaki 4 sırrı ekler:

```bash
./scripts/setup-signing.sh
```

Sonra `~/dayi-radyo-signing/` klasörünü yedekleyin. Aşağıdaki elle yöntem aynı işi adım adım yapar.

### Elle
Anahtarı **kaybetmeyin ve paylaşmayın**: aynı anahtarla imzalanmayan bir APK, yüklü sürümün üzerine güncelleme olarak kurulmaz.

```bash
keytool -genkeypair -v -keystore dayi-radyo.jks -alias dayi-radyo -keyalg RSA -keysize 4096 -validity 36500
base64 -w0 dayi-radyo.jks > dayi-radyo.jks.b64
```

GitHub'da repo → Settings → Secrets and variables → Actions → New repository secret ile şu dört sırrı ekleyin:

| Sır | Değer |
|---|---|
| `KEYSTORE_BASE64` | `dayi-radyo.jks.b64` dosyasının içeriği |
| `KEYSTORE_PASSWORD` | anahtar deposu şifresi |
| `KEY_ALIAS` | `dayi-radyo` |
| `KEY_PASSWORD` | anahtar şifresi |

Anahtar dosyasını ve şifrelerini güvenli bir yerde (parola yöneticisi) yedekleyin. Depoya **eklemeyin** (`.gitignore` zaten `*.jks` dosyalarını dışarıda tutar).

## Her sürümde
1. `app/build.gradle.kts` içinde `versionName` ve `versionCode` değerlerini artırın (`versionCode` her sürümde büyümeli).
2. `CHANGELOG.md` dosyasına `## <sürüm> — <tarih>` başlığıyla bir bölüm ekleyin; sürüm notları buradan alınır. Notlar **iki dilde** yazılır: bölümün içinde önce `### Türkçe`, sonra `### English`
   başlığı olur; biri eksikse Release iş akışı durur.
3. `main`'e birleştirin, sonra yayınlayın. İki yol var:

**Telefondan ya da tarayıcıdan (en kolayı):** repo → **Actions** → soldan **Release** → **Run workflow** → dal `main` →
yeşil **Run workflow**. Sürüm `versionName`'den okunur, `v<sürüm>` etiketi `main`'in son commit'ine atılır ve yayınlanır.
O etiket zaten varsa iş akışı durur (önce `versionName`'i artırın).

**Terminalden:** etiketi GitHub'daki `main`'e atın:

```bash
git fetch origin && git tag v1.0.0 origin/main && git push origin v1.0.0
```

İş akışı etiketin `versionName` ile aynı olduğunu denetler, testleri çalıştırır, imzalı APK'yı derler, imzayı doğrular ve
`dayi-radyo-<sürüm>.apk` ile SHA-256 dosyasını yeni bir GitHub Release'e koyar. Aynı APK ayrıca sürümsüz `dayi-radyo.apk` adıyla da yüklenir.

## Hep son sürüme giden indirme bağlantısı
```
https://github.com/ozdek/radyo-turk/releases/latest/download/dayi-radyo.apk
```
Bu adres her yeni sürümde kendiliğinden güncel APK'ya gider. Downloader kodunu (AFTVnews) bu adresle oluşturun, böylece kodu
her sürümde değiştirmeniz gerekmez. Ön sürümler (`-` içeren etiketler, taslaklar) "latest" sayılmaz.
