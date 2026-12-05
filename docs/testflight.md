# Mobile TestFlight delivery

The `mobile-testflight.yml` workflow delivers an existing GitHub release IPA to the team's
**internal** TestFlight group. Automatic delivery after a mobile release is gated by the repository
Actions variable `MOBILE_IOS_RELEASE_ENABLED=true`; when enabled, a mobile release PR merge
builds and verifies the IPA on macOS, then runs delivery on Linux, independently of the Android
build result. Ordinary merges do not deliver. The manual workflow delivers or checks status for
iOS alone, without a rebuild.
This implements the automation in [#104](https://github.com/Firqat-Najia/islamsenegal/issues/104);
the ticket remains open until a team member installs the release on an iPhone.

## Tool choice and Linux

We investigated [Fastlane pilot](https://docs.fastlane.tools/actions/pilot/), including its
Linux upload support. Current Transporter requires an export-generated `AppStoreInfo.plist`
next to the IPA. The verified `mobile-v2.1.3` release has no such sidecar, and must not be
rebuilt. Instead we use the maintained
[App Store Connect CLI](https://github.com/rudrankriyam/App-Store-Connect-CLI), pinned to
5.16.1 with its Linux amd64 SHA-256. Its upload command uses Apple's build-upload API and
presigned file operations without Xcode or Transporter. It handles authentication, transport,
history scanning (`builds next-build-number`), bounded processing waits (`builds wait`),
pagination and distribution (`publish testflight --build-id`). Our Python helper only checks
repository identity, older-build policy, upload/reuse decisions, internal group restrictions
and confirmed availability. It uses the CLI's exit codes, including 3 for authentication or
permissions and 7 for a pending processing/discovery wait. Raw CLI errors stay out of logs. Each run logs the matching store build and upload IDs and states,
so a skipped upload or a stuck record is visible.

We also evaluated
[Apple-Actions/upload-testflight-build v5](https://github.com/Apple-Actions/upload-testflight-build).
Its API backend supports Linux, but it does not supply our existing-build lookup, internal
group assignment or read-only status flow. Keeping `asc` covers those operations with one
maintained dependency. The wrapper does not implement an Apple HTTP/JWT client or polling loop.
All store operations, including upload, run on Linux. No App Store or external beta review
submission command is called.

## Account setup

The workflow reuses the signing secrets `APP_STORE_CONNECT_KEY_ID`,
`APP_STORE_CONNECT_ISSUER_ID`, and `APP_STORE_CONNECT_API_KEY_BASE64`. The key must have app
access and Admin or App Manager permission to manage TestFlight. Signing success proves
signing access; the first live delivery must also prove upload and group-assignment access.
Do not print keys, enable CLI API debugging, or upload credential/config files as artifacts.
The private key is supplied through the step environment; store output is captured and only
controlled error messages are logged.

An account owner must create an internal group for `islam.senegal` in App Store Connect and
add the team's existing App Store Connect users. Set repository **variable**
`TESTFLIGHT_INTERNAL_GROUP_ID` to that group's ID. The workflow reads and verifies that exact
group before uploading; it never creates groups or invites testers. External groups fail.
Read-only inspection with an authenticated CLI:

```bash
asc apps list --bundle-id islam.senegal --paginate
asc testflight groups list --app APP_ID --internal --paginate
asc testflight groups links view --group-id GROUP_ID --type betaTesters --paginate
```

During implementation on 2026-10-24, App Store Connect redirected to sign-in and no local
API credential was available. Group existence, membership and delivery permissions therefore
remain **unverified**, not confirmed missing. GitHub Actions secrets cannot be read back.
The three signing secret names exist, but `TESTFLIGHT_INTERNAL_GROUP_ID` is not configured
in repository variables as of this inspection; an account owner must set it after choosing
the internal group.
Account setup does not block reviewing or merging the implementation.

## Status and retry

Status is read-only. Delivery requires explicit authorization for the first live upload:

```bash
# Read-only: downloads/verifies the release and checks store state; no upload or assignment.
gh workflow run mobile-testflight.yml -f tag=mobile-v2.1.3 -f operation=status

# Upload if absent, or resume processing/group assignment if already uploaded.
gh workflow run mobile-testflight.yml -f tag=mobile-v2.1.3 -f operation=deliver
gh run list --workflow mobile-testflight.yml
gh run view RUN_ID
```

The workflow uses delivery code from its own revision and checks app versions in the resolved
tag commit. The tag, Gradle version, release manifest and derived build-number checks are
shared with Play delivery in `scripts/release_identity.py`; iOS also checks both Xcode version
files. The workflow downloads `islamsenegal-VERSION-BUILD.ipa` and checks GitHub's SHA-256.
The policy helper then runs the single `verify-ipa.sh` implementation for the bundle ID,
version, build, provisioning profile and code-signature files before contacting Apple. The macOS release job
cryptographically verifies the exported IPA before attaching it. Linux reuses those exact
bytes. The release-build workflow also reuses and verifies an existing IPA instead of
overwriting it. A changed binary requires a new release version.

Before upload, `asc builds next-build-number --platform IOS --processing-state all` scans
iOS build history, including expired/rejected builds and active upload records. The CLI
excludes failed upload reservations, so a supplemental `builds uploads list --state FAILED
--paginate` preserves our conservative guard for those numbers too. A higher number blocks
delivery and names both build numbers. An
existing build must match both marketing version and build number. Apple does not expose a
download of the processed original IPA here: matching store identity relies on the unique
version/build contract and preservation of the verified GitHub asset, not a processed-binary
byte comparison. Never replace release assets manually.

The macOS `xcodebuild -exportArchive` (method `app-store-connect`, Xcode 26) reserves an
upload record in state `AWAITING_UPLOAD` without sending the file; App Store Connect's UI does
not list it. Until 2026-11-21 the helper treated that reservation as an upload, so releases
2.2.0–2.7.0 never uploaded and waited in "discovery". When the only records for the build are
such reservations, delivery uploads once; any other upload record (processing, complete)
suppresses uploads even before a processed build appears. An
interrupted upload is handled conservatively: the workflow does not delete upload records or
blindly upload again. Inspect the upload and processing errors in App Store Connect; fix the
cause and use a new release when the binary must change. Never delete records just to bypass
the history check. After native processing succeeds, the helper checks the returned build's
marketing version, build number, platform and expiry, then passes its exact ID to
`publish testflight`. It never uses publish's newest-by-build-number selector. An existing
group membership (including all-build access) suppresses another assignment; this avoids
depending on undocumented idempotency of adding the same group twice. A write is followed
by a fresh readiness/membership read.

## States and recovery

| Result | Meaning and next action |
| --- | --- |
| Uploaded | Apple accepted the upload request; this does not mean installable. |
| Processing/unavailable | The CLI's ten-minute processing/discovery wait ended with a pending receipt (exit 7). Delivery fails the job; status still passes. Run status, then delivery to resume. |
| Processed/unavailable | Processing finished but internal readiness or group membership is not yet confirmed. Delivery fails the job; status still passes. Run status/retry; an assignment request alone is never reported as available. |
| Not uploaded | Read-only status found no matching build/upload; authorize delivery to upload. |
| Rejected / failed / expired | Failing job, never ready. Inspect Apple's errors; fix the binary with a new release version. |
| Missing export compliance | Resolve the declaration in App Store Connect, then retry; CI does not guess legal answers. |
| Permission / authentication failure | Verify the key, app access and role; retry after account-owner repair. Raw API output is suppressed. |
| Group missing or external | Configure the existing internal group's ID and membership, then retry. |
| Available | Processing is valid, Apple's internal build state permits testing, and the target group-to-build relationship was read back. Confirm installation on an iPhone. |

Store commands have request timeouts; upload and processing are each bounded to ten minutes,
the native distribution command to two minutes, and the delivery job to thirty. Status uses
a one-second native processing wait and enables `ASC_READ_ONLY=1` as an additional CLI-level
write guard. Different tags and retries
serialize for this app. A lost upload or group-write
response fails safely; the next delivery reads history/membership before writing again.
Status never writes to Apple. Neither delivery mode submits to App Store review, updates
listings, changes encryption declarations, invites testers or creates external beta access.

The existing baseline is `mobile-v2.1.3`, version **2.1.3**, build **20103**. Both signed
artifacts and the successful verification job were confirmed in
[release run 40088205278](https://github.com/Firqat-Najia/islamsenegal/actions/runs/40088205278).
The IPA SHA-256 is `665e10b42199a3e03d8eb9f14c535cffaec80e56fb51fcc247b95422eae09454`.
No live upload was performed during implementation.

## Policy tests

`python -m unittest discover -s scripts/tests -v` from the repository root runs both store suites
(install `scripts/requirements-play.txt` for the Play SDK first). TestFlight tests execute
the real entry point and IPA verifier against one fake `asc` executable on `PATH`. It keeps
store state across retries and checks command arguments, selectors, JSON parsing and exit
codes, including lost write responses, pending/rejected processing, missing permissions,
same-number identity conflicts, all-build group access and read-only status. It also refuses
review submission commands. No live account is needed, and CLI internals are not retested.

## Validation still required after authorization

1. Check the internal group and testers, then deliver the baseline.
2. Verify TestFlight shows version 2.1.3, build 20103 and the intended internal group.
3. Retry the same tag and confirm no duplicate upload.
4. Install from TestFlight on a team iPhone and smoke-test launch, playback and the live backend.
   Use identifiable test accounts where needed; test activity can affect production data.
