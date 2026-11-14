# Frozen catalogue

`snapshot.json` contains a GET-only snapshot of the public production endpoints used by
`shared/.../data/remote/IslamSenegalApi.kt`. Its timestamp and image source mapping record
provenance. Titles, descriptions, speaker names, durations, IDs and playlist membership retain
their published values in every UI locale. No invented content or translations are added.

The selection includes seven lecture series (589, 588, 585, 591, 22, 62, 586), the complete historical
Al-Hussary recitation playlist (605), Malick Diaw's recitations (150), and the latest eight tracks
at refresh time. All 309 playlist tracks are included, so the published counts and durations still describe the full
series. These offer recognizable illustrated covers, several speakers, Islamic learning,
hadith and Quran recitation. Nine cards fill the catalogue's three-column phone grid.
Home promotes the same real series, with Al-Hussary second so the
first screen shows both lectures and recitations. Player/history use track 15767, “La préservation
des cinq nécessités” by Dr. Mouhammad Ahmad LO: its published description and real 1,469,857 ms duration
support a paused position at 15:00. A favorite and second history entry use track 13414 from
Hilyatu Taalib Al-Ilm. Favorite playlists are Hilyatu Taalib Al-Ilm and Al-Hussary.
These local user actions are seeded by the test APK, without an account.

`covers/` contains deduplicated JPEGs bounded to 512 × 512, preserving aspect ratio. Their
filenames derive from the original URL. The API serves them locally under `/media/`; no
production image or audio request is needed while capturing. Audio URLs are replaced with
local, unserved URLs at runtime, and the instrumentation player never streams audio.
The test APK allows Coil to fetch loopback images even without internet connectivity and
waits for image requests to finish; a failed cover request fails capture instead of recording
a stable placeholder. This configuration is confined to instrumentation.
Other unrecorded list endpoints return empty lists. `FIXTURE_EMPTY=1` supports empty states.

From `apps/mobile`, run `make fixture-refresh` to replace the snapshot and covers. Requires
curl, jq and ffmpeg. The script uses public GET requests only, with no credentials or write
operations. It fetches the selected series in full, the current latest eight tracks and the
fixed player track separately (so later latest pages can change). Review the JSON/cover diff
and recapture all four locales after a refresh. Normal builds and captures never refresh.

Run `make fixture-api` for the local server, or use `make store-screenshots` as documented in
`docs/content/apps/mobile-screenshots.md` at the repository root. Fixture JPEGs are committed
assets; the 20 Play screenshots are also committed, under `store/play/screenshots/<locale>/`
as RGB JPEGs at quality 92 with metadata stripped. Capture locally, review all images in the
PR's Files changed, then merge. The listing workflow publishes those committed images from
`main` when explicitly selected with `screenshots=true`.
