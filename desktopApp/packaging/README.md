# Desktop distribution

The public download repository can hold GitHub Release installers, a Homebrew cask under
`Casks/`, and an APT archive on GitHub Pages. The application source stays in this repository.
The first supported targets are Apple Silicon macOS, Windows x64, and Ubuntu 24.04 x64.

## Stage a release

Build the installer matrix at the same commit, then complete the installed-app checks in
[#557](https://github.com/Firqat-Najia/islamsenegal/issues/557). Use a Developer ID–signed,
notarized and stapled macOS build and sign the Windows executable and MSI with Authenticode. Sign
the installers before staging so every checksum covers the exact bytes that users download.

On Ubuntu, install `apt-utils`, `gnupg`, and `jq`. Import the APT archive signing key into your
local keyring or set `GNUPGHOME` to an isolated keyring. Run from `desktopApp/packaging/`:

```bash
./stage-release.sh OWNER/homebrew-REPO app.dmg app.msi app.deb \
  "$APT_KEY_FINGERPRINT" "$WINDOWS_LICENSE_NAME" ./staged-release
```

The script uses the desktop version from `desktop.properties`. It copies the installers, records
their SHA-256 digests, and generates the Homebrew cask, WinGet manifest and signed APT archive.
The archive uses the Ubuntu `noble` codename. Its public key is
`pages/apt/islam-senegal-archive-keyring.gpg`.

Publish `assets/` as the `desktop-v<VERSION>` release in the public repository. Commit the cask
to the tap and deploy the contents of `pages/` to Pages. Publish APT and Homebrew metadata only
after the downloads are available, and validate the WinGet manifest before submitting it to the
[Windows Package Manager repository](https://learn.microsoft.com/en-us/windows/package-manager/package/repository).

## Verify public installation

- On Apple Silicon, install with `brew install --cask OWNER/TAP/islam-senegal`, where `TAP`
  omits the repository's `homebrew-` prefix. Launch from Applications and verify Gatekeeper
  accepts the app and that the cask checksum matches the release asset.
- On Ubuntu 24.04 x64, verify the archive key fingerprint against the fingerprint published in
  the release notes. Install that key as `/etc/apt/keyrings/islam-senegal.gpg`. Configure a
  deb822 source with `Types: deb`, the public `/apt` URI, `Suites: noble`, `Components: main`,
  `Architectures: amd64`, and `Signed-By: /etc/apt/keyrings/islam-senegal.gpg`. Run
  `sudo apt update` and `sudo apt install islam-senegal`.
- On Windows x64, validate the staged manifest with `winget validate`. After the community
  submission is accepted, run `winget install --id IslamSenegal.IslamSenegal --exact` and
  verify the publisher, Start menu shortcut and playback.
