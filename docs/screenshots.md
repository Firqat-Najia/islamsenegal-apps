# Mobile screenshots

Check UI changes and capture PR screenshots on an Android emulator that is fed stable data by a
fixture API. Run the commands from the repository root.

## Device

Use an AVD, never a physical phone. A phone with the Play build of `com.islam.senegal` would
uninstall it to accept a debug build, which has a different signature, and lose its data.
`make emulator` lists the AVDs; `make emulator AVD=<name>` boots one. A worktree needs the real
`androidApp/google-services.json` copied from the main checkout (it is not committed).

## Fixture data

```bash
make fixture-api                                   # serve fixtures and adb reverse the port (foreground)
make install API=http://127.0.0.1:18764/api/        # debug build pointed at the fixture API
adb shell am start -n com.islam.senegal/com.islamsenegal.MainActivity
```

- `tools/fixture-api/server.py` serves the playlist library, Home promotions, playlist detail,
  Quran playlist and recently added tracks from a frozen real production catalogue with bundled
  JPEG covers. Other list endpoints return an empty list.
  `FIXTURE_EMPTY=1 make fixture-api` serves the empty states. Extend the script when a screen needs
  other data.
- `API` only applies to debug builds (`-PapiBaseUrl`, read in `MainApplication`). Debug builds
  allow plain HTTP for the fixture API; release builds do not. A plain `make install` points back
  at production.

## Capture

```bash
make screenshot OUT=/path/home.png          # scaled to 432 px wide; WIDTH=… to change it
```

Read the scaled file rather than a full-resolution capture: a raw 1080×2400 screenshot costs an
agent several times the context and shows nothing more for a layout check.

- Use Settings → Appearance to select Dark or Light. With Use system setting selected,
  `adb shell cmd uimode night yes` switches the emulator to dark mode. Restore the previous
  emulator setting after capturing.
- Tap by text or resource node from `adb shell uiautomator dump`, not by guessed coordinates.
  The AVD also hosts other apps, and Back from Home leaves ours: check
  `adb shell dumpsys activity activities | grep topResumedActivity` before tapping.
- Large text: `adb shell settings put system font_scale 1.3`, and back to `1.0` afterwards.

## Desktop

On Linux, `make desktop-run-headless` (from the repository root, `SIZE=600x700` for the narrow layout)
starts the desktop app on a hidden Xvfb display with its own library and preferences, so a test
never changes the listener's resume point, history or settings. Drive it with
`scripts/desktop-drive.sh`:

```bash
scripts/desktop-drive.sh click 80 178                # window pixels; the sidebar is 212 px wide
scripts/desktop-drive.sh type diaw                   # into the field the last click focused
scripts/desktop-drive.sh key Tab Escape alt+Left     # keyboard paths: focus rings, Esc, seeking
scripts/desktop-drive.sh shot /tmp/quran.png         # whole window; add WxH+X+Y to crop the screen
make desktop-stop
```

- Sleep a second or two between an action and a shot: catalogue requests go to production.
- Hover a control for more than 450 ms before clicking it to check that its tooltip does not
  take the click.
- Check French and Arabic, light and dark, and 1280×800 and 600×700 before calling a desktop UI
  change done (see `desktopApp/desktop-listening.md`). Language and appearance live in Settings;
  the sandbox resets them at the next start.

## Into the PR

The notification shade shows the Google account signed in on the AVD: crop it or paint it out.
Attach images by uploading them in the PR's comment box in a browser and copying the
`user-attachments` URLs into the PR body with `gh pr edit`, then discard the draft comment.
When a browser upload is not available, commit the images to an orphan
`pr-assets/<issue>-screenshots` branch and link their `raw.githubusercontent.com` URLs. Keep that
branch after the merge: the merged PR keeps linking to it.

## Play store screenshots

Play screenshots are committed under `store/play/screenshots/`, like listing text.
Capture locally, review the image diff in a PR, then merge. Publishing reads the committed
images from `main`; capture does not run in CI and uses no store credentials.

Review **all 20 full-resolution JPEGs** in Files changed before merging. Each of `fr-FR`,
`en-US`, `ar` and `es-ES` contains these screens, in this order:

1. `01-home.jpg`: Home, with real lectures and promoted playlists.
2. `02-lecture-list.jpg`: the playlist catalogue for browsing lecture series.
3. `03-lecture-details.jpg`: a playlist's description and its lecture list.
4. `04-player.jpg`: the full player with a lecture loaded, paused at 15:00 of its real duration
   (1,469,857 ms, displayed as 24:29 by the app).
5. `05-library.jpg`: Library, with Recently listened and a saved resume progress bar,
   favorite playlists and a favorite track.

The app has no separate single-lecture detail route; the details capture uses its existing
playlist detail screen. The player also shows the lecture's About text. The Arabic set uses
Arabic UI with RTL layout. Catalogue content retains its original published language in all sets.
`store/screenshots.json` records the fixed API, locales, screen order, 1080×1920 pixels (9:16)
and 320 dpi. These are native captures without frames or scaling, converted to RGB JPEGs
at quality 92 with metadata stripped.
See [Play's screenshot requirements](https://support.google.com/googleplay/android-developer/answer/9866151).

The single scenario in `androidApp/src/androidTest/.../StoreScreenshots.kt` drives
the real app via accessibility nodes. It runs only in the separate test APK. Each locale starts
after clearing app data; preferences select light theme and skip onboarding/rating prompts,
SQLDelight seeds history/favorites and a fixed resume position, and a DI player supplies frozen
paused state without audio requests. Catalogue text and bundled JPEG covers come from
`tools/fixture-api/snapshot.json` and `tools/fixture-api/covers/`. Capture is offline and never
contacts production. Refresh explicitly with `make fixture-refresh` (public GET requests only;
requires curl, jq and ffmpeg); see `tools/fixture-api/README.md` for selection and provenance.
No ads or real streams are needed. Release app behavior is unchanged.
Demo mode fixes the clock to 09:41, shows full battery, and hides notification icons.

### Local capture

Use your own disposable AVD, never an already-running emulator or phone. For example, in one
terminal boot an API 34 AVD on the reserved port:

```bash
"$ANDROID_HOME/emulator/emulator" -avd <api34-avd> -port 5584 -read-only -no-snapshot-save
```

In another terminal, from the repository root, with JDK/Android SDK, Python Play dependencies
(`scripts/requirements-play.txt`), jq and ImageMagick available:

```bash
export ANDROID_SERIAL=emulator-5584
make store-screenshots-build
make store-screenshots
# Review all 20 JPEGs in store/play/screenshots/ and commit them in a PR.
"$ANDROID_HOME/platform-tools/adb" -s emulator-5584 emu kill
```

The scenario changes resolution, density, animations, locale and demo settings on this disposable
emulator. It owns the fixture server on port 18764 while running and removes its adb reverse on
exit. Captures replace the five JPEGs in each managed locale directly in
`store/play/screenshots/`; temporary PNGs and logs are cleaned up. The instrumentation scenario,
frozen snapshot and explicit fixture refresh remain the source for future captures.

### Publish the reviewed set

After the image PR is merged, use the **mobile Play listing** action on **main**, with
`screenshots=true`. Leave `dry-run=true` to validate without credentials or store access:

```bash
gh workflow run mobile-play-listing.yml --ref main -f screenshots=true -f dry-run=true
```

Explicitly publish with `dry-run=false`:

```bash
gh workflow run mobile-play-listing.yml --ref main \
  -f screenshots=true -f dry-run=false
```

This mode reads the committed screenshots; it never builds or recaptures. Before loading any
Play credentials it requires exactly the five expected files in every managed locale, with no
extras, each a 1080×1920 JPEG. Invalid files fail before any store edit. Files upload in the
screen order above.

Publication reuses Firqat-Najia/islamsenegal#105's Play SDK, temporary service-account file, main-only guard and shared
`mobile-play-internal` concurrency group. In one edit it deletes and uploads only
`phoneScreenshots` for the four managed locales, then commits. Text, other graphics and locales
stay untouched. An API failure discards the edit when possible. After an interrupted commit,
inspect Play Console before retrying; the commit may have succeeded. Check all four locales in
Play Console after publication; API success alone does not prove public visibility.

Ordinary releases do not capture or republish screenshots. Leaving `screenshots=false` (the
default) keeps the listing action's text-only behavior. To validate locally without credentials,
run `python3 scripts/play_screenshots.py` with the Play Python dependencies installed.
