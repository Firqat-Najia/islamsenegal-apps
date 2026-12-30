# Microsoft Store (Windows)

The Windows app ships only through the Microsoft Store as an x64 MSIX. Microsoft signs the package
when it is submitted, so neither CI nor maintainers hold a Windows code-signing certificate.

| | |
|---|---|
| Partner Center product | Islam Sénégal, Store ID `9PDFHLHFG8V0` (MSIX app) |
| Publisher | Individual account, display name Al-Firqa An-Najiya |
| Package identity | `Al-FirqaAn-Najiya.IslamSngal`, `CN=CC63C452-C7B0-44D0-8783-0A469A558B60` |
| Listing | https://apps.microsoft.com/detail/9PDFHLHFG8V0 (1.0.0 published December 2026) |

The identity is fixed in [`AppxManifest.xml`](../desktopApp/packaging/msix/AppxManifest.xml) and must
match Partner Center > Product identity exactly. `DisplayName` must match the reserved name.

## Build

On Windows x64 with JDK 21 and the Windows SDK, from the repository root:

```powershell
.\gradlew.bat :desktopApp:createDistributable
pwsh desktopApp/packaging/msix/build-msix.ps1 -Out islam-senegal-windows-x64.msix
```

`build-msix.ps1` copies the app image (launcher plus bundled Java runtime) and the logos, writes the
version from `desktop.properties` as `X.Y.Z.0`, and runs `MakeAppx pack`, which validates the
manifest. [`smoke-test.ps1`](../desktopApp/packaging/msix/smoke-test.ps1) signs a copy with a
throwaway certificate for the Store publisher, installs it, launches the app and checks that it is
still running after 30 seconds. It needs an elevated session and leaves nothing installed.

- **PRs**: `desktop-packages.yml` builds, installs and launches the MSIX on `windows-2022` and keeps
  the unsigned package as the `islam-senegal-desktop-windows-x64-msix-unsigned` artifact.
- **Releases**: `desktop-release.yml` attaches `islam-senegal-X.Y.Z-windows-x64-store.msix` to the
  `desktop-vX.Y.Z` release, with its checksum in `SHA256SUMS`, then `desktop-store.yml` submits it.
  The file is unsigned and will not install outside the Store.

## Submit a release

[`desktop-store.yml`](../.github/workflows/desktop-store.yml) runs after every desktop release
(approve its `release` environment deployment with the downloads job). It checks the release MSIX
against the SHA-256 reported by the job that built it and runs the [Microsoft Store Developer CLI](https://learn.microsoft.com/windows/apps/publish/msstore-dev-cli/overview)
`msstore publish --noCommit`, which copies the last published submission into a draft and replaces
the package. It sets the draft to publish as soon as it passes certification (`TargetPublishMode`
`Immediate`, through `msstore submission update`) and submits it. Any pending draft in Partner
Center is discarded, so finish listing edits by hand before a release. Retry by re-running
the failed job of the release run, or with
`gh workflow run desktop-store.yml -f tag=desktop-vX.Y.Z -f sha256=<MSIX SHA-256>`: the digest is in
the summary of the release run (for releases before it was there, in the log of their "Attach to the release" job). The
version must be higher than the last published one. It signs in as the Entra app
`islam-senegal-release` (tenant `islamsenegal.onmicrosoft.com`, Partner Center role Developer;
secrets in [`releases.md`](releases.md)). Its client secret expires on 2028-12-12: create a new one
in Entra > App registrations > Certificates & secrets before then and update
`MSSTORE_CLIENT_SECRET` and 1Password.

To change the listing, or to submit by hand: in Partner Center > Islam Sénégal > Start update (a
copy of the last published submission, so usually only the package changes):

1. **Packages**: upload the release MSIX. The version must be higher than the last published one.
2. **Store listings**: one listing per package language (fr-FR, en-US, ar, es-ES). Paste the text
   from [`store/microsoft/listing/<lang>/`](../store/microsoft/listing) and upload the five
   screenshots (1600×900 PNG) from [`store/microsoft/screenshots/<lang>/`](../store/microsoft/screenshots).
   `features.txt` is one product feature per line; `search_terms.txt` is one term per line.
   Upload screenshots one at a time and wait for each; the keyword box drops typed terms that
   match its AI suggestions, so pick the suggestion instead. Developed by: Al-Firqa An-Najiya.
3. **Properties**: category Books + reference, website https://islamsenegal.com, support contact
   https://islamsenegal.com/contact. `runFullTrust` makes Partner Center require a privacy policy:
   paste [`store/microsoft/privacy-policy.txt`](../store/microsoft/privacy-policy.txt) as the
   policy text (or give a URL once the site has a real policy page). Update it if the desktop app
   ever adds analytics or crash reporting.
4. **Age ratings**: the IARC questionnaire (all other app types). Answered: no downloaded
   ratings content, no user sharing, online content yes (streamed lectures) with no violence,
   sexuality, offensive language or drugs, no age-restricted promotion, no location sharing,
   purchases, rewards or browser, primarily educational: yes. Result: IARC 3+, ESRB Everyone, PEGI 3.
5. **Submission options > Restricted capabilities**: the `runFullTrust` justification below.
   Additional Testing Information holds the notes for certification.
6. **Pricing and availability**: free, all markets. Publish as soon as it passes certification
   (the workflow sets this on every submission).

Certification took under a day for 1.0.0. An automated submission then goes live by itself; a
manual one may wait at "Ready to publish" for **Publish now**. Allow a few hours before the
listing shows the new version. Nobody reviews a release between certification and the Store, so
test the release MSIX before approving the `release` environment if needed (sign and install it
as `smoke-test.ps1` does). To pull a bad release, set "Stop acquisition" in Pricing and
availability until a fixed update is published.

### `runFullTrust` justification

> Islam Sénégal is a Win32 desktop application built with Compose Multiplatform for the JVM. Its
> launcher starts the bundled Java runtime included in the package, which requires the
> full-trust desktop entry point (Windows.FullTrustApplication). The app streams audio from
> islamsenegal.com and stores its listening history and preferences in the user's local app data.

### Windows N

JavaFX plays AAC/M4A through Windows Media Foundation, which Windows N editions lack until the Media
Feature Pack is installed. MP3 and AAC/M4A playback on N editions is unverified. Point users who report
playback failures on N editions to
[Microsoft's Media Feature Pack guidance](https://support.microsoft.com/en-us/windows/media-feature-pack-for-windows-n-8622b390-4ce6-43c9-9b42-549e5328e407).

## Screenshots

Capture with the headless app on Linux (`docs/screenshots.md`): `make desktop-run-headless SIZE=1600x900`,
then for each language set the language and appearance in Settings and shoot Browse, the Al-Hussary
playlist with the player paused mid-track, Quran, Fatawa (all light) and Browse in dark. The
Store wants PNG desktop screenshots of at least 1366×768.
