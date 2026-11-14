"""Validate repository listing text, or explicitly publish it in one Play edit."""

import argparse
import sys
from pathlib import Path

from google.auth.exceptions import GoogleAuthError
from googleapiclient.errors import HttpError
from httplib2 import HttpLib2Error
from play_metadata import load_listings
from play_preflight import PACKAGE, discard, sdk
from release_identity import DeliveryError


def api_error(error):
    # Google's status and message describe the request, not the credential.
    return f"HTTP {error.status_code}: {error.reason}"


def publish(directory):
    listings = load_listings(directory)  # Validate every locale before opening the SDK.
    with sdk() as service:
        edits = service.edits()
        edit_id = edits.insert(packageName=PACKAGE, body={}).execute()["id"]
        params = {"packageName": PACKAGE, "editId": edit_id}
        try:
            found = edits.listings().list(**params).execute().get("listings", [])
            existing = sorted(listing["language"] for listing in found)
            print(f"Play listing languages before publishing: {', '.join(existing) or 'none'}")
            for locale, body in listings.items():
                # Patch keeps unmanaged fields such as the video; only update can add a language.
                request = edits.listings().patch if locale in existing else edits.listings().update
                try:
                    request(**params, language=locale, body=body).execute()
                except HttpError as error:
                    raise DeliveryError(f"Play rejected the {locale} listing: {api_error(error)}") from None
            try:
                edits.commit(**params).execute()
            except HttpError as error:
                raise DeliveryError(f"Play rejected the listing commit: {api_error(error)}") from None
        finally:
            discard(edits, edit_id)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--listing",
        type=Path,
        default=Path(__file__).resolve().parent.parent / "store/play/listing",
    )
    parser.add_argument(
        "--publish",
        action="store_true",
        help="Write to Play; default is validation only",
    )
    args = parser.parse_args()
    try:
        if args.publish:
            publish(args.listing)
            print("Play listing committed for fr-FR, en-US, ar and es-ES.")
        else:
            load_listings(args.listing)
            print("Play listing valid for fr-FR, en-US, ar and es-ES. No store access.")
        return 0
    except (
        DeliveryError,
        HttpError,
        GoogleAuthError,
        HttpLib2Error,
        OSError,
        ValueError,
    ) as error:
        # SDK/auth exception bodies may contain credential or request details.
        message = (
            str(error)
            if isinstance(error, DeliveryError)
            else (
                "Play listing failed. Check UTF-8 files, credentials, Manage store presence "
                "permission and conflicting Play Console edits before retrying."
            )
        )
        print(message, file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
