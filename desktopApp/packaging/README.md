# Desktop distribution

The release workflow ([`desktop-release.yml`](../../.github/workflows/desktop-release.yml)) ships the
desktop app on Apple Silicon macOS and Ubuntu 24.04 x64, and attaches the unsigned Windows x64
MSIX, which it submits to the Microsoft Store for certification ([`docs/microsoft-store.md`](../../docs/microsoft-store.md)).

- **Installers**: the notarized DMG and the `.deb` are assets of the `desktop-vX.Y.Z` GitHub
  release in this repository, the only copy of the binaries.
- **downloads.islamsenegal.com**: an assets-only Cloudflare Worker ([`downloads/`](downloads)).
  It serves the page, `SHA256SUMS`, the APT key and a signed APT index for `noble`. Its
  `_redirects` sends `/download/macos`, `/download/ubuntu` and the APT pool path to the release
  assets, so apt and browsers download from GitHub. Only the latest version is in the index.
  Its `_headers` sends `Strict-Transport-Security`, so browsers stay on HTTPS after their first
  visit. Redirecting a first `http://` visit is a setting of the Cloudflare zone (SSL/TLS > Edge
  Certificates > Always Use HTTPS), not of the Worker.
  The page's Windows card links the [Microsoft Store listing](https://apps.microsoft.com/detail/9PDFHLHFG8V0);
  nothing for Windows is served from the Worker.
- **Homebrew**: the tap [`Firqat-Najia/homebrew-islam-senegal`](https://github.com/Firqat-Najia/homebrew-islam-senegal)
  holds `Casks/islam-senegal.rb`. The workflow pushes it through the `Islam Senegal release`
  GitHub App, which is installed on that repository only.

[`stage-downloads.sh`](stage-downloads.sh) builds the Worker assets and the cask from the two
installers. It needs `apt-utils`, `gnupg`, and the APT signing key in the current GnuPG keyring:

```bash
APT_SIGNING_KEY_FINGERPRINT=9A9C3AD9D798A03094D8AFFBE3383256746317DB \
  ./stage-downloads.sh app.dmg app.deb ./staged
npm ci --prefix downloads --ignore-scripts
downloads/node_modules/.bin/wrangler dev --config downloads/wrangler.jsonc --assets ./staged/site
```

[`downloads/package-lock.json`](downloads/package-lock.json) fixes the Wrangler version and every
package it needs, for this preview and for the deployment. To change the version, edit
`downloads/package.json` and run `npm install --package-lock-only --ignore-scripts` in `downloads`.

`_redirects` accepts only HTTPS or relative targets.

## Verify a release

- macOS: `brew install --cask firqat-najia/islam-senegal/islam-senegal`, launch from Applications
  and check that Gatekeeper accepts it.
- Ubuntu 24.04: follow the commands on https://downloads.islamsenegal.com/, then
  `apt policy islam-senegal` shows the new version. CI cannot check this: Cloudflare Bot Fight
  Mode on the zone answers GitHub runners with 403.
- Windows: once Partner Center shows the submission published, update the app from the Microsoft
  Store and check the version under Settings > Apps.
