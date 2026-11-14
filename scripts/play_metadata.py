"""Shared Play locale mapping and text validation; no store access."""

from release_identity import DeliveryError

# App resource language -> Play listing/release-note locale.
PLAY_LOCALES = {"fr": "fr-FR", "en": "en-US", "ar": "ar", "es": "es-ES"}
LISTING_FIELDS = {
    "title": ("title.txt", 30),
    "shortDescription": ("short_description.txt", 80),
    "fullDescription": ("full_description.txt", 4000),
}


def read_text(path, limit, *, trim_newline=False):
    if not path.is_file():
        raise DeliveryError(f"Missing Play text file: {path}")
    text = path.read_text(encoding="utf-8")
    if trim_newline:
        text = text.rstrip("\r\n")
    if not text.strip() or len(text) > limit:
        raise DeliveryError(
            f"{path}: expected 1–{limit} characters of nonblank text; got {len(text)}."
        )
    return text


def load_listings(directory):
    return {
        locale: {
            field: read_text(directory / locale / filename, limit, trim_newline=True)
            for field, (filename, limit) in LISTING_FIELDS.items()
        }
        for locale in PLAY_LOCALES.values()
    }


def load_notes(directory):
    expected = {f"whatsnew-{locale}" for locale in PLAY_LOCALES.values()}
    unexpected = {path.name for path in directory.glob("whatsnew-*")} - expected
    if unexpected:
        raise DeliveryError(
            f"Unsupported Play release-note files: {', '.join(sorted(unexpected))}"
        )
    return [
        {"language": locale, "text": read_text(directory / f"whatsnew-{locale}", 500)}
        for locale in PLAY_LOCALES.values()
    ]
