"""Validate repository phone screenshots, or explicitly publish them in one Play edit."""

import argparse
import json
import struct
import sys
from pathlib import Path

from google.auth.exceptions import GoogleAuthError
from googleapiclient.errors import HttpError
from googleapiclient.http import MediaFileUpload
from httplib2 import HttpLib2Error
from play_listing import api_error
from play_metadata import PLAY_LOCALES
from play_preflight import PACKAGE, discard, sdk
from release_identity import DeliveryError

CONFIG = Path(__file__).resolve().parent.parent / "store/screenshots.json"
SCREENSHOTS = CONFIG.parent / "play/screenshots"


def require(condition):
    if not condition:
        raise ValueError("Invalid screenshots")


def jpeg_dimensions(data):
    require(data[:2] == b"\xff\xd8" and data[-2:] == b"\xff\xd9")
    offset = 2
    while offset < len(data):
        require(data[offset] == 0xFF)
        marker = data[offset + 1]
        size = struct.unpack(">H", data[offset + 2 : offset + 4])[0]
        require(size >= 2 and offset + 2 + size <= len(data))
        # Start-of-frame segments carry height and width; skip tables and metadata.
        if 0xC0 <= marker <= 0xCF and marker not in (0xC4, 0xC8, 0xCC):
            require(size >= 8)
            height, width = struct.unpack(">HH", data[offset + 5 : offset + 9])
            return width, height
        require(marker != 0xDA)  # Dimensions must precede the image scan.
        offset += size + 2
    raise ValueError("JPEG has no frame dimensions")


def expected_files():
    config = json.loads(CONFIG.read_text())
    return [
        f"{locale}/{screen}.jpg"
        for locale in PLAY_LOCALES.values()
        for screen in config["screens"]
    ]


def validate(directory):
    try:
        config = json.loads(CONFIG.read_text())
        require({path.name for path in directory.iterdir()} == set(PLAY_LOCALES.values()))
        for locale in PLAY_LOCALES.values():
            require(
                {path.name for path in (directory / locale).iterdir()}
                == {f"{screen}.jpg" for screen in config["screens"]}
            )
        for name in expected_files():
            require(jpeg_dimensions((directory / name).read_bytes()) == (1080, 1920))
    except (OSError, ValueError, IndexError, struct.error) as error:
        raise DeliveryError(
            "Screenshots must contain exactly the five expected 1080x1920 JPEGs in each of "
            "fr-FR, en-US, ar and es-ES, with no extra files. Review and commit the corrected "
            "images before publishing. No store edit was opened."
        ) from error


def publish(directory):
    validate(directory)  # Validate all locales before opening credentials.
    with sdk() as service:
        edits = service.edits()
        edit_id = edits.insert(packageName=PACKAGE, body={}).execute()["id"]
        params = {"packageName": PACKAGE, "editId": edit_id}
        try:
            for locale in PLAY_LOCALES.values():
                images = {**params, "language": locale, "imageType": "phoneScreenshots"}
                edits.images().deleteall(**images).execute()
                for name in expected_files():
                    if name.startswith(locale + "/"):
                        media = MediaFileUpload(
                            str(directory / name), mimetype="image/jpeg", resumable=False
                        )
                        edits.images().upload(**images, media_body=media).execute()
            edits.commit(**params).execute()
        finally:
            discard(edits, edit_id)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--directory", type=Path, default=SCREENSHOTS)
    parser.add_argument("--publish", action="store_true")
    args = parser.parse_args()
    try:
        if args.publish:
            publish(args.directory)
            print("Play phone screenshots committed for fr-FR, en-US, ar and es-ES.")
        else:
            validate(args.directory)
            print("Play screenshots valid: 20 JPEGs. No store access.")
        return 0
    except (
        DeliveryError,
        HttpError,
        GoogleAuthError,
        HttpLib2Error,
        OSError,
        ValueError,
    ) as error:
        print(
            (
                str(error)
                if isinstance(error, DeliveryError)
                else f"Play rejected the screenshots: {api_error(error)}. Check Manage store presence permission and "
                "conflicting Play edits. After an interrupted commit, inspect Play Console before retrying."
                if isinstance(error, HttpError)
                else "Screenshot publication failed. Check credentials, Manage store presence permission and conflicting "
                "Play edits. After an interrupted commit, inspect Play Console before retrying."
            ),
            file=sys.stderr,
        )
        return 1


if __name__ == "__main__":
    sys.exit(main())
