# CLAUDE.md — Islam Sénégal KMP

This is the Kotlin Multiplatform + Compose Multiplatform rewrite of the Islam Sénégal Android app targeting Android and iOS.

## Build commands

```bash
# Clean build
./gradlew clean

# Build Android debug APK
./gradlew :composeApp:assembleDebug

# Build Android release APK
./gradlew :composeApp:assembleRelease

# Install debug on connected Android device
./gradlew :composeApp:installDebug

# Build shared iOS framework
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64

# Run common unit tests
./gradlew :shared:allTests

# Lint check
./gradlew :composeApp:lintDebug
```

## Architecture

**KMP + Compose Multiplatform** with Koin for dependency injection.

- **shared/** — KMP module: data models, networking (Ktor), database (SQLDelight), repositories, paging, audio player interface, platform expect/actual declarations
- **composeApp/** — Compose Multiplatform UI: screens, navigation, theming, Android/iOS entry points
- **iosApp/** — Xcode wrapper project

### Technology stack

| Concern | Library |
|---------|---------|
| Networking | Ktor 3.x + kotlinx.serialization |
| Database | SQLDelight 2.x |
| DI | Koin 4.x |
| Image loading | Coil 3.x |
| Navigation | Compose Navigation multiplatform |
| Paging | cashapp/multiplatform-paging |
| Audio (Android) | Media3 + MediaSessionService |
| Audio (iOS) | AVPlayer + AVAudioSession |
| ViewModel | Jetpack Lifecycle ViewModel KMP |
| UI | Compose Multiplatform |
| Strings | Compose Multiplatform resources (EN/FR/ES) |

### API

Base URL: `https://app.islamsenegal.com/api/`
