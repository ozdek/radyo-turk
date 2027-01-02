# Gizlilik / Privacy

## Türkçe
Dayı Radyo'da hesap, reklam ve izleme yoktur. Favorileriniz yalnızca cihazınızda saklanır.

Uygulama şu sunucularla konuşur:
- **radio-browser.info** (istasyon listesi): arama sözcüğü, ülke kodu, tür ve çaldığınız istasyonun kimliği gider. Radio Browser, dinleme sayısını bu sayede tutar. Cihaz, hesap ya da konum bilgisi gönderilmez.
- **Dinlediğiniz radyo istasyonu** ve istasyonun logosunu barındıran sunucu: yayını ve logoyu almak için, her internet bağlantısında olduğu gibi IP adresiniz bu sunucuların görebileceği bir bilgidir.

- **github.com / api.github.com** (güncelleme denetimi): uygulama, yeni sürüm olup olmadığına bakmak için GitHub'a gider ve APK'yı oradan indirir; bu sırada IP adresiniz GitHub tarafından görülebilir, başka bir bilgi gönderilmez. "Otomatik güncelleme" anahtarı Ayarlar sayfasından kapatılabilir; kapalıyken yalnızca "Güncellemeleri denetle"ye bastığınızda GitHub'a gidilir.
- **itunes.apple.com** (albüm kapağı): radyo çalan şarkıyı gönderirse, yalnızca o "Sanatçı - Şarkı" metni kapağı bulmak için Apple'ın iTunes arama servisine gönderilir; Apple IP adresinizi görebilir. Hangi radyoyu dinlediğiniz ya da kimliğiniz gönderilmez. Ayarlar sayfasındaki "Albüm kapakları" anahtarı ile kapatılabilir.
- **lrclib.net** (şarkı sözleri): sözler açıkken yalnızca çalan "Sanatçı - Şarkı" metni sözleri bulmak için LRCLIB'e gönderilir; LRCLIB IP adresinizi görebilir. "Şarkı sözleri" anahtarı ile kapatılabilir.
- **tr.wikipedia.org / en.wikipedia.org ve radyonun kendi web sitesi** (eksik logo araması): logosu olmayan bir radyo için yalnızca radyonun adı Vikipedi'de aranır ve radyonun sitesinden logo alınır; bu sunucular IP adresinizi görebilir. "Eksik logoları internetten ara" anahtarı ile kapatılabilir.
- **Oy verme:** ⋮ menüsünden oy verirseniz radio-browser.info'ya yalnızca o istasyonun kimliği gönderilir.
- **Ev ağında aktarma (yalnızca TV):** "Radyolarım ve yedek" ekranı açıkken TV, aynı ağdaki bir tarayıcının ekrandaki kodla yedeği indirip yükleyebildiği bir sayfa sunar. İnternete bir şey gönderilmez; bağlantı şifresizdir (HTTP), ekrandan çıkınca sayfa kapanır.

Çökme raporu, istatistik ya da başka bir şey gönderilmez. İzinler: internet, ağ durumu (güncellemeyi indirmeden önce mobil veri mi Wi-Fi mı olduğunu anlamak için), paket yükleme (indirilen güncellemeyi Android'in yükleyicisine vermek için), bildirim (çalan istasyonu göstermek ve kontrol etmek için), açılışta yeniden başlatma (cihaz açılınca kurduğunuz alarmı yeniden planlamak için) ve arka planda çalma (ekran kapalıyken radyoyu sürdürmek için).

## English
Dayı Radyo has no accounts, no ads and no tracking. Your favourites stay on your device.

It talks to:
- **radio-browser.info** (the station directory): your search words, country code, genre and the id of the station you play. Radio Browser uses the last one to count listens. No device, account or location data is sent.
- **The radio station you listen to** and the server that hosts its logo: to get the stream and the logo, which, as with any internet connection, can see your IP address.

- **github.com / api.github.com** (update check): the app asks GitHub whether a newer release exists and downloads the APK from there; GitHub can see your IP address, nothing else is sent. The "Otomatik güncelleme" switch on the Settings (Ayarlar) page turns the automatic check off; while it is off, GitHub is only contacted when you press "Güncellemeleri denetle".
- **itunes.apple.com** (album cover): when a station sends the playing song, only that "Artist - Song" text is sent to Apple's iTunes Search service to find the cover; Apple can see your IP address. The station you listen to and your identity are not sent. The "Albüm kapakları" switch on the Settings (Ayarlar) page turns it off.
- **lrclib.net** (lyrics): with lyrics on, only the playing "Artist - Song" text is sent to LRCLIB to find the words; LRCLIB can see your IP address. The "Şarkı sözleri" switch turns it off.
- **tr.wikipedia.org / en.wikipedia.org and the radio's own website** (missing-logo search): for a station without a logo, only the station's name is searched on Wikipedia and a logo is fetched from the station's site; these servers can see your IP address. The "Eksik logoları internetten ara" switch turns it off.
- **Voting:** if you vote from the ⋮ menu, only that station's id is sent to radio-browser.info.
- **Transfer on the home network (TV only):** while the "Radyolarım ve yedek" screen is open, the TV serves a page from which a browser on the same network can, with the code on screen, download and send the backup. Nothing goes to the internet; the connection is not encrypted (HTTP), and the page closes when you leave the screen.

No crash reports, statistics or anything else is sent. Permissions: internet, network state (to tell mobile data from Wi-Fi before downloading an update), install packages (to hand a downloaded update to Android's installer), notifications (to show and control the station that is playing), boot completed (to re-schedule the alarm you set after a restart) and foreground media playback (to keep the radio going with the screen off).
