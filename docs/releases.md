# Releases

Build and submit mobile releases from this repository. Before a manual store upload, confirm the
build includes the latest `origin/main` and that its build number is newer than the latest
uploaded build in the target store. Keep `SceneDelegate` and the scene manifest for the iOS
27 SDK's UIScene lifecycle.

release-please keeps one changelog and one tag, `mobile-v<semver>`, for Android and iOS.
`feat` and `fix` commits on `main` open or update the release PR. Its CI checks `main` plus the
version bump, including the iOS simulator tests. Merging it creates the GitHub release and runs
[`mobile-release.yml`](../.github/workflows/mobile-release.yml):

1. Build the signed Android App Bundle, verify it and attach it to the release.
2. Deliver it to [Play internal testing](play.md).
3. When the repository variable `MOBILE_IOS_RELEASE_ENABLED` is `true`: build the signed IPA,
   attach it, and deliver it to [TestFlight](testflight.md).
4. Post the outcome to Slack.

Each step reuses an artifact that is already attached, so a failed release can be retried
without rebuilding: `gh workflow run mobile-play.yml -f tag=mobile-vX.Y.Z`, or
`mobile-testflight.yml` for iOS. 

## Desktop

release-please keeps a separate `desktop-v<semver>` tag, changelog and release PR for `desktopApp/`
(version in `desktop.properties`; commits that only touch `desktopApp/` count towards it, so a
fix in `shared/` needs a `desktop` commit touching `desktopApp/` to ship). Merging the desktop
release PR runs [`desktop-release.yml`](../.github/workflows/desktop-release.yml):

1. Build the Ubuntu `.deb`, the macOS DMG signed with the Developer ID certificate, notarized,
   stapled and checked with Gatekeeper, and the unsigned Windows Store MSIX, installed and
   launched on a Windows runner.
2. Attach all three with `SHA256SUMS` to the release. The release is the only copy of the
   installers.
3. Deploy https://downloads.islamsenegal.com/ (page and signed APT archive, redirecting to the
   release assets). Cloudflare Bot Fight Mode blocks GitHub runners, so check the live site by
   hand (packaging README).
4. Push the Homebrew cask to `Firqat-Najia/homebrew-islam-senegal`.
5. Submit the MSIX to the Microsoft Store for certification
   ([`desktop-store.yml`](../.github/workflows/desktop-store.yml)). It goes live as soon as it
   passes certification ([`microsoft-store.md`](microsoft-store.md)).

How the pieces fit: [`desktopApp/packaging/README.md`](../desktopApp/packaging/README.md). Retry
with `gh workflow run desktop-release.yml -f tag=desktop-vX.Y.Z`, for the latest release only: the
site and the cask follow the tag you run. Retry only the Store submission by re-running its failed
job ([`microsoft-store.md`](microsoft-store.md)). Unsigned installers for every platform
are built on desktop pull requests by
[`desktop-packages.yml`](../.github/workflows/desktop-packages.yml).

The first release uses `release-as: 1.0.0` in `release-please-config.json`; remove it once
`desktop-v1.0.0` exists.

## Actions and caches

Actions are pinned to full commit ids, with the version in a comment, so a release runs the
code that was reviewed. Dependabot updates the id and the comment together. Jobs that build or
deliver a release do not restore the shared Actions cache (`cache-disabled` for Gradle, no `cache`
for Python), so a release takes nothing from an earlier run. They download their dependencies again,
which adds a few minutes.

## The `release` environment

Every job that reads a signing or store secret runs in the `release` environment. Store those
secrets there, not as repository secrets. The environment requires approval from one of its
reviewers, the same people as in [`CODEOWNERS`](../.github/CODEOWNERS), and allows only `main` and
`mobile-v*`. Jobs await review in Actions before accessing the environment secrets.

The `release tags` ruleset stops anyone but an admin from moving or deleting a `mobile-v*` or
`desktop-v*` tag. Creating one stays open because release-please tags with the workflow token;
the environment approval still gates the secrets, and the mobile and desktop builds, the Play and
TestFlight deliveries and their retries stop when the tag's commit is not on `main`. A manual
Store submission takes the package from an existing release and compares it with the SHA-256 given
to the run; the Play listing run publishes only from `main`.

| Secret | What it holds |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | upload keystore (`.jks`), base64 |
| `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD` | keystore and key passwords and the key alias |
| `GOOGLE_SERVICES_JSON_BASE64` | Android Firebase configuration, base64 |
| `IOS_GOOGLE_SERVICE_INFO_PLIST_BASE64` | iOS Firebase configuration, base64 |
| `APP_STORE_CONNECT_KEY_ID`, `APP_STORE_CONNECT_ISSUER_ID`, `APP_STORE_CONNECT_API_KEY_BASE64` | App Store Connect team API key (`.p8`, base64) for iOS signing and TestFlight |
| `IOS_SIGNING_P12_BASE64`, `IOS_SIGNING_P12_PASSWORD` | one `.p12` (base64) with the Apple Development and Apple Distribution certificates and their private keys, and its password; the IPA job reuses them instead of letting Xcode create certificates on every run. Both expire after a year: export the renewed pair and replace both secrets |
| `PLAY_SERVICE_ACCOUNT_JSON_BASE64` | Play Console service account, base64 |
| `MACOS_DEVELOPER_ID_P12_BASE64`, `MACOS_DEVELOPER_ID_P12_PASSWORD` | Developer ID Application certificate (`.p12`, base64) and its password; notarization reuses the App Store Connect key above |
| `APT_SIGNING_KEY_BASE64`, `APT_SIGNING_KEY_PASSPHRASE` | APT archive signing key (armored private key, base64) and its passphrase; 1Password "Islam Senegal - Desktop APT signing key" |
| `DOWNLOADS_CLOUDFLARE_API_TOKEN` | Cloudflare token that deploys the `islamsenegal-downloads` Worker (Workers Scripts and Workers Routes edit) |
| `MSSTORE_TENANT_ID`, `MSSTORE_SELLER_ID`, `MSSTORE_CLIENT_ID`, `MSSTORE_CLIENT_SECRET` | Microsoft Store submission: Entra app `islam-senegal-release` in `islamsenegal.onmicrosoft.com` (Partner Center role Developer) and the Partner Center seller ID; the client secret expires 2028-12-12. 1Password "Islam Senegal - Microsoft Store CI (islam-senegal-release)" |
| `RELEASE_APP_PRIVATE_KEY` | private key of the `Islam Senegal release` GitHub App, which may write only to `homebrew-islam-senegal` |

Environment variables: `APPLE_TEAM_ID`, `APT_SIGNING_KEY_FINGERPRINT`, `CLOUDFLARE_ACCOUNT_ID`, and
`RELEASE_APP_CLIENT_ID` (the GitHub App's client ID).

Repository level:

| Name | Kind | Use |
|---|---|---|
| `SLACK_RELEASES_WEBHOOK` | secret | release notifications; empty skips the post |
| `CLAUDE_CODE_OAUTH_TOKEN` | secret | Claude review of maintainers' pull requests |
| `MOBILE_IOS_RELEASE_ENABLED` | variable | `true` builds and delivers iOS on release |
| `TESTFLIGHT_INTERNAL_GROUP_ID` | variable | internal TestFlight group that receives builds |

Maintainers keep every value in 1Password. GitHub cannot show a stored secret again.

## Job tokens

A job that runs Gradle or other repository code has a read-only `GITHUB_TOKEN`. It hands its result
over as a workflow artifact, and a separate job with `contents: write` and no checkout attaches it
to the release (`attach-android`, `attach-ios`, `publish`) or submits it (`_dependency-graph.yml`).

## Xcode version

The iOS IPA job and the iOS simulator tests run on the `xcode-27` runner label, not
`macos-latest`, so the release builds with a known SDK and CI tests the same one. Apple requires
the newest iOS SDK each April and warns about it beforehand in the delivery email
(`ITMS-90725`). When it does, move both jobs (`ci.yml`, `mobile-release.yml`) to the next
`xcode-NN` label from [runner-images](https://github.com/actions/runner-images) and release.

## Public by design

These identifiers are in the code or in every shipped app. They are not leaks:

- Android package `com.islam.senegal`, iOS bundle ID `islam.senegal`, App Store app ID `6478451492`.
- Apple team ID `FD4Q5PUHPM` (`iosApp/project.yml` and the Xcode project).
- The API base URL `https://app.islamsenegal.com/api/` and the audio CDN URLs it returns.
- `ci/google-services.json` and `ci/GoogleService-Info.plist.example` are placeholders. The real
  Firebase files are secrets above, although their API keys also end up inside the shipped apps.

## Releases before the split

Tags up to `mobile-v2.12.0` were cut in the private monorepo, where the app lived in
`apps/mobile`. Their commits have no root `.release-please-manifest.json`, so `mobile-play.yml`,
`mobile-testflight.yml` and `mobile-release.yml` cannot re-deliver them from here. The first
release from this repository is `mobile-v2.13.0`.
