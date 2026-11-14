# Mobile store scripts

Android release delivery uses the **mobile Play internal testing** GitHub Actions workflow.
It downloads and verifies an existing GitHub release AAB, then assigns it to internal testing.
It has no production option. Retry without rebuilding or running iOS:

```bash
gh workflow run mobile-play.yml -R Firqat-Najia/islamsenegal -f tag=mobile-v2.1.3
```

Setup, testers, release notes, recovery and production promotion:
[Play internal testing](../../../docs/content/apps/mobile-play.md).

Run the fake-store tests from `apps/mobile`, with Python 3.11+ in a virtual environment:

```bash
python -m pip install -r scripts/requirements-play.txt
python -m unittest discover -s scripts/tests -v
```

`mobile-play.yml` uses the pinned `r0adkll/upload-google-play` action for uploads.
`play_preflight.py` keeps the repository's version/hash guards and reassigns identical existing
bundles using Google's official SDK. The old standalone uploader is removed. Use the workflow
so asset digest, signature, package and version checks always run first. Release notes use
the action's standard `whatsnew-<locale>` files, documented in the link above.

Listing text lives in `store/play/listing/<Play locale>/` as `title.txt`,
`short_description.txt` and `full_description.txt`. `play_listing.py` validates without store
access by default; the manual **mobile Play listing** workflow publishes only when `dry-run`
is false. Arabic and Spanish text is a draft pending native-speaker review. See the guide above
for editing, locale mapping and the additional Play Console permission.
