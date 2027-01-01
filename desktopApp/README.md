# Islam Senegal Desktop

The desktop app opens Browse. Open a playlist and select an audio track to start listening.
The player stays at the bottom of the window as you return to Browse. On a later launch,
Continue listening can resume the last unfinished audio track from its saved position.
See the [desktop listening brief](desktop-listening.md) for layouts and states.

Run `./gradlew :desktopApp:run` from the repository root to launch the app. On Windows,
you can also use `gradlew.bat :desktopApp:run`.

Build on the target operating system with a JDK that includes `jpackage`. CI uses JDK 21.
Run the commands from the repository root.

| Command | Installer | Build host |
|---|---|---|
| `make desktop-package PLATFORM=linux` | `.deb` | Ubuntu x64 with `fakeroot` and Debian packaging tools |
| `make desktop-package PLATFORM=macos` | `.dmg` | macOS on Apple Silicon |
| `.\gradlew.bat :desktopApp:packageMsi` | `.msi` | Windows x64 with WiX compatible with the packaging JDK |
| `createDistributable`, then `packaging/msix/build-msix.ps1` | `.msix` (Microsoft Store) | Windows x64 with the Windows SDK; see [`docs/microsoft-store.md`](../docs/microsoft-store.md) |

Installers include the Java runtime and are written under `desktopApp/build/compose/binaries/`.
See the [Compose packaging guide](https://kotlinlang.org/docs/multiplatform/compose-native-distribution.html).

The **Desktop packages** Actions workflow tests the desktop JVM targets and builds the three
installers. It runs automatically when the workflow changes in a PR ready for review. Dispatch
it manually from Actions for other branches. Download the installer artifacts from
the run summary. These builds are for private testing and expire after seven days.

On each supported desktop OS, install the matching package on a clean machine, open Browse,
start an audio track and navigate away with the player active. Check play, pause and seeking
near the end of long HTTPS MP3 and M4A recordings, then quit and relaunch to verify Continue
listening. Record the OS version, architecture, installer and results in #11.

Set `ISLAMSENEGAL_DESKTOP_PLAYLIST_ID` to open a specific playlist directly for testing. Set
`ISLAMSENEGAL_DESKTOP_API_URL` to point at a test API. The mobile fixture API can exercise
catalogue loading and empty states: give its address as `http://127.0.0.1:<port>/api/`, the only
plain http form the app accepts for covers and audio (not `localhost`). Use a public audio URL or
a fixture that serves media for playback and seek checks.

## Prototype verification

On Ubuntu 24.04 x64, the launcher built a self-contained `.deb`. The app ran from its extracted
package and loaded the public playlist. A separate player check verified play, pause, seek and
resume for a public HTTPS MP3 and a synthetic HTTPS AAC/M4A. The M4A test used a loopback server
and the full fixture loaded before seeking. A clean Ubuntu container installed and uninstalled
the package and its desktop shortcut. CI built the Apple Silicon and Windows x64 installers.
Installed playback on those platforms and seeking in a public M4A stream remain to be verified.

The Ubuntu 24.04 package declares GTK 3 and FFmpeg 6 libraries for JavaFX.
`desktop-file-utils` and `gnome-menus` provide the directories needed to register the desktop shortcut.
JavaFX also logs a warning about loading from the classpath. The verification above exercised
that configuration on Linux.

Library stores listening history and favorites in an SQLite database under the operating system’s
application-data directory. Set `ISLAMSENEGAL_DESKTOP_DATA_DIR` to an isolated directory when
testing, and `ISLAMSENEGAL_DESKTOP_PREFS_NODE` to a separate preferences node for the resume point
and settings. `make desktop-run-headless` sets both; see the Desktop section of
[`docs/screenshots.md`](../docs/screenshots.md) to drive the app from a script. Settings controls the interface language and appearance independently of the catalogue's
published language.

See [desktop distribution](packaging/README.md) to stage installers for Homebrew, APT and WinGet.
