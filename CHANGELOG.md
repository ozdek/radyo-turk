# Changelog

## 1.7.0 — beta

### Fixed
- Beta güncellemesi: GitHub sürümleri etiket adına göre metin olarak sıraladığı için beta.10, beta.9'dan eski sanılıyordu; artık en yüksek beta numarası seçilir.

### Added
- Kendi radyonu ekle (yayın adresiyle, favorilere eklenir); M3U/PLS çalma listesi içe ve dışa aktarma.
- Alarm: gün seçimi (hafta içi/sonu dahil) ve kendiliğinden kapanma süresi. Pil tasarrufu kısayolu.
- Logo arama düzeyi (Sıkı / Dengeli / Agresif, varsayılan Agresif): aynı akış adresli kayıtlar, "FM/Radyo" sözcüksüz ad eşleşmesi, sitenin daha çok simgesi ve manifesti, akış adresinden tahmin edilen site, gevşek Vikipedi eşleşmesi. "Logoları yeniden ara" düğmesi.
- Radyoya özel logo: ⋮ → Logoyu değiştir (web adresi ya da galeriden resim); otomatiğe dönülebilir.
- Ülke sırası: A-Z (varsayılan) ya da istasyon sayısına göre; Türkiye her zaman başta (Ülkeler sekmesi, ülke menüsü, TV). Ayarlar'dan ya da sekmedeki düğmeden değişir.
- Eksik logolar: logosu olmayan radyolar için dizinde (aynı radyonun başka kaydı), web sitesinde ve Vikipedi'de logo aranır (Ayarlar'dan kapatılabilir); bulunmazsa addan türeyen renkli, baş harfli simge gösterilir.
- Şarkı sözleri: oynatıcıda dördüncü sayfa (LRCLIB; Ayarlar'dan kapatılabilir, varsayılan açık). Radyo "Sanatçı - Şarkı" gönderiyorsa otomatik aranır.
- Ülkeler sekmesi: bayrak ve istasyon sayısıyla tüm ülkeler (telefon ve TV); birine dokununca radyoları listelenir.
- Uygulama içi ekolayzır (bantlar, ön ayarlar, kaydedilir); cihazın sistem ekolayzırına bağlı değil.
- Bağlantılar (YouTube, Spotify, şarkı sözü, web sitesi, Telegram, GitHub, harici oynatıcı) uygulama seçtirerek açılır.
- Kompakt liste, Türler/Diller üst sekmesi, ⋮ menüsünde "Alarm kur", oynatıcıda ekolayzır düğmesi.
- TV: ızgara görünümü ("Görünüm" düğmesi), oynatıcıda Kapak/Bilgi/Şarkılar düğmeleri, geçmişteki şarkıya dokununca kopyala/ara.
- Izgara görünümü (logo kutucukları, uzun basınca menü), AMOLED siyah tema, yuvarlak logolar.
- Çalar saat radyo (favorilerden bir radyo, günlük, telefon yeniden açılınca korunur) ve ekolayzır (cihazın ses efektleri ekranı).
- Geçmiş sekmesi: dinlenen radyolar ve duyulan şarkılar (kalıcı); şarkıya dokununca kopyala, YouTube / Spotify / şarkı sözü ara. TV menüsünde Geçmiş.
- Ayarlar: yedek (favoriler, gizlenenler, geçmiş) dışa/içe aktarma, mobil veri uyarısı, açılışta çal (son radyo / ilk favori), kulaklık takılınca devam et.
- ⋮ istasyon menüsü: ayrıntılar, paylaş, web sitesi, akış adresini kopyala, harici oynatıcıda aç, oy ver, gizle, favori. İstasyon verisine web sitesi, dil, oy, trend eklendi (eski favoriler bozulmaz).
- Sıralama sekmeleri (Popüler, Trend, Yeni, Oy), tür ve dil seçici (tüm dizin); satırlarda bayrak ve trend oku. TV'de "Sıra" düğmesi.
- Alt-sayfa oynatıcı: tam ekran oynatıcı alttan kayarak açılır, aşağı çekilince kapanır; alt çubuğu yukarı kaydırınca açılır. Telefonda üç sayfa: kapak, istasyon bilgisi, dinlenen şarkılar.
- Ayarlar sekmesi: oynatıcı ve güncelleme ayarları Hakkında'dan buraya taşındı; Gizlenenler ve Hakkında Ayarlar'ın altında (telefon). TV menüsüne Ayarlar eklendi.
- Beta channel: "Dayı Radyo β", a separate app that installs next to the stable one and follows the beta pre-releases.

## 1.6.2 — 2026-12-18

### Changed
- The About page describes the app as a radio player for Turkey **and the world** (it always could play any country), in Turkish
  and English. README likewise.

## 1.6.1 — 2026-12-18

### Fixed
- **Search looks through every genre** of the chosen country. Before, a genre button that was still selected (for example "pop")
  also limited the search, so a radio of another genre was not found; now typing a name ignores the genre (and the button shows
  as not selected).
- **Genre buttons ask under every name a genre goes by**: "klasik" also asks for "classical", "haber" for "news", "türkü" for
  "turku", "dini" for "religious"/"islamic", "spor" for "sports". Many radios are tagged in English, so "klasik" often came up empty.
- TV, split screen: more room for the station list (narrower side menu and cover panel, smaller texts and logos), and a
  station name that does not fit scrolls by itself.
- TV: the sleep-timer button shows only the moon (and the minutes left while it runs), without the word "Uyku".

## 1.6.0 — 2026-12-18

### Added
- **Favourites can be arranged**: "Sırala" (phone) / "Sırala" row (TV) shows up, down and remove for each favourite. The order is kept
  (new favourites go to the end; before, they were alphabetical).
- **Open on the favourites** (About → "Açılışta favorilerden başla", off by default).
- **Next/previous inside the favourites**: a radio started from the Favoriler page walks through the favourites with next/previous
  (remote keys, notification, full-screen player); started from the station list it walks through that list.

### Fixed
- TV, split screen: the station list was squeezed so only logos and buttons showed. The side menu is narrower and the cover
  panel takes a smaller share, so the station names are readable again.

## 1.5.1 — 2026-12-17

### Fixed
- Full-screen player: the top row no longer hides under the status bar and the buttons at the bottom no longer sit under
  the navigation bar (the page now keeps clear of the system bars and display cut-outs).

## 1.5.0 — 2026-12-17

### Changed
- **Split screen with a big cover.** While a radio plays, half of the screen shows its cover (the station's logo when the
  song has none) over a blurred copy of itself, with the song, the station and the play/pause, stop and sleep-timer buttons.
  Wide screens (TV, tablets, phones on their side): stations on the left, cover on the right. Upright phones: stations above,
  cover below. This replaces the small bar at the bottom.
- **Full-screen player** (About → "Tam ekran oynatıcı", off by default): picking a radio opens a music-player page with the
  big cover, the song, heart, sleep timer, stop, previous/next station and a "CANLI" line; the lists keep a small bar at the
  bottom that opens it again. Upright and on its side, phone, tablet and TV; Back or the arrow closes it.

## 1.4.0 — 2026-12-17

### Added
- **Album covers.** When a station sends the playing song ("Artist - Song"), the cover is looked up on iTunes and shown in
  the now-playing bar, the notification, the lock screen and the car. Without a sure match the station's logo stays. Only the
  song text is sent. On by default; turn it off in About ("Albüm kapakları").

## 1.3.8 — 2026-12-17

### Fixed
- The song a station sends (ICY title) now shows in the app, the notification and the car. The player ignored it because
  the item already carried a title ("Canlı yayın"); the song is now written into the item, without reloading the stream.

## 1.3.7 — 2026-12-17

### Added
- About page: a "Tanılama" box for the playing station: whether the stream offers song titles (ICY header), the last title it
  sent, and the title the player holds. It shows where song information gets lost when a station shows none.

## 1.3.6 — 2026-12-17

### Changed
- Swiping Dayı Radyo away from the recent apps now stops the radio and removes the notification. Minimising the app or
  turning the screen off still keeps it playing; the notification's Stop button is unchanged.

## 1.3.5 — 2026-12-17

### Changed
- Now playing: when the station sends no song information the line says "Canlı yayın · radyo şarkı bilgisi göndermiyor"
  (a station that sends only its own name as the "song" counts as sending nothing), so you can tell which stations
  really report the playing song.

## 1.3.4 — 2026-12-17

### Changed
- New logo: the Dayı Radyo badge (Dayı with tea, backgammon and the radio) replaces the old icon, TV banner and README image.

## 1.3.3 — 2026-12-14

### Changed
- **Next / previous station.** The remote's next/previous and fast-forward/rewind keys (Android TV, Fire TV, phone headsets),
  the notification and the car now switch to the next or previous station in the list you picked from (wrapping round at the
  ends), instead of trying to wind a live stream. Picking a station in the car queues the rest of that car list too.

## 1.3.2 — 2026-12-14

### Added
- **Hakkında**: "Teşekkürler" section, thanking Aykut Çakır for the idea and testing.

## 1.3.1 — 2026-12-14

### Added
- **Android Auto: Ülkeler.** A new "Ülkeler" folder on the car screen: quick countries first (Türkiye, Tüm dünya, Almanya,
  Hollanda, Fransa, Birleşik Krallık, ABD) and "Tüm ülkeler (A–Z)" with every country. Each country
  has its most listened stations and its own genre folders ("Türler"). The existing folders keep showing Türkiye.

## 1.3.0 — 2026-12-14

### Added
- **Hakkında** (About) page on the phone and the TV: what Dayı Radyo does, the version, the Telegram channel
  (t.me/firetvturk) and the source code.
- **Updates**: a "Güncellemeleri denetle" button, and automatic updates: at start-up (at most every 12 hours) the app looks
  for a newer release on GitHub, downloads it when not on mobile data, checks its size and SHA-256, and shows a strip
  "Yüklemeye hazır". Installing is one tap on Android's own confirmation (Android doesn't allow silent installs outside
  Google Play); the first time, "Install unknown apps" must be allowed for Dayı Radyo. The automatic check can be turned off.

## 1.2.3 — 2026-12-12

### Fixed
- Android Auto said "Dayı Radyo isn't working right now": the app refused the car's request for its station lists.
  The car can now browse Favourites, the most listened stations and genres.
- Android Auto (and the system's media controls) can resume the last station played.

## 1.2.2 — 2026-12-11

### Fixed
- Tapping the media notification (or the lock-screen player) while the radio plays in the background now opens
  the app. It did nothing before.

## 1.2.1 — 2026-12-11

### Changed
- Every release now also carries the APK under a fixed name, so
  `https://github.com/ozdek/radyo-turk/releases/latest/download/dayi-radyo.apk` always gives the newest version.
  The app itself is unchanged from 1.2.0.

## 1.2.0 — 2026-12-11

### Added
- **Hide radios**: a radio the directory lists twice is shown once (same name or same stream; on by default), and any
  radio can be hidden by hand with the eye icon. The new **Gizlenenler** page lists both kinds and brings any of them
  back; the automatic hiding can be switched off there. Hidden radios are also left out of the car's lists.
- **Stop button**: the media notification, the lock screen and the car now have a Stop button next to Pause.

## 1.1.0 — 2026-12-11

### Added
- **Android Auto**: Dayı Radyo shows up in the car's media apps, with Favourites, the most listened stations and genres,
  and voice commands ("Dayı Radyo'da … çal"). Apps installed outside Google Play appear in Android Auto only after
  turning on "Unknown sources" in its developer settings (see README).
- The mini player now shows what is playing even when it was started from the car.

## 1.0.0 — 2026-12-11

### Added
- First public release.
- Station list from radio-browser.info: most listened first, broken links left out, Turkey by default, with a country
  drop-down, search by name and genre filters.
- Plays in the background (screen off, app closed) with a media notification, lock-screen and headset-button controls,
  the station's logo and the song it is playing.
- Favourites, a sleep timer (15–90 minutes) and automatic reconnect when a stream drops.
- Phone and tablet screens, and a remote-control screen for Android TV and Fire TV.
