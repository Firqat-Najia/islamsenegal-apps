import copy
import io
import sys
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from googleapiclient.discovery import build
from googleapiclient.errors import HttpError
from httplib2 import Response
from test_play_preflight import FakePlay

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import play_screenshots  # noqa: E402
from play_metadata import PLAY_LOCALES  # noqa: E402
from release_identity import DeliveryError  # noqa: E402


class ScreenshotPlay(FakePlay):
    def __init__(self):
        super().__init__()
        self.upload_types = []
        self.images = {
            (locale, kind): [b"old image"]
            for locale in [*PLAY_LOCALES.values(), "de-DE"]
            for kind in ("phoneScreenshots", "featureGraphic", "sevenInchScreenshots")
        }

    def request(self, uri, method="GET", body=None, headers=None, **kwargs):
        path = uri.split("?")[0].split("/edits")[-1]
        if path.endswith("/phoneScreenshots"):
            self.calls.append((method, path, body))
            if self.fail == (method, path):
                return (
                    Response({"status": "403"}),
                    b'{"error":{"message":"permission denied"}}',
                )
            locale = path.split("/")[3]
            key = (locale, "phoneScreenshots")
            if method == "DELETE":
                self.edit_images[key] = []
                return Response({"status": "204"}), b""
            if method == "POST":
                self.upload_types.append(headers["content-type"])
                self.edit_images[key].append(body)
                return Response({"status": "200"}), b'{"image":{"id":"image"}}'
            raise AssertionError((method, path))
        response = super().request(uri, method, body, headers, **kwargs)
        if method == "POST" and path == "":
            self.edit_images = copy.deepcopy(self.images)
        if method == "POST" and path == "/edit:commit" and response[0].status == 200:
            self.images = self.edit_images
        return response


class ScreenshotTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.directory = Path(self.temp.name)
        self.contents = {}
        for name in play_screenshots.expected_files():
            path = self.directory / name
            path.parent.mkdir(exist_ok=True)
            self.contents[name] = (play_screenshots.SCREENSHOTS / name).read_bytes()
            path.write_bytes(self.contents[name])
        self.data = self.contents[play_screenshots.expected_files()[0]]
        self.fake = ScreenshotPlay()
        self.service = build("androidpublisher", "v3", http=self.fake)

    def publish(self):
        with patch.object(play_screenshots, "sdk", return_value=self.service):
            play_screenshots.publish(self.directory)

    def test_exact_images_in_order_and_only_managed_phone_locales_change(self):
        original = copy.deepcopy(self.fake.images)
        listings = copy.deepcopy(self.fake.listings)
        tracks = copy.deepcopy(self.fake.tracks)
        self.publish()
        for key in original:
            if key[0] in PLAY_LOCALES.values() and key[1] == "phoneScreenshots":
                self.assertEqual(
                    [
                        self.contents[f"{key[0]}/{name}.jpg"]
                        for name in [
                            "01-home",
                            "02-lecture-list",
                            "03-lecture-details",
                            "04-player",
                            "05-library",
                        ]
                    ],
                    self.fake.images[key],
                )
            else:
                self.assertEqual(original[key], self.fake.images[key])
        self.assertEqual(listings, self.fake.listings)
        self.assertEqual(tracks, self.fake.tracks)
        self.assertEqual(["image/jpeg"] * 20, self.fake.upload_types)
        self.assertEqual(1, sum(path == "" for _, path, _ in self.fake.calls))
        self.assertEqual(
            1, sum(path == "/edit:commit" for _, path, _ in self.fake.calls)
        )
        image_calls = [
            (method, path)
            for method, path, _ in self.fake.calls
            if path.endswith("phoneScreenshots")
        ]
        self.assertEqual(
            [
                (method, f"/edit/listings/{locale}/phoneScreenshots")
                for locale in PLAY_LOCALES.values()
                for method in ["DELETE"] + ["POST"] * 5
            ],
            image_calls,
        )

    def test_missing_each_of_twenty_files_never_opens_sdk(self):
        for name in play_screenshots.expected_files():
            path = self.directory / name
            saved = path.read_bytes()
            path.unlink()
            with self.subTest(name=name), patch.object(
                play_screenshots, "sdk"
            ) as client:
                with self.assertRaisesRegex(DeliveryError, "No store edit was opened"):
                    play_screenshots.publish(self.directory)
                client.assert_not_called()
            path.write_bytes(saved)

    def test_corrupt_non_jpeg_and_wrong_size_fail_before_sdk(self):
        name = play_screenshots.expected_files()[0]
        covers = play_screenshots.CONFIG.parent.parent / "tools/fixture-api/covers"
        for data in [
            b"corrupt",
            b"\x89PNG\r\n\x1a\n",
            next(covers.glob("*.jpg")).read_bytes(),  # Real JPEG, at most 512x512.
            self.data[:-10],
            b"\xff\xd8\xff\xd9",  # No frame dimensions.
        ]:
            (self.directory / name).write_bytes(data)
            with self.subTest(size=len(data)), patch.object(
                play_screenshots, "sdk"
            ) as client:
                with self.assertRaises(DeliveryError):
                    play_screenshots.publish(self.directory)
                client.assert_not_called()
        (self.directory / name).write_bytes(self.data)

    def test_extra_files_or_directories_fail_before_sdk(self):
        for name in ["extra.jpg", "fr-FR/extra.jpg", "ar/notes.txt", "en-US/old.png"]:
            path = self.directory / name
            path.write_bytes(self.data)
            with self.subTest(name=name), patch.object(play_screenshots, "sdk") as client:
                with self.assertRaises(DeliveryError):
                    play_screenshots.publish(self.directory)
                client.assert_not_called()
            path.unlink()
        for name in ["de-DE", "fr-FR/nested"]:
            path = self.directory / name
            path.mkdir()
            with self.subTest(name=name), patch.object(play_screenshots, "sdk") as client:
                with self.assertRaises(DeliveryError):
                    play_screenshots.publish(self.directory)
                client.assert_not_called()
            path.rmdir()

    def test_committed_screenshots_validate_without_sdk(self):
        with patch.object(play_screenshots, "sdk") as client:
            play_screenshots.validate(play_screenshots.SCREENSHOTS)
            client.assert_not_called()

    def test_cli_keeps_play_api_error_details(self):
        self.fake.fail = ("POST", "/edit/listings/ar/phoneScreenshots")
        with (
            patch.object(sys, "argv", ["play_screenshots.py", "--publish"]),
            patch.object(play_screenshots, "sdk", return_value=self.service),
            patch("sys.stderr", new_callable=io.StringIO) as stderr,
        ):
            self.assertEqual(1, play_screenshots.main())
        self.assertIn("HTTP 403: permission denied", stderr.getvalue())

    def test_failed_delete_upload_or_commit_discards_without_publishing_partial_set(
        self,
    ):
        for failure in [
            ("DELETE", "/edit/listings/ar/phoneScreenshots"),
            ("POST", "/edit/listings/ar/phoneScreenshots"),
            ("POST", "/edit:commit"),
        ]:
            original = copy.deepcopy(self.fake.images)
            self.fake.calls.clear()
            self.fake.fail = failure
            with self.subTest(failure=failure), self.assertRaises(HttpError):
                self.publish()
            self.assertEqual(original, self.fake.images)
            self.assertEqual(("DELETE", "/edit", None), self.fake.calls[-1])
            if failure[1] != "/edit:commit":
                self.assertFalse(
                    any(path == "/edit:commit" for _, path, _ in self.fake.calls)
                )


if __name__ == "__main__":
    unittest.main()
