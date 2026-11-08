"""Validate localized strings and plurals against the French fallback resources."""

import re
import sys
import xml.etree.ElementTree as ET
from collections import Counter
from pathlib import Path

REQUIRED_PLURALS = {
    "fr": {"one", "many", "other"},
    "en": {"one", "other"},
    "es": {"one", "many", "other"},
    "ar": {"zero", "one", "two", "few", "many", "other"},
}
SPECIFIER = re.compile(r"%(\d+\$)?[sd%]")


def placeholders(element):
    return Counter(match.group() for match in SPECIFIER.finditer("".join(element.itertext())))


def check(res_dirs: list[Path]) -> list[str]:
    problems = []
    for directory in res_dirs:
        default_path = directory / "values/strings.xml"
        if not default_path.is_file():
            problems.append(f"{default_path}: missing default strings.xml")
            continue
        paths = [default_path, *sorted(directory.glob("values-*/strings.xml"))]
        resources = {}
        for path in paths:
            try:
                resources[path] = {
                    (element.tag, element.attrib["name"]): element
                    for element in ET.parse(path).getroot()
                    if element.tag in {"string", "plurals"}
                }
            except (ET.ParseError, KeyError) as error:
                problems.append(f"{path}: invalid resources: {error}")
        if default_path not in resources:
            continue
        default = resources[default_path]
        for path, entries in resources.items():
            language = "fr" if path == default_path else path.parent.name.split("-")[1]
            for tag, name in sorted(default.keys() - entries.keys()):
                problems.append(f"{path}: missing {tag} {name}")
            for tag, name in sorted(entries.keys() - default.keys()):
                problems.append(f"{path}: extra {tag} {name}")
            for (tag, name), element in entries.items():
                original = default.get((tag, name))
                if original is None:
                    continue
                if tag == "string":
                    if placeholders(element) != placeholders(original):
                        problems.append(f"{path}: {name}: placeholders differ from default")
                    continue
                quantities = {item.attrib.get("quantity") for item in element}
                missing = REQUIRED_PLURALS.get(language, {"other"}) - quantities
                if missing:
                    problems.append(f"{path}: {name}: missing plural categories {', '.join(sorted(missing))}")
                other = original.find("item[@quantity='other']")
                if other is None:
                    continue
                allowed = placeholders(other)
                for item in element:
                    found = placeholders(item)
                    # Only `other` must keep the number; Arabic zero/one/two forms may drop it.
                    exact = item.attrib.get("quantity") == "other"
                    if (found != allowed) if exact else not found <= allowed:
                        problems.append(f"{path}: {name}/{item.attrib.get('quantity')}: unexpected placeholders")
    return problems


if __name__ == "__main__":
    mobile = Path(__file__).resolve().parents[1]
    problems = check([
        mobile / "shared/src/commonMain/composeResources",
        mobile / "composeApp/src/androidMain/res",
    ])
    for problem in problems:
        print(problem)
    sys.exit(bool(problems))
