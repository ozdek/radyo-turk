<div align="center"><img src="docs/img/banner.jpg" width="720" alt="Dayı Radyo"></div>

<div align="center">

[![Latest release](https://img.shields.io/github/v/release/ozdek/radyo-turk?color=E9702E&label=latest%20release)](https://github.com/ozdek/radyo-turk/releases/latest)
[![Total downloads](https://img.shields.io/github/downloads/ozdek/radyo-turk/total?color=E9702E&label=total%20downloads)](https://github.com/ozdek/radyo-turk/releases)
[![License: GPL-3.0](https://img.shields.io/badge/license-GPL--3.0-1D2F3D)](LICENSE)
[![Telegram](https://img.shields.io/badge/Telegram-firetvturk-1D2F3D)](https://t.me/firetvturk)

</div>

# Dayı Radyo

[Türkçe](README.md) · **English** · [Website](https://ozdek.github.io/radyo-turk/)

A free, ad-free, open-source Android internet radio player for stations from Turkey **and the whole world**, listed from the community
directory [radio-browser.info](https://www.radio-browser.info/). Turkey is the default country; you can pick any country or
"Whole world". **It keeps playing with the screen off and the app in the background.** Works on phones, tablets,
Android TV / Fire TV and Android Auto.

**Languages (14):** Türkçe, English, Deutsch, Français, Español, Português, Italiano, Русский, العربية (right-to-left), हिन्दी,
Bahasa Indonesia, 日本語, 한국어, 中文. The app follows your device's language (English if it is not one of these); in Turkey
(by time zone) it stays Turkish. You can choose another one under **Settings > Language**.

## Screenshots

**Phone**

![Phone: home, player, discover, favourites](docs/img/ekran-telefon-en.png)

**Android TV**

![Android TV: home and discover](docs/img/ekran-tv-en.png)

**Tablet**

![Tablet: home with the player at the side](docs/img/ekran-tablet-en.png)

<sub>Rendered with sample data; initials stand in for station logos.</sub>

## Download
- **Phone:** <https://github.com/ozdek/radyo-turk/releases/latest/download/dayi-radyo.apk>
- **Android TV / Fire TV:** code for the Downloader app: **9447608**
- **Telegram:** <https://t.me/firetvturk>

Automatic updates are on: the app downloads a new release in the background (not on mobile data), shows what changed when you open it,
and installs it only after you confirm. You can check by hand or turn this off in **Settings**. The download total counts every
file of every release (APKs, checksums, in-app updates), so it is higher than the number of people.

## Beta
New features are tried first on the **beta** channel: a separate app ("Dayı Radyo β") that installs next to the stable one, updates from
its own pre-releases and leaves the stable app alone. Beta builds are marked "Pre-release" on the
[Releases](https://github.com/ozdek/radyo-turk/releases) page (`dayi-radyo-beta.apk`).

## Features
**New in 2.1**
- **New interface:** a **home** page with your last station, favourites, what is trending in Turkey and genres (you choose which genres
  in Settings); a **discover** page with search, filters and countries.
- **Themes:** dark, light, black (AMOLED), system. The player takes its colour from the cover of the current song (can be turned off).

**New in 2.0**
- **Countries** list (with flags and station counts), **history** (stations and songs), list/grid view, compact list.
- **Player pages:** cover, station info, recently heard songs and **lyrics** (LRCLIB); the ⋮ menu has details, share, vote, alarm and change logo.
- **Missing logos** are looked up automatically (directory, the station's site, Wikipedia); otherwise initials are shown. You can set your own logo.
- **Built-in equalizer**, **radio alarm clock** (choose the days), **add your own station**, **M3U/PLS** and backup import/export,
  mobile data warning, resume when headphones are plugged in.
- Sorting (popular, A-Z, trending, new, votes), genre and language pickers.

**Listening**
- Most-played stations first (broken links filtered out), any country, genre buttons and search by name across all genres.
- Background playback with controls in the notification, on the lock screen and from headphone and Bluetooth buttons.
  Swiping the app away from recent apps stops the radio.
- Reconnects automatically if the connection drops.
- Sleep timer (15–90 min).

**Song and cover**
- If the station sends the song title (ICY), it is shown on screen, in the notification and in the car.
- **Album cover:** found through an iTunes search for "Artist - Title"; if unsure, the station logo stays. Only the song text is sent.
  Can be turned off.

**Look**
- **Full-screen player** (default) with cover, scrolling song title, favourite, sleep, equalizer, stop and previous/next station.
  Lists keep a small player at the bottom; on tablets the player sits beside the list.
- Optional **split screen**: the player stays beside the list, or below it on an upright phone.
- A separate remote-friendly interface for Android TV / Fire TV.

**Favourites and lists**
- Favourites are stored on the device; drag to reorder on phones, or use **Reorder** on TV. The app can open on your favourites.
- **Previous / next station** moves through the list you started from.
- A station listed twice is shown once. You can hide stations and bring them back from the hidden page.

## Devices
- **Phone and tablet:** touch interface (tabs for home, discover, favourites and settings; on the left on tablets).
- **Android TV / Fire TV:** side menu, large cards, clear focus highlight. OK plays; holding OK (or the menu key) opens favourite,
  hide and other options.
- **Android Auto:** appears as a media app (favourites, most played, genres, countries, voice commands). Apps installed outside
  Google Play need **"Unknown sources"** turned on once: open Android Auto settings on the phone → tap the version number 10 times →
  ⋮ at the top right → **Developer settings** → tick **Unknown sources**, then restart Android Auto.
- Wear OS is not supported.

## Project layout
| Module | Contents |
|---|---|
| `core` | Pure Kotlin: API paths, JSON parsing, favourites encoding, duplicate detection, cover and lyrics matching, M3U/PLS, backup, update check. Has JVM tests (`./gradlew :core:test`) |
| `app` | Compose UI, `PlaybackService` (ExoPlayer + MediaLibrarySession, equalizer), network, favourites, history, alarm, settings |

Android 8.0+ (minSdk 26). Many stations stream over plain `http`, so `usesCleartextTraffic` is on.

## Building
```bash
./gradlew :core:test
./gradlew :app:assembleDebug
```
APK: `app/build/outputs/apk/debug/`. GitHub Actions runs the core tests and builds on every push. Releasing: [RELEASING.md](RELEASING.md) (Turkish).

## Privacy
No device or user information is sent. The full list of outgoing requests is in [PRIVACY.md](PRIVACY.md): to
radio-browser.info the search text, country code and the ID of the station you play or vote for; to GitHub the update check; to iTunes
(if covers are on) and LRCLIB (if lyrics are on) only the "Artist - Title" text; to Wikipedia and the station's own site (when looking
for a missing logo) the station's name and site. The cover, lyrics and logo lookups can be turned off in Settings.
The badges on this page are loaded from shields.io (only for people who open this page).

## License
GPL-3.0, see [LICENSE](LICENSE) and [NOTICE](NOTICE).
The broadcasts belong to their owners; the app only plays stations listed in the radio-browser.info directory.
