import re
import unittest
from pathlib import Path

SCRIPTS = Path(__file__).resolve().parents[1]


class RequirementsTest(unittest.TestCase):
    def test_lock_has_the_requested_versions(self):
        # pip checks the lock's own completeness (--require-hashes), but never reads the .in file.
        requested = (SCRIPTS / "requirements-play.in").read_text().split()
        locked = re.findall(r"^(\S+==\S+) \\$", (SCRIPTS / "requirements-play.txt").read_text(), re.M)
        self.assertTrue(requested)
        self.assertEqual(set(requested) - set(locked), set(), "compile the lock again (scripts/README.md)")


if __name__ == "__main__":
    unittest.main()
