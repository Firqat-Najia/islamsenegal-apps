"""Offline frozen production catalogue. Run `make fixture-api` from apps/mobile."""

import json
import os
import re
import sys
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import parse_qs, urlparse

PORT = int(os.environ.get("FIXTURE_PORT", "18764"))
BASE = f"http://127.0.0.1:{PORT}"
EMPTY = os.environ.get("FIXTURE_EMPTY") == "1"
ROOT = Path(__file__).parent


def localize(value):
    """Keep all requests on the fixture host, including accidental audio requests."""
    if isinstance(value, list):
        return [localize(item) for item in value]
    if isinstance(value, dict):
        return {
            key: (f"{BASE}/media/{value['id']}.mp3" if key in ("audio_url", "sd_audio_url") else localize(item))
            for key, item in value.items()
        }
    if isinstance(value, str) and value.startswith("/media/"):
        return BASE + value
    return value


SNAPSHOT = localize(json.loads((ROOT / "snapshot.json").read_text()))
PLAYLISTS = SNAPSHOT["playlists"]
DETAILS = SNAPSHOT["details"]
TRACKS = {track["id"]: track for detail in DETAILS.values() for track in detail["tracks"]}
TRACKS.update({track["id"]: track for track in SNAPSHOT["latest"]})
TRACKS[SNAPSHOT["player"]["id"]] = SNAPSHOT["player"]


class Handler(BaseHTTPRequestHandler):
    def send_body(self, body, content_type):
        self.send_response(200)
        self.send_header("Content-Type", content_type)
        self.send_header("X-IS-TotalPages", "1")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def send_json(self, data):
        self.send_body(json.dumps(data).encode(), "application/json")

    def do_GET(self):
        url = urlparse(self.path)
        path = url.path
        if path == "/scenario":
            return self.send_json({
                "tracks": DETAILS[str(PLAYLISTS[0]["id"])]["tracks"],
                "latest": SNAPSHOT["latest"],
                "player": SNAPSHOT["player"],
                "playlists": PLAYLISTS,
            })
        match = re.fullmatch(r"/media/([a-f0-9]{16}\.jpg)", path)
        if match and (ROOT / "covers" / match[1]).is_file():
            return self.send_body((ROOT / "covers" / match[1]).read_bytes(), "image/jpeg")
        if path.startswith("/media/"):
            return self.send_error(404)
        match = re.fullmatch(r"/api/track/(\d+)", path)
        if match:
            if int(match[1]) in TRACKS:
                return self.send_json(TRACKS[int(match[1])])
            return self.send_error(404)
        if path == "/api/playlist/library":
            q = parse_qs(url.query).get("q", [""])[0].lower()
            return self.send_json([] if EMPTY else [p for p in PLAYLISTS if q in p["title"].lower()])
        if path in ("/api/playlist/promoted", "/api/playlist/tag/1"):
            ids = SNAPSHOT["quran_ids" if path.endswith("/1") else "promoted_ids"]
            return self.send_json([] if EMPTY else [next(p for p in PLAYLISTS if p["id"] == pid) for pid in ids])
        match = re.fullmatch(r"/api/playlist/(\d+)/tracks", path)
        if match:
            if match[1] in DETAILS:
                return self.send_json(DETAILS[match[1]])
            return self.send_error(404)
        if path == "/api/track/latest":
            return self.send_json([] if EMPTY else SNAPSHOT["latest"])
        # Other list endpoints have no frozen content (no network fallback).
        return self.send_json([])

    def log_message(self, fmt, *args):
        sys.stderr.write(fmt % args + "\n")


if __name__ == "__main__":
    print(f"Fixture API on {BASE}/api/", flush=True)
    ThreadingHTTPServer(("127.0.0.1", PORT), Handler).serve_forever()
