# Development

Kotlin Multiplatform with Compose Multiplatform. The app plays lectures, Quran recitations and
fatawa, and shows blog posts. Stores:
[Google Play](https://play.google.com/store/apps/details?id=com.islam.senegal) and
[App Store](https://apps.apple.com/app/islam-s%C3%A9n%C3%A9gal/id6478451492).

## Structure

- **`shared/`**: business logic: models, the Ktor API client, SQLDelight database, repositories,
  paging and the audio player interface, with `expect`/`actual` platform code.
- **`composeApp/`**: all UI (screens, navigation, theming) and ViewModels; the app version.
- **`androidApp/`**: the Android application: entry points, manifest, signing and build types.
- **`iosApp/`**: the Xcode wrapper project.
- **`desktopApp/`**: the desktop app for Linux, macOS and Windows; see its
  [README](../desktopApp/README.md).

The apps read the public API at `https://app.islamsenegal.com/api/` (pages counted by the
`X-IS-TotalPages` header). Debug Android builds take another base URL with
`make install API=<url>`, and the desktop app with `ISLAMSENEGAL_DESKTOP_API_URL`. The interface
ships in French (default and fallback), English, Arabic (right to left) and Spanish.

## Local checks

```bash
make setup   # check the JDK and Android SDK; add the placeholder google-services.json
make ci      # version check, ktlint, Android lint, unit tests, iOS Kotlin compilation, script tests
make help    # every command
```

Android builds need `androidApp/google-services.json`. `make setup` copies the placeholder from
`ci/`, which builds and runs without Firebase.

## Audio quality and listening metrics

Settings → Audio quality offers **Standard** (the default, uses less data) and **High** (the
original file). Standard prefers the API's optional `sd_audio_url`, currently a 32 kbps MP3,
and falls back to `audio_url` when SD is missing or blank. Both players and new downloads
use the saved choice. Changes leave the current item playing and update other queued items;
an already downloaded file keeps priority when opened from Downloads. Files are not redownloaded
when quality changes. Older favorites without SD metadata fall back to the original until saved
again from the catalogue. The favorite schema migration preserves existing favorites and downloads.

Android records `audio_playback_start` once an item actually starts playing, including automatic
queue transitions and repeats. Loading a paused item, resuming, seeking and recovering from buffering
do not generate another start for that item. The quality parameters describe the source selected
for that item, even if the setting changes while it is loaded.

| Parameter | Values |
| --- | --- |
| `network_type` | `wifi`, `cellular`, `other`, `offline`, `unknown`, sampled when playback starts |
| `requested_quality` | `standard`, `high` |
| `actual_quality` | `standard` (SD), `original` (including SD unavailable), `offline` (local file) |
| `source` | `stream`, `download` |

No track title, URL or identifier is added to this event. Network type describes the connection
at the start, not every network used during the track. VPN/other transports and unavailable
capabilities may prevent a Wi-Fi/cellular classification. Start counts do not measure listening
time, transferred bytes or savings. iOS Analytics remains a placeholder and sends no such events.

To verify delivery with a real Firebase configuration and connected Android device:

```bash
adb shell setprop debug.firebase.analytics.app com.islam.senegal
# Play SD, original/fallback and local tracks. Pause/resume and seek; check DebugView for duplicates.
adb shell setprop debug.firebase.analytics.app .none.
```

Check both Wi-Fi and cellular. Register all four parameters as event-scoped custom dimensions
in the linked Analytics property to build an exploration of streaming starts by connection and
quality. See [Firebase event reporting](https://firebase.google.com/docs/analytics/android/events)
and [DebugView](https://firebase.google.com/docs/analytics/debugview). Dashboard setup, iOS reporting
and further useful metrics are tracked in [#17](https://github.com/Firqat-Najia/islamsenegal-apps/issues/17).
Before release, listen to representative SD lectures, Quran recitations and noisy recordings;
code checks cannot establish intelligibility or prove live Firebase delivery.
