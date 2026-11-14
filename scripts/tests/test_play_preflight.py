import contextlib
import copy
import hashlib
import io
import json
import os
import sys
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from googleapiclient.discovery import build
from googleapiclient.errors import HttpError
from httplib2 import Response

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from play_preflight import (  # noqa: E402
    DeliveryError,
    discard,
    notes_directory,
    prepare,
    release_identity,
    sdk,
)
from play_metadata import PLAY_LOCALES, load_notes  # noqa: E402
import play_preflight  # noqa: E402


class FakePlay:
    """Exercise the real Google SDK against a fake Play API; never fake SDK methods."""

    def __init__(self):
        self.bundles = []
        self.apks = []
        self.tracks = [
            {
                "track": "production",
                "releases": [{"status": "completed", "versionCodes": ["24"]}],
            }
        ]
        self.calls = []
        self.listings = {
            locale: {"title": "Old title", "video": "https://example.com/video"}
            for locale in [*PLAY_LOCALES.values(), "de-DE"]
        }
        self.fail = None
        self.lose_commit_response = False

    def close(self):
        pass

    def request(self, uri, method="GET", body=None, headers=None, **kwargs):
        path = uri.split("?")[0].split("/edits")[-1]
        payload = json.loads(body) if body else None
        self.calls.append((method, path, payload))
        if self.fail == (method, path):
            return Response(
                {"status": "403"}
            ), b'{"error":{"message":"permission denied"}}'
        if (method, path) == ("POST", ""):
            self.edit_tracks = copy.deepcopy(self.tracks)
            self.edit_listings = copy.deepcopy(self.listings)
            data = {"id": "edit"}
        elif (method, path) == ("GET", "/edit/bundles"):
            data = {"bundles": self.bundles}
        elif (method, path) == ("GET", "/edit/apks"):
            data = {"apks": self.apks}
        elif (method, path) == ("GET", "/edit/tracks"):
            data = {"tracks": self.edit_tracks}
        elif (method, path) == ("PUT", "/edit/tracks/internal"):
            self.edit_tracks = [
                track for track in self.edit_tracks if track["track"] != "internal"
            ] + [payload]
            data = payload
        elif (method, path) == ("POST", "/edit:commit"):
            self.tracks = self.edit_tracks
            self.listings = self.edit_listings
            if self.lose_commit_response:
                self.lose_commit_response = False
                raise TimeoutError("commit response lost")
            data = {"id": "edit"}
        elif (method, path) == ("GET", "/edit/listings"):
            data = {
                "listings": [
                    {"language": locale, **listing}
                    for locale, listing in self.edit_listings.items()
                ]
            }
        elif method == "PATCH" and path.startswith("/edit/listings/"):
            locale = path.removeprefix("/edit/listings/")
            if locale not in self.edit_listings:
                return Response({"status": "404"}), b'{"error":{"message":"not found"}}'
            self.edit_listings[locale].update(payload)
            data = self.edit_listings[locale]
        elif method == "PUT" and path.startswith("/edit/listings/"):
            locale = path.removeprefix("/edit/listings/")
            self.edit_listings[locale] = payload
            data = payload
        elif (method, path) == ("DELETE", "/edit"):
            return Response({"status": "204"}), b""
        else:
            raise AssertionError((method, path))
        return Response({"status": "200"}), json.dumps(data).encode()


class PreflightTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.aab = Path(self.temp.name) / "release.aab"
        self.aab.write_bytes(b"verified release bundle")
        self.notes = Path(self.temp.name) / "notes"
        self.notes.mkdir()
        for locale in PLAY_LOCALES.values():
            (self.notes / f"whatsnew-{locale}").write_text(f"Notes {locale}")
        self.fake = FakePlay()
        self.service = build("androidpublisher", "v3", http=self.fake)
        self.edits = self.service.edits()
        self.production = copy.deepcopy(self.fake.tracks[0])

    def prepare(self):
        return prepare(self.edits, self.aab, "2.1.3", 20103, self.notes)

    def existing(self):
        self.fake.bundles = [
            {
                "versionCode": 20103,
                "sha256": hashlib.sha256(self.aab.read_bytes()).hexdigest(),
            }
        ]

    def assert_no_write(self):
        self.assertFalse(
            any(
                method == "PUT" or path.endswith(":commit")
                for method, path, _ in self.fake.calls
            )
        )

    def test_new_upload_hands_checked_edit_to_action_without_uploading_or_committing(
        self,
    ):
        self.assertEqual(("upload", "edit"), self.prepare())
        self.assertEqual(
            ["POST", "GET", "GET", "GET"], [call[0] for call in self.fake.calls]
        )
        self.assert_no_write()
        discard(self.edits, "edit")
        self.assertEqual(("DELETE", "/edit", None), self.fake.calls[-1])

    def test_identical_bundle_is_assigned_without_upload_and_retry_is_noop(self):
        self.existing()
        self.assertEqual(("assigned_existing", ""), self.prepare())
        self.assertEqual(self.production, self.fake.tracks[0])
        release = self.fake.tracks[1]["releases"][0]
        self.assertEqual(["20103"], release["versionCodes"])
        self.assertEqual(load_notes(self.notes), release["releaseNotes"])
        self.fake.calls.clear()
        self.assertEqual(("already_assigned", ""), self.prepare())
        self.assert_no_write()

    def test_lost_commit_response_can_be_retried_without_upload(self):
        self.existing()
        self.fake.lose_commit_response = True
        with self.assertRaises(TimeoutError):
            self.prepare()
        self.fake.calls.clear()
        self.assertEqual(("already_assigned", ""), self.prepare())
        self.assert_no_write()

    def test_code_used_by_different_or_unverifiable_binary_fails(self):
        for digest in ("0" * 64, None):
            self.existing()
            self.fake.bundles[0]["sha256"] = digest
            with (
                self.subTest(digest=digest),
                self.assertRaisesRegex(DeliveryError, "different or unverifiable"),
            ):
                self.prepare()
            self.assert_no_write()

    def test_code_used_by_apk_is_not_accepted_as_our_bundle(self):
        self.fake.apks = [{"versionCode": 20103}]
        with self.assertRaisesRegex(DeliveryError, "already used"):
            self.prepare()
        self.assert_no_write()

    def test_newer_version_in_any_history_source_blocks_delivery(self):
        for source in ("bundles", "apks", "tracks"):
            with self.subTest(source=source):
                if source == "tracks":
                    self.fake.tracks.append(
                        {"track": "beta", "releases": [{"versionCodes": ["20200"]}]}
                    )
                else:
                    setattr(self.fake, source, [{"versionCode": 20200}])
                with self.assertRaisesRegex(DeliveryError, "20200.*20103"):
                    self.prepare()
                self.assert_no_write()
                self.fake.bundles = []
                self.fake.apks = []

    def test_existing_bundle_cannot_roll_back_a_newer_release(self):
        self.existing()
        self.fake.apks = [{"versionCode": 20104}]
        with self.assertRaisesRegex(DeliveryError, "20104.*20103"):
            self.prepare()
        self.assert_no_write()

    def test_permission_failure_aborts_and_reuse_track_failure_discards_edit(self):
        self.fake.fail = ("POST", "")
        with self.assertRaises(HttpError):
            self.prepare()
        self.assert_no_write()
        self.existing()
        self.fake.fail = ("PUT", "/edit/tracks/internal")
        with self.assertRaises(HttpError):
            self.prepare()
        self.assertEqual(self.production, self.fake.tracks[0])
        self.assertEqual("DELETE", self.fake.calls[-1][0])
        self.fake.fail = None
        self.assertEqual(("assigned_existing", ""), self.prepare())

    def test_invalid_notes_make_no_api_call_even_for_existing_bundle(self):
        self.existing()
        for text in (" ", "x" * 501):
            (self.notes / "whatsnew-ar").write_text(text)
            with self.assertRaisesRegex(DeliveryError, "whatsnew-ar.*1–500"):
                self.prepare()
            self.assertEqual([], self.fake.calls)


class InputTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.source = Path(self.temp.name)
        (self.source / "apps/mobile/composeApp").mkdir(parents=True)
        self.set_version("2.1.3")

    def set_version(self, version):
        (self.source / "apps/mobile/composeApp/build.gradle.kts").write_text(
            f'val appVersion = "{version}" // x-release-please-version\n'
        )
        (self.source / ".release-please-manifest.json").write_text(
            json.dumps({"apps/mobile": version})
        )

    def test_release_identity_and_version_collision_boundaries(self):
        self.assertEqual(
            ("2.1.3", 20103), release_identity("mobile-v2.1.3", self.source)
        )
        for version in ("2.100.0", "2.1.100"):
            self.set_version(version)
            with self.assertRaisesRegex(DeliveryError, "below 100"):
                release_identity("mobile-v" + version, self.source)
        self.set_version("2.99.99")
        self.assertEqual(
            ("2.99.99", 29999), release_identity("mobile-v2.99.99", self.source)
        )

    def test_wrong_tag_or_manifest_is_rejected(self):
        for tag in (
            "main",
            "web-v2.1.3",
            "mobile-v2.1.4",
            "mobile-v02.1.3",
            "mobile-v2.1.3-beta",
        ):
            with self.subTest(tag=tag), self.assertRaises(DeliveryError):
                release_identity(tag, self.source)
        (self.source / ".release-please-manifest.json").write_text(
            '{"apps/mobile":"2.1.4"}'
        )
        with self.assertRaises(DeliveryError):
            release_identity("mobile-v2.1.3", self.source)

    def test_action_notes_format_and_fallback(self):
        fallback = notes_directory(self.source, "2.1.3")
        self.assertTrue((fallback / "whatsnew-fr-FR").is_file())
        directory = self.source / "apps/mobile/store/play/release-notes/2.1.3"
        directory.mkdir(parents=True)
        with self.assertRaises(DeliveryError):
            notes_directory(self.source, "2.1.3")
        path = directory / "whatsnew-fr-FR"
        for locale in PLAY_LOCALES.values():
            (directory / f"whatsnew-{locale}").write_text("Notes relues")
        path.write_text("Notes relues")
        self.assertEqual(directory, notes_directory(self.source, "2.1.3"))
        for text in (" ", "x" * 501):
            path.write_text(text)
            with self.assertRaises(DeliveryError):
                notes_directory(self.source, "2.1.3")

    def test_notes_preview_matches_delivery_selection_without_store_access(self):
        directory = self.source / "apps/mobile/store/play/release-notes/2.1.3"
        for per_version in (False, True):
            if per_version:
                directory.mkdir(parents=True)
                for locale in PLAY_LOCALES.values():
                    (directory / f"whatsnew-{locale}").write_text(f"Reviewed {locale}")
            output = io.StringIO()
            with (
                self.subTest(per_version=per_version),
                patch.object(
                    sys,
                    "argv",
                    [
                        "play_preflight.py",
                        "--source",
                        str(self.source),
                        "--tag",
                        "mobile-v2.1.3",
                        "--notes-only",
                    ],
                ),
                patch.object(play_preflight, "sdk") as client,
                contextlib.redirect_stdout(output),
            ):
                self.assertEqual(0, play_preflight.main())
                client.assert_not_called()
            selected = notes_directory(self.source, "2.1.3")
            self.assertIn(str(selected), output.getvalue())
            for note in load_notes(selected):
                self.assertIn(f"### {note['language']}", output.getvalue())
                self.assertIn(note["text"].strip(), output.getvalue())

    def test_invalid_notes_fail_cli_before_sdk_access(self):
        directory = self.source / "apps/mobile/store/play/release-notes/2.1.3"
        directory.mkdir(parents=True)
        aab = self.source / "verified.aab"
        aab.write_bytes(b"verified")
        with (
            patch.object(
                sys,
                "argv",
                [
                    "play_preflight.py",
                    "--source",
                    str(self.source),
                    "--tag",
                    "mobile-v2.1.3",
                    "--aab",
                    str(aab),
                ],
            ),
            patch.object(play_preflight, "sdk") as client,
            contextlib.redirect_stderr(io.StringIO()) as errors,
        ):
            self.assertEqual(1, play_preflight.main())
            self.assertIn("Missing Play text file", errors.getvalue())
            client.assert_not_called()

    def test_missing_credential_has_clear_message(self):
        with (
            patch.dict(os.environ, {}, clear=True),
            self.assertRaisesRegex(DeliveryError, "credential is missing"),
        ):
            sdk()


if __name__ == "__main__":
    unittest.main()
