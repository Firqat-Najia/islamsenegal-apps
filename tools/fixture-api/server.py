"""Fixture API for screenshots: serves the playlist and Home endpoints with stable data and generated covers.

Run `make fixture-api` from apps/mobile; docs/content/apps/mobile-screenshots.md has the full recipe.
Set FIXTURE_EMPTY=1 to serve empty lists for the empty states.
"""

import json
import os
import re
import struct
import sys
import zlib
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlparse

PORT = int(os.environ.get("FIXTURE_PORT", "18764"))
BASE = f"http://127.0.0.1:{PORT}"
EMPTY = os.environ.get("FIXTURE_EMPTY") == "1"

COVER_COLOURS = {
    "cover1.png": ((46, 94, 78), (163, 196, 152)),
    "cover2.png": ((120, 72, 40), (232, 190, 120)),
    "cover3.png": ((40, 60, 110), (140, 170, 220)),
    "cover4.png": ((90, 40, 90), (210, 150, 200)),
}


def cover_png(top, bottom, size=512):
    """A vertical two-colour gradient, enough to tell covers apart and to exercise the blurred header."""
    rows = []
    for y in range(size):
        t = y / (size - 1)
        pixel = bytes(round(a + (b - a) * t) for a, b in zip(top, bottom))
        rows.append(b"\x00" + pixel * size)

    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))

    header = struct.pack(">IIBBBBB", size, size, 8, 2, 0, 0, 0)
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header) + chunk(b"IDAT", zlib.compress(b"".join(rows))) + chunk(b"IEND", b"")


COVERS = {name: cover_png(*colours) for name, colours in COVER_COLOURS.items()}


def track(i, title, image=None, duration=1_800_000):
    return {
        "id": i,
        "title": title,
        "audio_url": f"{BASE}/media/{i}.mp3",
        "image_url": f"{BASE}/media/{image}" if image else None,
        "duration": duration,
        "author": {"id": 1, "fullname": "Oustaz Fixture"},
    }


# id, title, cover, track count, total duration (ms), promoted on Home
PLAYLISTS = [
    (1, "Tafsir de la sourate Al-Baqara", "cover1.png", 42, 151_200_000, True),
    (2, "Sermons du vendredi", "cover2.png", 18, 32_400_000, True),
    (3, "Commentaire complet du Kitab at-Tawhid en wolof, séances du dimanche", None, 27, None, True),
    (4, "Fiqh des ablutions", "cover3.png", 6, 7_200_000, False),
    (5, "Récitations du mois de Ramadan", "cover4.png", 30, 54_000_000, False),
    (6, "Questions-réponses", None, 1, 900_000, False),
]

TRACKS = [
    track(101, "Introduction et méthode du tafsir", "cover1.png", 2_400_000),
    track(102, "Versets 1 à 5 : la guidance", "cover1.png", 2_700_000),
    track(103, "Versets 6 à 20 : les attitudes face au message, une très longue séance"),
    track(104, "Versets 21 à 29", "cover2.png"),
    track(105, "Versets 30 à 39 : Adam", "cover1.png"),
]

DESCRIPTION = (
    "Cette série reprend le tafsir de la sourate Al-Baqara verset par verset, avec le contexte de révélation, "
    "les règles qui en découlent et des rappels pratiques.\n\n"
    "Les séances ont été enregistrées chaque dimanche après la prière du Maghrib."
)


def card(playlist):
    pid, title, cover, count, duration, _ = playlist
    return {
        "id": pid,
        "title": title,
        "cover_url": f"{BASE}/media/{cover}" if cover else None,
        "track_count": count,
        "duration_ms": duration,
    }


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
        if path.startswith("/media/") and os.path.basename(path) in COVERS:
            return self.send_body(COVERS[os.path.basename(path)], "image/png")
        if path == "/api/playlist/library":
            q = parse_qs(url.query).get("q", [""])[0].lower()
            return self.send_json([] if EMPTY else [card(p) for p in PLAYLISTS if q in p[1].lower()])
        if path == "/api/playlist/promoted":
            return self.send_json([] if EMPTY else [card(p) for p in PLAYLISTS if p[5]])
        match = re.fullmatch(r"/api/playlist/(\d+)/tracks", path)
        if match:
            playlist = next((p for p in PLAYLISTS if p[0] == int(match.group(1))), None)
            if playlist is None:
                self.send_error(404)
                return
            summary = card(playlist)
            return self.send_json({
                "title": playlist[1],
                "description": None if playlist[0] == 6 else DESCRIPTION,
                "cover_url": summary["cover_url"],
                "track_count": summary["track_count"],
                "duration_ms": summary["duration_ms"],
                "tracks": TRACKS,
            })
        if path == "/api/track/latest":
            return self.send_json([] if EMPTY else TRACKS[:3])
        # Every other list endpoint renders as empty rather than as an error.
        return self.send_json([])

    def log_message(self, fmt, *args):
        sys.stderr.write(fmt % args + "\n")


if __name__ == "__main__":
    print(f"Fixture API on {BASE}/api/", flush=True)
    ThreadingHTTPServer(("127.0.0.1", PORT), Handler).serve_forever()
