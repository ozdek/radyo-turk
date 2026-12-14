<div align="center"><img src="docs/img/icon-512.png" width="160" alt="Dayı Radyo logo"></div>

# Dayı Radyo

Türkiye'nin en çok dinlenen radyolarını [radio-browser.info](https://www.radio-browser.info/) dizininden listeleyen,
**ekran kapalıyken ve uygulama kapalıyken de çalmaya devam eden** basit bir Android radyo çalar.

A small Android internet-radio player for Turkish stations (radio-browser.info API) that keeps playing in the background.

## Özellikler
- Radio Browser API: en çok dinlenenden başlayarak, bozuk bağlantılar elenmiş (`order=clickcount&reverse=true&hidebroken=true&countrycode=TR`),
  sayfalı liste, isim araması, etiket süzgeci (pop, haber, türkü…); ülke açılır menüden seçilir (varsayılan Türkiye, "Tüm dünya" dahil)
- Arka planda çalma: Media3 `MediaSessionService` (foreground service); bildirim, kilit ekranı ve kulaklık/Bluetooth tuşlarıyla kontrol
- Şarkı bilgisi (ICY metadata) ve istasyon logosu bildirimde
- Aynı radyo iki kez listelenmişse otomatik tek gösterilir; istemediğiniz radyoları göz simgesiyle gizleyebilir, **Gizlenenler** sayfasından geri getirebilirsiniz
- Bildirimde ve kilit ekranında Duraklat ve Durdur düğmeleri
- Favoriler (cihazda saklanır), uyku zamanlayıcısı (15–90 dk)
- Bağlantı koparsa otomatik yeniden bağlanma (5 deneme)
- Dinleme sayısı için `/json/url/{uuid}` çağrısı (Radio Browser'ın istediği şekilde)

## İndirme / Download
- **Telefon:** <https://github.com/ozdek/radyo-turk/releases/latest/download/dayi-radyo.apk>
- **Android TV / Fire TV:** Downloader uygulamasında kod: **9447608**
- **Telegram:** <https://t.me/firetvturk>

Uygulamanın içinde **Hakkında** sayfasından güncellemeler denetlenebilir; otomatik güncelleme açıktır (yeni sürümü indirir, yüklemeyi sizin onayınızla yapar).

## Cihazlar
- **Telefon ve tablet:** dokunmatik arayüz (alt sekmeler, mini oynatıcı).
- **Android TV / Fire TV:** kumanda ile gezilen ayrı arayüz (sol menü, büyük satırlar, turuncu odak çerçevesi; OK çalar, kalp favoriler, uyku düğmesi 15/30/60/90 dk arasında döner). Cihaz türü otomatik seçilir; TV ana ekranında Dayı Radyo logosu ve banner'ı ile görünür.
- Kumandanın oynat/duraklat tuşu medya oturumu üzerinden çalışır.
- **Android Auto:** araç ekranında medya uygulaması olarak görünür (Favoriler, en çok dinlenenler, türler, ülkeler; sesli komut).
  Google Play dışından kurulan uygulamalar için Android Auto'da bir kez **"Bilinmeyen kaynaklar"** açılmalıdır:
  telefonda Android Auto ayarları → alt kısımdaki sürüm numarasına 10 kez dokunun → sağ üstteki ⋮ → **Geliştirici ayarları** → **Bilinmeyen kaynaklar**'ı işaretleyin; Android Auto'yu kapatıp açın.
- Wear OS desteklenmez.

## Yapı
| Modül | İçerik |
|---|---|
| `core` | Saf Kotlin: API yolları, JSON ayrıştırma, favori kodlama. JVM testleri var (`./gradlew :core:test`) |
| `app` | Compose arayüz, `PlaybackService` (ExoPlayer + MediaSession), ağ ve favoriler |

Android 8.0+ (minSdk 26). Birçok istasyon düz `http` yayını yaptığı için `usesCleartextTraffic` açık.

## Derleme
```bash
./gradlew :core:test
./gradlew :app:assembleDebug
```
APK: `app/build/outputs/apk/debug/`. Yayınlanmış son sürüm: <https://github.com/ozdek/radyo-turk/releases/latest/download/dayi-radyo.apk>. GitHub Actions her push'ta derler ve APK'yı artifact olarak yükler.

## Gizlilik
Radio Browser'a yalnızca arama sözcüğü, ülke kodu ve çalınan istasyonun kimliği gider. Cihaz veya kullanıcı bilgisi gönderilmez.

## Lisans / Licence
GPL-3.0 — bkz. [LICENSE](LICENSE) ve [NOTICE](NOTICE). Gizlilik: [PRIVACY.md](PRIVACY.md). Sürüm yayınlama: [RELEASING.md](RELEASING.md).
Radyo istasyonlarının yayınları sahiplerine aittir; uygulama yalnızca radio-browser.info dizinindeki istasyonları çalar.
