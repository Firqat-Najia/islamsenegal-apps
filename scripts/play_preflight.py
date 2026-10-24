"""Repo release guards around the maintained upload-google-play action.

Google's SDK owns authentication, requests and edit serialization. New bundle uploads
are handed to the GitHub Action; only reuse of an existing bundle is performed here.
"""

import argparse
import hashlib
import json
import os
import re
import sys
from pathlib import Path

from google.auth.exceptions import GoogleAuthError
from google.oauth2.service_account import Credentials
from google_auth_httplib2 import AuthorizedHttp
from googleapiclient.discovery import build as google_api
from googleapiclient.errors import HttpError
from httplib2 import Http, HttpLib2Error

PACKAGE = "com.islam.senegal"


class DeliveryError(Exception):
    """An actionable release-policy failure suitable for CI logs."""


def release_identity(tag, source):
    match = re.fullmatch(r"mobile-v(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)", tag)
    if not match:
        raise DeliveryError("Expected an existing mobile-vX.Y.Z release tag.")
    major, minor, patch = map(int, match.groups())
    if minor >= 100 or patch >= 100:
        raise DeliveryError(
            "Minor and patch must be below 100 to keep build numbers unique."
        )
    build = major * 10000 + minor * 100 + patch
    if not 1 <= build <= 2100000000:
        raise DeliveryError("Derived version code must be between 1 and 2100000000.")
    version = tag.removeprefix("mobile-v")
    gradle = (source / "apps/mobile/composeApp/build.gradle.kts").read_text()
    versions = re.findall(
        r'^val appVersion = "([^"]+)" // x-release-please-version$',
        gradle,
        re.MULTILINE,
    )
    manifest = json.loads((source / ".release-please-manifest.json").read_text())
    if versions != [version] or manifest.get("apps/mobile") != version:
        raise DeliveryError(
            "Tag, tagged appVersion and release manifest must have the same version."
        )
    return version, build


def notes_directory(source, version):
    directory = source / f"apps/mobile/store/play/release-notes/{version}"
    if not directory.exists():
        directory = Path(__file__).parent.parent / "store/play/release-notes/default"
    files = list(directory.glob("whatsnew-*"))
    if not files:
        raise DeliveryError(
            "Release notes directory contains no whatsnew-<locale> files."
        )
    for path in files:
        text = path.read_text()
        if (
            not re.fullmatch(r"whatsnew-[a-z]{2,3}(?:-[A-Za-z0-9]{2,8})*", path.name)
            or not text.strip()
            or len(text) > 500
        ):
            raise DeliveryError(
                "Each whatsnew-<locale> file must have a valid locale and 1–500 characters."
            )
    return directory


def sdk():
    path = os.environ.get("GOOGLE_APPLICATION_CREDENTIALS")
    if not path:
        raise DeliveryError(
            "Play credential is missing; set PLAY_SERVICE_ACCOUNT_JSON_BASE64."
        )
    credentials = Credentials.from_service_account_file(
        path, scopes=["https://www.googleapis.com/auth/androidpublisher"]
    )
    return google_api(
        "androidpublisher",
        "v3",
        http=AuthorizedHttp(credentials, http=Http(timeout=180)),
    )


def discard(edits, edit_id):
    try:
        edits.delete(packageName=PACKAGE, editId=edit_id).execute()
    except (HttpError, GoogleAuthError, HttpLib2Error, OSError):
        pass  # Already committed/expired, or cleanup unavailable; the next run opens a fresh edit.


def prepare(edits, aab, version, code, notes):
    """Check store history, then hand off a new upload or reuse an identical bundle."""
    edit_id = edits.insert(packageName=PACKAGE, body={}).execute()["id"]
    params = {"packageName": PACKAGE, "editId": edit_id}
    handoff = False
    try:
        bundles = edits.bundles().list(**params).execute().get("bundles", [])
        apks = edits.apks().list(**params).execute().get("apks", [])
        tracks = edits.tracks().list(**params).execute().get("tracks", [])
        codes = [int(item["versionCode"]) for item in bundles + apks]
        codes += [
            int(value)
            for track in tracks
            for release in track.get("releases", [])
            for value in release.get("versionCodes", [])
        ]
        if max(codes, default=0) > code:
            raise DeliveryError(
                f"Play already has version code {max(codes)}; this release is {code}. Create a newer release."
            )
        existing = next(
            (item for item in bundles if int(item["versionCode"]) == code), None
        )
        if not existing:
            if code in codes:
                raise DeliveryError(
                    f"Version code {code} is already used by an unverifiable binary. Create a new release version."
                )
            handoff = True
            return "upload", edit_id
        with aab.open("rb") as payload:
            digest = hashlib.file_digest(payload, "sha256").hexdigest()
        if (existing.get("sha256") or "").lower() != digest:
            raise DeliveryError(
                f"Version code {code} belongs to a different or unverifiable binary. Create a new release version."
            )
        if any(
            track.get("track") == "internal"
            and any(
                release.get("status") == "completed"
                and str(code) in release.get("versionCodes", [])
                for release in track.get("releases", [])
            )
            for track in tracks
        ):
            return "already_assigned", ""
        # The upload action requires a release file and always uploads it. The SDK handles
        # this reuse-only case, assigning the hash-checked bundle without a duplicate upload.
        release_notes = [
            {"language": path.name.removeprefix("whatsnew-"), "text": path.read_text()}
            for path in sorted(notes.glob("whatsnew-*"))
        ]
        edits.tracks().update(
            **params,
            track="internal",
            body={
                "track": "internal",
                "releases": [
                    {
                        "name": version,
                        "versionCodes": [str(code)],
                        "status": "completed",
                        "releaseNotes": release_notes,
                    }
                ],
            },
        ).execute()
        edits.commit(**params).execute()
        return "assigned_existing", ""
    finally:
        if not handoff:
            discard(edits, edit_id)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--tag")
    parser.add_argument("--source", type=Path)
    parser.add_argument("--aab", type=Path)
    parser.add_argument("--identity-only", action="store_true")
    parser.add_argument("--discard-edit")
    args = parser.parse_args()
    try:
        if args.discard_edit:
            with sdk() as service:
                discard(service.edits(), args.discard_edit)
            return 0
        if not args.tag or not args.source:
            raise DeliveryError(
                "--tag and --source are required for release preflight."
            )
        version, code = release_identity(args.tag, args.source)
        if args.identity_only:
            print(version, code)
            return 0
        if not args.aab or not args.aab.is_file():
            raise DeliveryError(
                "Verified release AAB is missing; download the GitHub asset instead of rebuilding."
            )
        notes = notes_directory(args.source, version)
        with sdk() as service:
            action, edit_id = prepare(service.edits(), args.aab, version, code, notes)
        with open(os.environ["GITHUB_OUTPUT"], "a") as output:
            output.write(
                f"action={action}\nedit_id={edit_id}\nnotes={notes.resolve()}\n"
            )
        print(f"{version} ({code}): {action.replace('_', ' ')}")
        return 0
    except (
        DeliveryError,
        HttpError,
        GoogleAuthError,
        HttpLib2Error,
        OSError,
        ValueError,
    ) as error:
        # Do not dump the SDK's HTTP/auth exception bodies or credential parser details.
        message = (
            str(error)
            if isinstance(error, DeliveryError)
            else "Play preflight failed. Check credential/app testing permissions, release files and Play Console; retry this tag after any conflicting edits finish."
        )
        print(message, file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
