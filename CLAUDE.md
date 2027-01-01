# Islam Sénégal apps

The Islam Sénégal apps for Android, iOS and desktop (Linux, macOS, Windows), in one public
repository. The backend, website and server live in the private `Firqat-Najia/islamsenegal`
repository; these apps only use the public API. Commands below run from the repository root.

## Rules

- Prefer the smallest change that meets the task; add abstractions only for concrete needs.
- Run `make ci` locally before every push.
- PRs are squash-merged and the PR title becomes the commit on `main`: a Conventional Commit with
  one of the scopes `mobile`, `desktop`, `docs` or `ci` (checked by `pr-title.yml`), for example
  `fix(mobile): target Android API 36`. Use the same convention for branch commits.
- Open a draft PR (`gh pr create --draft`) the first time you push a branch.
- Merge only when `ci-gate` is green and the Claude review has no blocking finding.
- For long-running PR checks, start one bounded background watcher such as
  `timeout 45m gh pr checks <PR> --required --watch --fail-fast` (`--watch` has no timeout of its
  own). macOS queues and builds can take tens of minutes. Resume when the required checks pass, a
  check fails, approval is needed, or the watcher times out; a re-run needs a new watcher. Recheck
  the PR head and `ci-gate` before merging.
- This repository is public: never commit signing keys, store credentials, `google-services.json`
  or `GoogleService-Info.plist`, and never print secrets in workflow logs.

## Project overview

Kotlin Multiplatform + Compose Multiplatform rewrite of the Islam Senegal Android app, targeting Android and iOS. The app serves Islamic audio content (lectures, Quran recitations, fatawa) and WordPress blog posts.

## Build commands

```bash
./gradlew clean                                          # Clean build
./gradlew :androidApp:assembleDebug                      # Android debug APK
./gradlew :androidApp:assembleRelease                    # Android release APK (ProGuard enabled)
./gradlew :androidApp:installDebug                       # Install on connected device
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64    # iOS simulator framework
./gradlew :shared:allTests                               # Run common unit tests
./gradlew :shared:testAndroidHostTest                    # Run shared unit tests on the JVM
./gradlew :androidApp:lintDebug                          # Android lint (also checks composeApp and shared)
./gradlew ktlintCheck                                    # Kotlin style check (config in .editorconfig)
./gradlew ktlintFormat                                   # Auto-fix Kotlin style
```

`make ci` runs the Linux CI checks locally, including `make test` for the shared and Compose JVM unit tests. Its Python script checks run in Docker (`scripts/Dockerfile`). To check UI changes or capture PR screenshots, read `docs/screenshots.md`: an emulator, the fixture API and scaled-down captures, or the headless desktop app with sandboxed data.

Release signing is only configured when `keystore/keystore.properties` exists. Android builds need `androidApp/google-services.json` (not committed); CI copies the placeholder from `ci/`. Maintainers keep the real one in 1Password.

CI (`.github/workflows/ci.yml`, on every pull request) runs the version check, ktlint, Android lint, JVM and desktop unit tests, and compiles the app's Kotlin for Android and iOS (`compileKotlinIosArm64` runs on Linux; only linking needs macOS). A second Linux job builds the unsigned release App Bundle (`make android-release`), so R8 and resource shrinking fail on the PR rather than at release. The iOS simulator tests and an unsigned Release build for devices (`make ios-release`, what the release archive compiles) run on macOS in the same workflow; `ci-gate` summarises the jobs. `desktop-packages.yml` builds the Linux, macOS and Windows installers on PRs that touch `desktopApp` (except changes under `desktopApp/packaging/downloads` alone, which do not build installers and are checked by a dry run in CI), `shared` or the Gradle build. `codeql.yml` scans the Kotlin, the Python scripts and the workflows; `dependency-review.yml` fails a PR that adds a dependency with a known high-severity vulnerability. Dependency updates come from Dependabot, weekly (`.github/dependabot.yml`, which also names what has to be updated by hand); a person merges each one. Transitive build-tool libraries are raised to patched versions in `settings.gradle.kts` (`patchedVersions`). A `Could not find <artifact>.jar` from Maven Central in CI is a download failure, not a code problem: re-run the failed jobs (`gh run rerun <id> --failed`).

AGP 9 does not allow the Kotlin Multiplatform plugin in an Android application or `com.android.library` module: `composeApp` and `shared` use `com.android.kotlin.multiplatform.library` (no build variants, unit tests in `androidHostTest`), and everything variant-specific (BuildConfig, signing, manifest placeholders) lives in `androidApp`. Compose Multiplatform 1.13 needs compileSdk 37.1. iOS targets are `iosArm64` and `iosSimulatorArm64` only; Compose 1.11 dropped `iosX64`.

Version: one for Android and iOS, `appVersion` in `composeApp/build.gradle.kts`, kept in step with `MARKETING_VERSION` in `iosApp/project.yml` and the Xcode project. release-please bumps all three (`x-release-please-version` annotations) in its mobile release PR, opened after `feat` or `fix` commits; never edit them by hand. The build number on both platforms is `major*10000 + minor*100 + patch` (`./gradlew -q :composeApp:printVersion`); release builds pass it to Xcode. `androidApp` reads both from `composeApp` for `versionName` and `versionCode`. `scripts/check-version.sh` fails CI when the files drift apart, for example when regenerating the Xcode project drops the annotations.

Release builds: merging the mobile release PR runs `.github/workflows/mobile-release.yml`. It always builds a signed App Bundle, checks it with `scripts/verify-aab.sh`, attaches it to the GitHub release and delivers it to Play internal testing. The signed iOS IPA and automatic TestFlight delivery run only when the repository Actions variable `MOBILE_IOS_RELEASE_ENABLED` is set to `true`; they are paused by default until the internal group is ready. Android delivery is independent. Retry Android delivery with `gh workflow run mobile-play.yml -f tag=mobile-vX.Y.Z`; existing AABs are reused. Before changing delivery or retry behaviour, read `docs/play.md` for artifact checks, version-history guards and recovery, and `docs/testflight.md` for iOS. Secrets and the `release` environment are in `docs/releases.md`.

JVM target is 17. Android minSdk 24, compileSdk 37.1, targetSdk 36.

## Module structure

Three Gradle modules (`settings.gradle.kts` uses `TYPESAFE_PROJECT_ACCESSORS`):

- **shared/** — KMP library module. Contains all business logic: data models, API client, database, repositories, paging sources, audio player interface, and platform `expect`/`actual` declarations. Produces a static iOS framework named `Shared`.
- **composeApp/** — Compose Multiplatform library module. Depends on `:shared` via `projects.shared`. Contains all UI (screens, navigation, theming), ViewModels and the app version. Produces a static iOS framework named `ComposeApp`.
- **androidApp/** — Android application module: `MainApplication`, `MainActivity`, `PlaybackService`, manifest, launcher icons and Android strings, signing, build types and the store screenshot runner (`androidTest`).
- **iosApp/** — Xcode wrapper project consuming the frameworks.

## Architecture patterns

### Dependency injection (Koin)

Three Koin module layers assembled in `initKoin()` (`shared/.../di/KoinInit.kt`):
1. **`commonModule`** (`shared/.../di/CommonModule.kt`) — HttpClient, `IslamSenegalApi`, SQLDelight database, repositories
2. **`platformModule`** (`expect` in CommonModule, `actual` in `PlatformModule.android.kt`/`PlatformModule.ios.kt`) — `DatabaseDriverFactory`, `AudioPlayerController`, `AnalyticsTracker`, `CrashReporter`, `AdManager`, `ShareHandler`
3. **`viewModelModule`** (`composeApp/.../ui/app/ViewModelModule.kt`) — all ViewModels, some with `parametersOf()` for constructor args (e.g., `playlistId`, `tagId`)

Android calls `initKoin()` from `MainApplication`; iOS from `KoinIos.kt`.

### Data flow

`IslamSenegalApi` (Ktor) → Repository (wraps in `Pager`/`PagingSource`) → ViewModel (exposes `Flow<PagingData<T>>` cached in `viewModelScope`) → Compose UI (via `collectAsLazyPagingItems()`).

Non-paged results use `AppResult<T>` sealed class (`Success`/`Error`/`Loading`) with typed `AppException` variants.

### Navigation

String-based routes defined in `Screen` sealed class (`composeApp/.../ui/app/Navigation.kt`). NavHost is in `App.kt` with `IslamSenegalApp()` as root composable. The `HomeScreen` contains a bottom `NavigationBar` with three tabs (Posts, Quran, Fatawa).

### Audio player

`AudioPlayerController` interface (`shared/.../player/`) exposes `StateFlow`-based state and playback commands. Platform implementations:
- **Android**: `AndroidAudioPlayerController` backed by Media3 + `PlaybackService` (MediaSessionService)
- **iOS**: `IosAudioPlayerController` backed by AVPlayer/AVAudioSession

`MiniPlayerBar` composable sits below the NavHost in `App.kt`, always visible during playback.

Domain models (`AudioTrack`, `Track`) convert to `PlayerTrack` via extension functions in `PlayerModels.kt`.

### Database (SQLDelight)

Single database `IslamSenegalDatabase` with schema in `shared/src/commonMain/sqldelight/com/islamsenegal/db/IslamSenegal.sq`. Tables store favorite tracks, favorite playlists, downloads, and listening history. Package: `com.islamsenegal.db`.

### Strings / localization

Compose Multiplatform resources in `shared/src/commonMain/composeResources/`:
- `values/strings.xml` (French, default and fallback for unsupported languages)
- `values-en/strings.xml` (English)
- `values-ar/strings.xml` (Arabic, right to left)
- `values-es/strings.xml` (Spanish)

The interface follows the phone's first language using Compose's resource environment. Wolof is tracked in #15. Backend content keeps its published language.

Access via `stringResource(Res.string.key_name)`. The resource class is generated in `com.islamsenegal.shared` package (`publicResClass = true`).

Pass interface numbers through `localizedDigits` / `localizedNumber` (`ui/util/LocalizedDigits.kt`), backed by `shared`'s `localizeDigits`: Arabic uses Arabic-Indic digits regardless of region. Plurals take the integer quantity and a preformatted `%1$s` argument. Keep app versions and digits drawn inside icons unchanged.

The full player's transport row and seek/time column, and the mini player's button group and progress bar, use `LayoutDirection.Ltr` scopes. Keep artwork and titles outside those scopes so they follow the interface direction.

`scripts/check_strings.py` runs in `make ci` and checks shared Compose and Android resources for key parity, required plural categories and matching placeholders.

### Platform expect/actual declarations

Located in `shared/src/.../com/islamsenegal/platform/`:
- `Platform.kt` — platform info
- `HttpClientFactory.kt` — Ktor engine (OkHttp on Android, Darwin on iOS)
- `DatabaseDriverFactory.kt` — SQLDelight driver
- `Analytics.kt`, `AdManager.kt`, `ShareHandler.kt` — platform integrations

### API

Base URL: `https://app.islamsenegal.com/api/`; debug builds take `-PapiBaseUrl=…` (`make install API=…`) for the fixture API.

Pagination uses a custom `X-IS-TotalPages` response header. The API serves both a custom REST API (tracks, playlists, tags) and WordPress REST endpoints (posts under the same base URL).

## Technology stack

| Concern | Library |
|---------|---------|
| Networking | Ktor + kotlinx.serialization |
| Database | SQLDelight |
| DI | Koin |
| Image loading | Coil 3 (with Ktor network) |
| Navigation | Compose Navigation multiplatform |
| Paging | cashapp/multiplatform-paging |
| Audio (Android) | Media3 ExoPlayer + Session |
| Audio (iOS) | AVPlayer + AVAudioSession |
| ViewModel | Jetbrains Lifecycle ViewModel Compose |
| Logging | Kermit |
| Android-only | Firebase (Analytics, Crashlytics, Messaging) |

Versions: `gradle/libs.versions.toml` (Dependabot proposes updates).
