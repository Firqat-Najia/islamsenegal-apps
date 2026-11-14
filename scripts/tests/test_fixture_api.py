"""Exercise the offline responses and their bundled media without production access."""

import importlib.util
import json
import threading
import unittest
from http.server import ThreadingHTTPServer
from pathlib import Path
from urllib.error import HTTPError
from urllib.request import urlopen

ROOT = Path(__file__).resolve().parents[2] / "tools" / "fixture-api"
spec = importlib.util.spec_from_file_location("fixture_api", ROOT / "server.py")
fixture = importlib.util.module_from_spec(spec)
spec.loader.exec_module(fixture)


class FixtureApiTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.server = ThreadingHTTPServer(("127.0.0.1", 0), fixture.Handler)
        cls.thread = threading.Thread(target=cls.server.serve_forever, daemon=True)
        cls.thread.start()
        cls.base = f"http://127.0.0.1:{cls.server.server_port}"

    @classmethod
    def tearDownClass(cls):
        cls.server.shutdown()
        cls.server.server_close()
        cls.thread.join()

    def get(self, path):
        with urlopen(self.base + path) as response:
            return json.load(response)

    def test_complete_real_membership_and_scenario_ids(self):
        scenario = self.get("/scenario")
        self.assertEqual(9, len(scenario["playlists"]))
        self.assertEqual(8, len(scenario["latest"]))
        for summary in scenario["playlists"]:
            detail = self.get(f"/api/playlist/{summary['id']}/tracks")
            self.assertEqual(summary["track_count"], len(detail["tracks"]))
            self.assertEqual(summary["title"], detail["title"])
            self.assertEqual(summary["cover_url"], detail["cover_url"])
        player = scenario["player"]
        self.assertEqual(15767, player["id"])
        self.assertEqual("Dr. Mouhammad Ahmad LO", player["author"]["fullname"])
        self.assertGreater(player["duration"], 900_000)
        self.assertTrue(player["description"])
        self.assertEqual(player, self.get(f"/api/track/{player['id']}"))
        self.assertEqual([605, 150], [p["id"] for p in self.get("/api/playlist/tag/1")])
        self.assertEqual([589], [p["id"] for p in self.get("/api/playlist/library?q=HILYATU")])

    def test_all_runtime_media_stays_local_and_all_covers_are_served(self):
        paths = set()

        def check(value):
            if isinstance(value, list):
                for item in value:
                    check(item)
            elif isinstance(value, dict):
                for key, item in value.items():
                    if key in ("cover_url", "image_url", "photo_url", "audio_url", "sd_audio_url") and item:
                        self.assertTrue(item.startswith(fixture.BASE + "/media/"), item)
                        if item.endswith(".jpg"):
                            paths.add(item.removeprefix(fixture.BASE))
                    else:
                        check(item)

        check(self.get("/scenario"))
        for playlist in fixture.PLAYLISTS:
            check(self.get(f"/api/playlist/{playlist['id']}/tracks"))
        for path in paths:
            with urlopen(self.base + path) as response:
                self.assertEqual("image/jpeg", response.headers["Content-Type"])
                self.assertTrue(response.read().startswith(b"\xff\xd8"))
        self.assertLess(sum(p.stat().st_size for p in (ROOT / "covers").glob("*.jpg")), 1_500_000)
        with self.assertRaises(HTTPError) as error:
            urlopen(self.base + "/media/15767.mp3")
        self.assertEqual(404, error.exception.code)

    def test_empty_lists_and_unknown_ids_do_not_fall_back_to_production(self):
        original = fixture.EMPTY
        fixture.EMPTY = True
        try:
            for path in ("/api/playlist/library", "/api/playlist/promoted", "/api/track/latest", "/api/playlist/tag/1"):
                self.assertEqual([], self.get(path))
        finally:
            fixture.EMPTY = original
        self.assertEqual([], self.get("/api/wp-json/wp/v2/posts"))
        for path in ("/api/track/999999", "/api/playlist/999999/tracks", "/media/missing.jpg"):
            with self.assertRaises(HTTPError) as error:
                self.get(path)
            self.assertEqual(404, error.exception.code)


if __name__ == "__main__":
    unittest.main()
