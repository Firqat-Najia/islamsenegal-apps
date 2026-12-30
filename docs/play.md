# Play delivery and listing

Android delivery is independent of iOS signing and TestFlight. After a mobile release PR
merges, `mobile-release.yml` builds and verifies the Android AAB, attaches it to the GitHub
release, then calls `mobile-play.yml`. Delivery uses Linux and only writes the **internal**
track of `com.islam.senegal`. New uploads use the maintained
[`r0adkll/upload-google-play`](https://github.com/r0adkll/upload-google-play) action, pinned to
a release commit. The repository keeps only its release identity, version-history and bundle
hash guards; Google's official Python SDK handles API requests for those guards and for
reassigning an existing bundle. Ordinary code merges do not deliver builds.

## Deliver or retry an existing release

Once this workflow is on `main`, run:

```bash
gh workflow run mobile-play.yml -R Firqat-Najia/islamsenegal-apps -f tag=mobile-v2.1.3
```

In GitHub Actions, choose **mobile Play internal testing**, then **Run workflow** and enter
the existing `mobile-vX.Y.Z` tag. Play must not already have a higher version code on any
track or among its known bundles/APKs; retries of superseded releases fail by design. This
runs Android delivery alone, with no Gradle build or iOS job. Use the same action for a first upload, an interrupted delivery, or a retry.

The workflow resolves the tag to a commit and checks the tagged app version and release
manifest. It downloads `islamsenegal-X.Y.Z-BUILD.aab` from that GitHub release and checks
GitHub's asset digest, that every entry is signed with the upload certificate in
`scripts/android-upload-certificate.sha256`, the package, version name and version code. Missing or
invalid assets fail; the delivery workflow never rebuilds them. The build workflow also
reuses an existing AAB instead of replacing it. A changed binary needs a new release version.

Before uploading, delivery reads Play's bundles, APKs and all tracks. A higher known version
code blocks an older release and the failure names both numbers. Minor and patch versions
must stay below 100 because the build number is `major × 10000 + minor × 100 + patch`;
Gradle rejects colliding versions in CI.

If Play already has the version code, delivery compares the AAB's SHA-256. An identical
bundle is assigned to internal without another upload; an already completed internal release
is left in place. A different or unverifiable binary fails. An upload rejected because a
historical version code is already used also fails and requires investigation in App Bundle
Explorer; never replace the release asset to get around this check.

The job summary distinguishes uploaded, already present, and assigned to internal. A committed
edit means Play accepted the track change. Processing and propagation can still take time:
confirm availability in Play Console and install the app before marking delivery complete.

## Credentials and testers

The existing GitHub secret `PLAY_SERVICE_ACCOUNT_JSON_BASE64` contains a service-account JSON
key. The Google Play Android Developer API must be enabled in its Google Cloud project.
Grant the service account access to this app, permission to view app information and manage
testing releases. Production release permission is unnecessary. The workflow decodes the key
to a file accessible only to the runner user in its temporary directory, passes the file path
to the action and SDK, then removes it in an always-run cleanup step. Credentials are never
printed or uploaded as artifacts. The preflight sanitizes SDK exceptions; the maintained
upload action supplies its own error handling and messages.

**Manual step before publishing listing text:** in Play Console **Users and permissions**,
select the service account, open its app permissions for `com.islam.senegal`, enable
**Manage store presence**, and save. Its current view-app-information and testing-release
permissions alone cannot edit descriptions. This is the permission Google documents for
[editing listing text and graphics](https://support.google.com/googleplay/android-developer/answer/9844686?hl=en).
Keep the existing permissions for delivery; no production-release permission is needed for
listing text. Both workflows use `PLAY_SERVICE_ACCOUNT_JSON_BASE64` and the same temporary-key
handling and cleanup. A listing dry-run does not read that secret or access Play.

The listing exists in all four languages (`fr-FR`, `en-US`, `ar`, `es-ES`) since 2026-11-14.
Play drops release notes for a language without a listing, so publish any new listing language
before the release that sends notes for it.

Repository writers are trusted to run workflows that use this secret: manual dispatch can
select another branch for a dry-run, but listing publication requires `main`. This workflow
has no separate GitHub Environment approval. Limit repository write access to trusted maintainers.

In Play Console, open the app's **Testing → Internal testing → Testers**, add the team's
Google accounts or Google Group, save the list and share the opt-in link. Each tester opens
that link with the same Google account used in Play Store, joins the test, and installs or
updates from Play. Check that Play shows the GitHub release's version name and version code.

For a new release setup, check the run, the matching Play version and one successful Android
installation. Rerun the same tag and confirm it succeeds without another upload.

## Recovery

- **Missing/invalid credential or HTTP 401/403:** check the secret, enabled API and the service
  account's app/testing permissions. Retry the same tag after correcting access.
- **Higher code or different binary:** check App Bundle Explorer. Use release-please to create
  a higher version for a changed binary; do not edit version files by hand or overwrite assets.
- **Conflict, timeout or interrupted upload/commit:** let other Play Console/API edits finish,
  then retry the same tag. Delivery reads the current store state first, including after a
  commit whose response was lost. The preflight hands its checked edit to the upload action,
  so upload and assignment use that same snapshot. Uncommitted edits are discarded when possible.
- **Play rejects the release:** inspect its requirements in Play Console, resolve them, then
  retry. The workflow does not silently change the release to a draft or bypass review.
- **Committed but unavailable:** check internal-track processing and tester membership in Play
  Console; uploading again does not resolve account or processing issues.

All Play delivery and listing runs share `mobile-play-internal` so they do not edit the app at once.
GitHub retains one running and one pending run in this group; another queued run replaces the
pending run, even with `cancel-in-progress: false`. A canceled pending delivery has not run:
check the latest store version before dispatching it again. Delivery order is not guaranteed.
Avoid changing the app in Play Console while delivery is running, since a console change can
invalidate an API edit.

## Edit and publish the listing

The source is `store/play/listing/<Play locale>/`. Each directory contains UTF-8
plain text using fastlane-style filenames (no markup wrapper):

| File | Managed Play field | Character limit |
| --- | --- | --- |
| `title.txt` | `title` | 30 |
| `short_description.txt` | `shortDescription` | 80 |
| `full_description.txt` | `fullDescription` | 4000 |

The shared mapping in `scripts/play_metadata.py` uses these
[accepted Play locales](https://support.google.com/googleplay/android-developer/answer/9844778?hl=en):

| App resource language | Play directory / release-note suffix |
| --- | --- |
| French (`fr`, default) | `fr-FR` |
| English (`en`) | `en-US` |
| Arabic (`ar`, right to left) | `ar` |
| Spanish (`es`) | `es-ES` (Spain) |

Arabic uses `ar`, not `ar-SA`. Play also accepts `es-419`, but this repository uses `es-ES`
consistently for listing text, notes and screenshots.

Edit French first, then English; have Arabic and Spanish reviewed by native speakers before
publishing. **The initial Arabic and Spanish listing and release-note translations are drafts.**
Review all four locales in the PR. Describe current app features, with the sober tone in
`PRODUCT.md`; interface translations do not imply translated audio or articles.

Once merged, choose **mobile Play listing → Run workflow** in GitHub Actions. Leave `dry-run`
enabled to validate only. From the CLI:

```bash
gh workflow run mobile-play-listing.yml -R Firqat-Najia/islamsenegal-apps -f dry-run=true
```

After text review and the permission step above, explicitly publish from `main`:

```bash
gh workflow run mobile-play-listing.yml -R Firqat-Najia/islamsenegal-apps --ref main -f dry-run=false
```

This workflow runs only on manual dispatch, never on push, merge or release. It validates every
field in all four locales before any API call, then uses Google's official Python SDK to
[`listings.patch`](https://developers.google.com/android-publisher/api-ref/rest/v3/edits.listings/patch)
each existing locale in one edit and commits it. A locale Play does not have yet is created with
[`listings.update`](https://developers.google.com/android-publisher/api-ref/rest/v3/edits.listings/update),
because patch cannot add a language; the log lists the languages found first. Only the three
text fields are sent: video, contact details, graphics and other locales stay untouched. A
failed request stops before commit and
discards the edit when possible. After an interrupted commit, inspect Play Console before
retrying; publication may have succeeded even if its response was lost. A successful API commit
does not prove that text is already visible to users; check Play Console and review status.

All fields must be present and nonblank. Listing text drops trailing CR and LF characters before counting
Unicode characters and sending it. Release notes retain their exact file contents, including
newlines, so those count toward their limit too.

## Release notes and production promotion

Delivery uses generic four-language notes in `store/play/release-notes/default/`
when no per-version directory exists. Per-version notes use the upload action's
standard filenames in the **tagged commit**:

```text
store/play/release-notes/X.Y.Z/
  whatsnew-fr-FR
  whatsnew-en-US
  whatsnew-ar
  whatsnew-es-ES
```

Each file contains only that locale's release note, with no JSON wrapper or filename extension.
Every selected directory must contain all four nonblank `whatsnew-<locale>` files, at most
500 characters per note. Missing, unsupported or invalid notes fail before any Play API call.
The pinned upload action reads the entire suffix as the locale, including bare `ar`
([upstream reader](https://github.com/r0adkll/upload-google-play/blob/e738b9dd8f2476ea806d921b64aacd24f34515a5/src/whatsnew.ts)).
Existing-bundle assignment sends the same locale codes and text through the SDK. A missing
per-version directory uses the generic notes bundled with the delivery workflow; an incomplete
directory fails instead of falling back. Retrying a release already completed on internal
does not republish notes. Screenshots are committed under `store/play/screenshots/`
and reviewed in the PR's Files changed, like listing text. Capture is local only. After merging,
use **mobile Play listing** on `main` with `screenshots=true` to select the committed screenshots
instead of text; `dry-run=true` validates without credentials and `dry-run=false` explicitly
publishes. See [Mobile screenshots](mobile-screenshots.md#play-store-screenshots).

Add `X.Y.Z/` and write/review all four notes in the mobile release PR before merging it. The
**mobile checks → Lint, tests and compilation** job validates the release version and prints
the selected files and full notes in its job summary on release-please mobile PRs. This uses
the delivery preflight's selection logic, so the summary also shows when generic fallback notes
would be sent. Review the latest PR check's summary after editing notes; the tagged files are
what delivery publishes. Historical tags containing incomplete per-version notes now fail
validation; use a new release rather than moving a tag. Ordinary releases do not republish
descriptions.

After testing, promote the tested release to **Production in Play Console** and choose the
rollout there. CI has no production-track option and never promotes a release automatically.

Before promoting:

1. **Release notes:** read the notes summary of the release PR's checks, or the notes in the
   promotion form. A feature release needs its own `X.Y.Z/` notes in all four languages, not the
   generic fallback; 2.9.0 shipped to internal with the fallback and lost its `ar`/`es-ES` notes.
2. **App content:** open **Policy and programs → App content** and complete any declaration
   under **Need attention**. Overdue declarations show as release warnings and can block updates.
3. **One submission:** send the release and every pending change (declarations, listing,
   screenshots) for review together. **Send for review** while a review is in progress cancels
   and restarts it, so hold later changes until the current review is approved.

## Local verification

from the repository root, using Python 3.11 or later in a virtual environment:

```bash
python -m pip install --require-hashes --only-binary :all: -r scripts/requirements-play.txt
python -m unittest discover -s scripts/tests -v
python scripts/play_listing.py
```

These tests run the real Google SDK against a fake Play API for new-upload handoff, existing
binaries, version history, permissions and retries after an interrupted commit. The action
owns uploading and its own upstream tests; this repository tests its remaining policies. The
tests do not contact the real store. They also cover listing limits and required fields in
every locale, locale mapping, patch/commit behavior, preservation of unmanaged text and video,
failure cleanup, and release-note selection/preview. `make ci` includes the same Python tests;
it also checks the app's versions, Kotlin style, Android lint, JVM tests and Kotlin compilation.

API references: [bundle identity](https://developers.google.com/android-publisher/api-ref/rest/v3/edits.bundles),
[track updates](https://developers.google.com/android-publisher/api-ref/rest/v3/edits.tracks/update),
[edit transactions](https://developers.google.com/android-publisher/edits).
