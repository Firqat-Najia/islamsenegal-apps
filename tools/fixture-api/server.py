"""Offline frozen production catalogue. Run `make fixture-api` from the repository root."""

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

# Written fatawa: frozen from the public export, plus one sub-theme so the theme screen shows chips.
FATAWAS = json.loads((ROOT / "fatawas.json").read_text())
THEMES = {theme["slug"]: theme for theme in FATAWAS["themes"]}
QUESTIONS = sorted(FATAWAS["questions"], key=lambda q: (q["publishedAt"] or "", q["id"]), reverse=True)
PAGE_SIZE = 20


def theme_ref(slug):
    return {"name": THEMES[slug]["name"], "slug": slug}


def summary(question):
    return {"id": question["id"], "title": question["title"], "theme": theme_ref(question["theme"])}


def branch(slug):
    """A theme's slug and its children's, as the backend's "Toutes" does."""
    return {slug} | {t["slug"] for t in FATAWAS["themes"] if t["parent"] == slug}


def theme_card(slug, slugs):
    count = sum(q["theme"] in slugs for q in QUESTIONS)
    return {**theme_ref(slug), "iconUrl": None, "questionsCount": count}


class Handler(BaseHTTPRequestHandler):
    def send_body(self, body, content_type, headers=None):
        self.send_response(200)
        self.send_header("Content-Type", content_type)
        for name, value in (headers or {"X-IS-TotalPages": "1"}).items():
            self.send_header(name, value)
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def send_json(self, data, headers=None):
        self.send_body(json.dumps(data).encode(), "application/json", headers)

    def send_page(self, questions, url):
        page = max(1, int(parse_qs(url.query).get("page", ["1"])[0]))
        items = [summary(q) for q in questions[(page - 1) * PAGE_SIZE : page * PAGE_SIZE]]
        pages = -(-len(questions) // PAGE_SIZE)
        self.send_json(items, {"X-IS-Total": str(len(questions)), "X-IS-ItemPerPage": str(PAGE_SIZE), "X-IS-TotalPages": str(pages)})

    def written_fatawa(self, url):
        path = url.path
        if path == "/api/fatawas/home":
            roots = [theme_card(t["slug"], branch(t["slug"])) for t in FATAWAS["themes"] if t["parent"] is None]
            return self.send_json({"themes": [] if EMPTY else roots, "recentQuestions": [] if EMPTY else [summary(q) for q in QUESTIONS[:5]]})
        match = re.fullmatch(r"/api/fatawas/themes/([a-z0-9-]+)(/questions)?", path)
        if match:
            slug = match[1]
            if slug not in THEMES:
                return self.send_error(404)
            if match[2]:
                return self.send_page([q for q in QUESTIONS if q["theme"] in branch(slug)], url)
            children = [theme_card(t["slug"], {t["slug"]}) for t in FATAWAS["themes"] if t["parent"] == slug]
            return self.send_json({"theme": theme_card(slug, branch(slug)), "childThemes": children})
        if path == "/api/fatawas/search":
            term = parse_qs(url.query).get("q", [""])[0].strip().lower()
            found = [] if len(term) < 2 else [
                q for q in QUESTIONS
                if term in q["title"].lower() or term in q["question"].lower() or term in THEMES[q["theme"]]["name"].lower()
            ]
            return self.send_page(found, url)
        match = re.fullmatch(r"/api/fatawas/questions/(\d+)", path)
        if match:
            question = next((q for q in QUESTIONS if q["id"] == int(match[1])), None)
            if question is None:
                return self.send_error(404)
            related = [summary(q) for q in QUESTIONS if q["theme"] == question["theme"] and q["id"] != question["id"]][:5]
            fields = {key: question[key] for key in ("id", "title", "question", "answer", "reference")}
            return self.send_json({**fields, "theme": theme_ref(question["theme"]), "related": related})
        return self.send_error(404)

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
        if path.startswith("/api/fatawas/"):
            return self.written_fatawa(url)
        if path == "/api/track/latest":
            return self.send_json([] if EMPTY else SNAPSHOT["latest"])
        # Other list endpoints have no frozen content (no network fallback).
        return self.send_json([])

    def log_message(self, fmt, *args):
        sys.stderr.write(fmt % args + "\n")


if __name__ == "__main__":
    print(f"Fixture API on {BASE}/api/", flush=True)
    ThreadingHTTPServer(("127.0.0.1", PORT), Handler).serve_forever()
