<div align="center"><img src="docs/img/banner.jpg" width="720" alt="Dayı Radyo"></div>

<div align="center">

[![Son sürüm](https://img.shields.io/github/v/release/ozdek/radyo-turk?color=E9702E&label=son%20s%C3%BCr%C3%BCm)](https://github.com/ozdek/radyo-turk/releases/latest)
[![Toplam indirme](https://img.shields.io/github/downloads/ozdek/radyo-turk/total?color=E9702E&label=toplam%20indirme)](https://github.com/ozdek/radyo-turk/releases)
[![Lisans: GPL-3.0](https://img.shields.io/badge/lisans-GPL--3.0-1D2F3D)](LICENSE)
[![Telegram](https://img.shields.io/badge/Telegram-firetvturk-1D2F3D)](https://t.me/firetvturk)

</div>

# Dayı Radyo

Türkiye'nin ve dünyanın radyolarını [radio-browser.info](https://www.radio-browser.info/) topluluk dizininden listeleyen, ücretsiz,
reklamsız ve açık kaynaklı bir Android radyo çalar. Varsayılan ülke Türkiye, ama menüden herhangi bir ülkeyi ya da "Tüm dünya"yı seçebilirsiniz.
**Ekran kapalıyken ve uygulama küçültülmüşken de çalmaya devam eder.** Telefon, tablet, Android TV / Fire TV ve Android Auto'da çalışır.

A free, ad-free, open-source Android internet-radio player for stations from Turkey **and the whole world**, using the community
directory [radio-browser.info](https://www.radio-browser.info/). Turkey is the default country; pick any country or "Tüm dünya" (all
countries) from the menu. It keeps playing in the background with the screen off. Works on phones, tablets, Android TV / Fire TV and
Android Auto.

## Ekran görüntüleri / Screenshots

**Telefon / Phone**

![Telefon: ana sayfa, oynatıcı, keşfet, favoriler](docs/img/ekran-telefon.png)

**Android TV**

![Android TV: ana sayfa ve keşfet](docs/img/ekran-tv.png)

**Tablet**

![Tablet: ana sayfa ve yan oynatıcı](docs/img/ekran-tablet.png)

<sub>Görüntüler örnek verilerle oluşturuldu; istasyon logoları yerine baş harfler görünür. / Rendered with sample data; initials stand in for station logos.</sub>

## İndirme / Download
- **Telefon:** <https://github.com/ozdek/radyo-turk/releases/latest/download/dayi-radyo.apk>
- **Android TV / Fire TV:** Downloader uygulamasında kod: **9447608**
- **Telegram:** <https://t.me/firetvturk>

Otomatik güncelleme açıktır: uygulama yeni sürümü arka planda indirir (mobil veride indirmez), açılışta neler değiştiğini gösterip sorar ve
sizin onayınızla yükler. **Ayarlar** sayfasından elle denetlenebilir ya da kapatılabilir. Toplam indirme sayısı, yayınlardaki tüm dosyaların (APK, sağlama dosyaları, uygulama içi güncellemeler) toplamıdır;
gerçek kişi sayısından fazla görünür.

## Beta
Yeni özellikler önce **beta** kanalında denenir: ayrı bir uygulama olarak ("Dayı Radyo β") kararlı sürümün yanına kurulur, kendi ön sürümlerinden
güncellenir ve kararlı sürümü etkilemez. Beta sürümleri [Releases](https://github.com/ozdek/radyo-turk/releases) sayfasında "Pre-release" olarak işaretlidir
(`dayi-radyo-beta.apk`).

## Özellikler
**2.1 ile gelenler**
- **Yeni arayüz:** kaldığınız radyo, favoriler, Türkiye'de trend olanlar ve türlerle **Ana sayfa** (hangi türlerin görüneceği Ayarlar'dan seçilir); arama, filtre ve ülkelerle **Keşfet**.
- **Temalar:** Koyu, Açık, Siyah (AMOLED), Sistem. Oynatıcı rengini çalan şarkının kapağından alır (kapatılabilir).

**2.0 ile gelenler**
- **Ülkeler** listesi (bayrak ve istasyon sayısıyla), **Geçmiş** (radyolar ve şarkılar), liste/ızgara görünümü, kompakt liste.
- **Oynatıcı sayfaları:** kapak, istasyon bilgisi, dinlenen şarkılar ve **şarkı sözleri** (LRCLIB); ⋮ menüsüyle ayrıntı, paylaş, oy ver, alarm, logo değiştir.
- **Eksik logolar** otomatik aranır (dizin, radyonun sitesi, Vikipedi); bulunmazsa baş harfli simge. Radyoya özel logo seçilebilir.
- **Uygulama içi ekolayzır**, **çalar saat radyo** (gün seçimi), **kendi radyonu ekle**, **M3U/PLS** ve yedek aktarma, mobil veri uyarısı, kulaklık takılınca devam.
- Sıralama (Popüler, A-Z, Trend, Yeni, Oy), tür ve dil seçici.

**Dinleme**
- En çok dinlenenden başlayan liste (bozuk bağlantılar elenmiş), her ülkeden radyo (varsayılan Türkiye, "Tüm dünya" dahil), tür düğmeleri ve isim araması.
  Arama, ülkedeki tüm türlerde arar. Tür düğmeleri aynı türün Türkçe ve İngilizce adlarını birlikte sorar ("klasik" + "classical").
- Arka planda çalma (ön plan servisi): bildirim, kilit ekranı, kulaklık ve Bluetooth tuşlarıyla kontrol; bildirimde Duraklat ve Durdur.
  Uygulamayı son uygulamalardan kaydırıp kapatınca radyo durur.
- Bağlantı koparsa otomatik yeniden bağlanma.
- Uyku zamanlayıcısı (15–90 dk).

**Şarkı ve kapak**
- Radyo şarkı adını gönderiyorsa (ICY) ekranda, bildirimde ve arabada gösterilir. Göndermeyen radyolarda bu da yazılır.
- **Albüm kapağı:** "Sanatçı - Şarkı" biçimindeki şarkı adından iTunes aramasıyla bulunur; emin değilse radyo logosu kalır.
  Ayarlar'dan kapatılabilir. Yalnızca şarkı metni gönderilir.

**Görünüm**
- **Tam ekran oynatıcı** (varsayılan): büyük kapak, kayan şarkı adı, favori, uyku, ekolayzır, durdur, önceki/sonraki radyo; Kapak, Bilgi, Şarkılar ve Sözler sayfaları.
  Listelerde altta küçük oynatıcı durur; tablette oynatıcı listenin yanındadır.
- İsteğe bağlı **bölünmüş ekran** (Ayarlar → "Bölünmüş ekran"): oynatıcı listenin yanında, dik telefonda altında durur.
- Android TV / Fire TV için kumandayla gezilen ayrı arayüz.

**Favoriler ve liste**
- Favoriler cihazda saklanır; telefonda (liste ve ikon görünümünde) tutup sürükleyerek, TV'de **Sırala** ile sıralanır. İsteğe bağlı olarak uygulama favorilerle açılır.
- **Önceki / sonraki radyo:** kumandanın ileri-geri tuşları, bildirim ve çalar düğmeleri seçtiğiniz listede (favorilerden başladıysanız favorilerde) gezdirir.
- Aynı radyo iki kez listelenmişse otomatik tek gösterilir; istemediğiniz radyoları radyonun menüsündeki **Gizle** ile gizleyip **Gizlenenler** sayfasından geri getirebilirsiniz.

## Cihazlar
- **Telefon ve tablet:** dokunmatik arayüz (sekmeler: Ana sayfa, Keşfet, Favoriler, Ayarlar; tablette solda. Geçmiş ana sayfadaki saat simgesinde, Gizlenenler ve Hakkında Ayarlar'ın altında).
- **Android TV / Fire TV:** sol menü, büyük kartlar, açık renkli belirgin odak; OK çalar, OK'a basılı tutmak (ya da menü tuşu) favori, gizleme ve diğer seçenekleri açar.
  Tam ekran oynatıcıda sayfalar düğmelerle seçilir; Bilgi, Şarkılar ve Sözler sayfaları yukarı/aşağı tuşlarıyla kaydırılır.
  Cihaz türü otomatik seçilir; TV ana ekranında logo ve banner ile görünür. Sığmayan radyo adları kendiliğinden kayar.
- **Android Auto:** araç ekranında medya uygulaması olarak görünür (Favoriler, en çok dinlenenler, türler, ülkeler; sesli komut).
  Google Play dışından kurulan uygulamalar için Android Auto'da bir kez **"Bilinmeyen kaynaklar"** açılmalıdır:
  telefonda Android Auto ayarları → alt kısımdaki sürüm numarasına 10 kez dokunun → sağ üstteki ⋮ → **Geliştirici ayarları** → **Bilinmeyen kaynaklar**'ı işaretleyin; Android Auto'yu kapatıp açın.
- Wear OS desteklenmez.

## Yapı
| Modül | İçerik |
|---|---|
| `core` | Saf Kotlin: API yolları, JSON ayrıştırma, favori kodlama, kopya radyo bulma, tür adları, ülke listesi, albüm kapağı eşleştirme, şarkı sözü ve logo arama, M3U/PLS, yedek, güncelleme denetimi. JVM testleri var (`./gradlew :core:test`) |
| `app` | Compose arayüz, `PlaybackService` (ExoPlayer + MediaLibrarySession, ekolayzır), ağ, favoriler, geçmiş, alarm, ayarlar |

Android 8.0+ (minSdk 26). Birçok istasyon düz `http` yayını yaptığı için `usesCleartextTraffic` açık.

## Derleme
```bash
./gradlew :core:test
./gradlew :app:assembleDebug
```
APK: `app/build/outputs/apk/debug/`. GitHub Actions her push'ta çekirdek testleri ve derlemeyi çalıştırır. Sürüm yayınlama: [RELEASING.md](RELEASING.md).

## Gizlilik
Cihaz veya kullanıcı bilgisi gönderilmez. Dışarı giden isteklerin tam listesi [PRIVACY.md](PRIVACY.md)'de: radio-browser.info'ya arama sözcüğü,
ülke kodu ve çalınan (ya da oy verdiğiniz) istasyonun kimliği; GitHub'a güncelleme denetimi; iTunes'a (kapak açıksa) ve LRCLIB'e (sözler açıksa)
yalnızca "Sanatçı - Şarkı" metni; Vikipedi'ye ve radyonun kendi sitesine (eksik logo aramasıyla) radyonun adı ve sitesi. Bunlar Ayarlar'dan kapatılabilir.
Bu sayfadaki rozetler shields.io'dan yüklenir (yalnızca bu sayfayı açanlar için).

## Lisans / Licence
GPL-3.0 — bkz. [LICENSE](LICENSE) ve [NOTICE](NOTICE).
Radyo istasyonlarının yayınları sahiplerine aittir; uygulama yalnızca radio-browser.info dizinindeki istasyonları çalar.
