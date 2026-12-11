# Islam Sénégal

The Islam Sénégal app for Android, iOS and desktop: lectures, Quran recitations and fatawa from
Senegalese scholars, with a persistent player, downloads, favorites and listening history.

- [Google Play](https://play.google.com/store/apps/details?id=com.islam.senegal)
- [App Store](https://apps.apple.com/app/islam-s%C3%A9n%C3%A9gal/id6478451492)
- [Microsoft Store](https://apps.microsoft.com/detail/9PDFHLHFG8V0)
- [Desktop downloads](https://downloads.islamsenegal.com) (macOS, Ubuntu, Windows)
- [Website](https://islamsenegal.com)

Kotlin Multiplatform with Compose Multiplatform: `shared/` (data and player), `composeApp/` (UI),
`androidApp/`, `iosApp/` and `desktopApp/`.

## Build

JDK 17 to 25 and the Android SDK (`ANDROID_HOME`):

```bash
make setup                          # checks the toolchain, adds the placeholder Firebase config
make ci                             # the checks CI runs on Linux
./gradlew :androidApp:installDebug  # Android debug build on a device or emulator
./gradlew :desktopApp:run           # desktop app
make help                           # every command
```

iOS: open `iosApp/iosApp.xcodeproj` in Xcode on Apple Silicon macOS, or run `make ios-test`.

## Documentation

- [Development](docs/development.md)
- [Checking UI changes and screenshots](docs/screenshots.md)
- [Releases and secrets](docs/releases.md), [Play delivery](docs/play.md), [TestFlight](docs/testflight.md), [Microsoft Store](docs/microsoft-store.md)
- [Desktop app](desktopApp/README.md)

## Contributing

Pull requests are welcome. Their title must be a Conventional Commit with the scope `mobile`,
`desktop`, `docs` or `ci`, for example `fix(mobile): keep the player visible on rotation`.
Run `make ci` before pushing. Pull requests from forks run the checks and build unsigned
packages; signing and store delivery only run from `main` after a maintainer approves the release.
Report security issues privately, as [SECURITY.md](SECURITY.md) explains.

## Licence

The code is released under the [MIT licence](LICENSE). The Islam Sénégal name and logo, and the
recordings and texts served by the API, are not covered by it.
