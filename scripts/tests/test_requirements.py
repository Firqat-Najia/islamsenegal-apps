import re
import unittest
from pathlib import Path

SCRIPTS = Path(__file__).resolve().parents[1]


def parse_requirements(text: str) -> list[str]:
    requirements = []
    for raw in text.splitlines():
        line = re.sub(r"(?:^|\s)#.*$", "", raw).strip()
        if not line or line.startswith("-"):
            continue
        requirements.append(line)
    return requirements


class RequirementsTest(unittest.TestCase):
    def test_lock_has_the_requested_versions(self):
        # pip checks the lock's own completeness (--require-hashes), but never reads the .in file.
        requested = parse_requirements((SCRIPTS / "requirements-play.in").read_text())
        locked = re.findall(r"^(\S+==\S+) \\$", (SCRIPTS / "requirements-play.txt").read_text(), re.M)
        self.assertTrue(requested)
        self.assertEqual(set(requested) - set(locked), set(), "compile the lock again (scripts/README.md)")

    def test_parse_requirements_skips_comments_and_options(self):
        sample = "\n# top comment\n  # indented comment\n--index-url https://pypi.org/simple\n-r base.in\ngoogle-api-python-client==2.202.0  # play sdk\n\n"
        self.assertEqual(parse_requirements(sample), ["google-api-python-client==2.202.0"])


if __name__ == "__main__":
    unittest.main()
