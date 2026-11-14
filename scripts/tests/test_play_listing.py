import contextlib
import copy
import io
import shutil
import sys
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from googleapiclient.discovery import build
from googleapiclient.errors import HttpError

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import play_listing  # noqa: E402
from play_metadata import LISTING_FIELDS, PLAY_LOCALES, load_listings, load_notes  # noqa: E402
from release_identity import DeliveryError  # noqa: E402
from test_play_preflight import FakePlay  # noqa: E402

STORE = Path(__file__).resolve().parents[2] / "store/play"


class ListingTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.directory = Path(self.temp.name) / "listing"
        shutil.copytree(STORE / "listing", self.directory)
        self.fake = FakePlay()
        self.service = build("androidpublisher", "v3", http=self.fake)
        self.addCleanup(self.service.close)

    def test_app_to_play_locale_mapping_and_repository_text(self):
        self.assertEqual(
            {"fr": "fr-FR", "en": "en-US", "ar": "ar", "es": "es-ES"}, PLAY_LOCALES
        )
        self.assertEqual(set(PLAY_LOCALES.values()), set(load_listings(self.directory)))
        for directory in (STORE / "release-notes").iterdir():
            with self.subTest(notes=directory.name):
                self.assertEqual(
                    list(PLAY_LOCALES.values()),
                    [note["language"] for note in load_notes(directory)],
                )

    def test_each_missing_blank_or_overlong_field_fails_before_sdk_access(self):
        for locale in PLAY_LOCALES.values():
            for filename, limit in LISTING_FIELDS.values():
                path = self.directory / locale / filename
                original = path.read_text()
                for invalid in (None, " \n", "é" * (limit + 1)):
                    with self.subTest(
                        locale=locale, field=filename, invalid=invalid is None
                    ):
                        if invalid is None:
                            path.unlink()
                        else:
                            path.write_text(invalid, encoding="utf-8")
                        with patch.object(play_listing, "sdk") as client:
                            with self.assertRaisesRegex(DeliveryError, filename):
                                play_listing.publish(self.directory)
                            client.assert_not_called()
                        self.assertEqual([], self.fake.calls)
                        path.write_text(original, encoding="utf-8")

    def test_limits_count_unicode_characters_and_allow_final_newline(self):
        for field, (filename, limit) in LISTING_FIELDS.items():
            (self.directory / "ar" / filename).write_text(
                "ع" * limit + "\n", encoding="utf-8"
            )
            self.assertEqual("ع" * limit, load_listings(self.directory)["ar"][field])

    def test_success_patches_only_managed_fields_and_locales_then_commits_once(self):
        original = copy.deepcopy(self.fake.listings)
        with patch.object(play_listing, "sdk", return_value=self.service):
            play_listing.publish(self.directory)
        self.assertEqual(
            [
                ("POST", ""),
                ("GET", "/edit/listings"),
                *[
                    ("PATCH", f"/edit/listings/{locale}")
                    for locale in PLAY_LOCALES.values()
                ],
                ("POST", "/edit:commit"),
                ("DELETE", "/edit"),
            ],
            [(method, path) for method, path, _ in self.fake.calls],
        )
        for locale, body in load_listings(self.directory).items():
            self.assertEqual(original[locale] | body, self.fake.listings[locale])
        self.assertEqual(original["de-DE"], self.fake.listings["de-DE"])
        for method, _, body in self.fake.calls:
            if method == "PATCH":
                self.assertEqual(set(LISTING_FIELDS), set(body))

    def test_missing_languages_are_created_and_existing_ones_patched(self):
        del self.fake.listings["en-US"], self.fake.listings["ar"]
        original = copy.deepcopy(self.fake.listings)
        with patch.object(play_listing, "sdk", return_value=self.service):
            play_listing.publish(self.directory)
        methods = {path: method for method, path, _ in self.fake.calls}
        self.assertEqual("PUT", methods["/edit/listings/en-US"])
        self.assertEqual("PUT", methods["/edit/listings/ar"])
        self.assertEqual("PATCH", methods["/edit/listings/fr-FR"])
        expected = load_listings(self.directory)
        self.assertEqual(expected["en-US"], self.fake.listings["en-US"])
        self.assertEqual(original["fr-FR"] | expected["fr-FR"], self.fake.listings["fr-FR"])

    def test_failure_discards_edit_without_commit_or_partial_publication(self):
        for failure in (
            ("POST", ""),
            ("PATCH", "/edit/listings/ar"),
            ("POST", "/edit:commit"),
        ):
            with self.subTest(failure=failure):
                self.fake.calls.clear()
                self.fake.fail = failure
                original = copy.deepcopy(self.fake.listings)
                with patch.object(play_listing, "sdk", return_value=self.service):
                    expected = HttpError if failure[1] == "" else play_listing.DeliveryError
                    with self.assertRaises(expected) as raised:
                        play_listing.publish(self.directory)
                if failure[0] == "PATCH":
                    self.assertIn("ar listing: HTTP ", str(raised.exception))
                if failure[1] == "/edit:commit":
                    self.assertIn("listing commit: HTTP ", str(raised.exception))
                self.assertEqual(original, self.fake.listings)
                if failure[1] != "":
                    self.assertEqual(("DELETE", "/edit", None), self.fake.calls[-1])
                if failure[0] == "PATCH":
                    self.assertFalse(
                        any(path.endswith(":commit") for _, path, _ in self.fake.calls)
                    )

    def test_default_cli_is_validation_only_and_invalid_publish_has_clear_error(self):
        with (
            patch.object(
                sys, "argv", ["play_listing.py", "--listing", str(self.directory)]
            ),
            patch.object(play_listing, "sdk") as client,
            contextlib.redirect_stdout(io.StringIO()),
        ):
            self.assertEqual(0, play_listing.main())
            client.assert_not_called()
        (self.directory / "ar/title.txt").unlink()
        with (
            patch.object(
                sys,
                "argv",
                ["play_listing.py", "--listing", str(self.directory), "--publish"],
            ),
            patch.object(play_listing, "sdk") as client,
            contextlib.redirect_stderr(io.StringIO()) as errors,
        ):
            self.assertEqual(1, play_listing.main())
            self.assertIn("ar/title.txt", errors.getvalue())
            client.assert_not_called()


class NotesTests(unittest.TestCase):
    def test_every_locale_is_required_and_note_limit_is_500(self):
        with tempfile.TemporaryDirectory() as temp:
            directory = Path(temp)
            for locale in PLAY_LOCALES.values():
                (directory / f"whatsnew-{locale}").write_text(
                    "ع" * 500, encoding="utf-8"
                )
            self.assertEqual(4, len(load_notes(directory)))
            for locale in PLAY_LOCALES.values():
                path = directory / f"whatsnew-{locale}"
                for invalid in (None, " \n", "ع" * 501):
                    if invalid is None:
                        path.unlink()
                    else:
                        path.write_text(invalid, encoding="utf-8")
                    with self.subTest(locale=locale, invalid=invalid is None):
                        with self.assertRaisesRegex(
                            DeliveryError, f"whatsnew-{locale}"
                        ):
                            load_notes(directory)
                    path.write_text("ع" * 500, encoding="utf-8")
            (directory / "whatsnew-es").write_text("Wrong Play code")
            with self.assertRaisesRegex(DeliveryError, "Unsupported.*whatsnew-es"):
                load_notes(directory)


if __name__ == "__main__":
    unittest.main()
