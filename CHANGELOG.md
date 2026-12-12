# Changelog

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
