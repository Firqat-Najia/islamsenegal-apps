import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from check_strings import check  # noqa: E402


class StringChecks(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.root = Path(temporary.name)

    def resource(self, folder, body):
        target = self.root / folder / "strings.xml"
        target.parent.mkdir(exist_ok=True)
        target.write_text(f"<resources>{body}</resources>", encoding="utf-8")

    def plural(self, forms):
        return '<plurals name="count">' + ''.join(
            f'<item quantity="{quantity}">{text}</item>'
            for quantity, text in forms.items()
        ) + '</plurals>'

    def test_consistent_languages_pass(self):
        for folder in ["values", "values-en"]:
            self.resource(folder, '<string name="a">Text %1$s %%</string>')
        self.assertEqual([], check([self.root]))

    def test_missing_and_extra_keys_reported(self):
        self.resource("values", '<string name="a">A</string>')
        self.resource("values-en", '<string name="z">Z</string>')
        problems = check([self.root])
        self.assertEqual(2, len(problems))
        self.assertTrue(any("values-en" in p and "missing" in p and "a" in p for p in problems))
        self.assertTrue(any("values-en" in p and "extra" in p and "z" in p for p in problems))

    def test_placeholder_mismatch_reported(self):
        self.resource("values", '<string name="by_author">Par %1$s</string>')
        self.resource("values-es", '<string name="by_author">Por</string>')
        problems = check([self.root])
        self.assertEqual(1, len(problems))
        self.assertIn("by_author", problems[0])

    def test_plural_item_may_omit_but_not_add_placeholder(self):
        self.resource("values", self.plural(dict.fromkeys(["one", "many", "other"], "%1$s pistes")))
        forms = dict.fromkeys(["zero", "one", "two", "few", "many", "other"], "%1$s مسارات")
        forms["one"] = "مسار واحد"
        self.resource("values-ar", self.plural(forms))
        self.assertEqual([], check([self.root]))
        forms["few"] = "%2$s"
        self.resource("values-ar", self.plural(forms))
        problems = check([self.root])
        self.assertEqual(1, len(problems))
        self.assertIn("few", problems[0])

    def test_plural_other_must_keep_placeholders(self):
        self.resource("values", self.plural(dict.fromkeys(["one", "many", "other"], "%1$s pistes")))
        self.resource("values-en", self.plural({"one": "%1$s track", "other": "tracks"}))
        problems = check([self.root])
        self.assertEqual(1, len(problems))
        self.assertIn("other", problems[0])

    def test_arabic_plural_needs_six_categories(self):
        self.resource("values", self.plural(dict.fromkeys(["one", "many", "other"], "%1$s pistes")))
        self.resource("values-ar", self.plural(dict.fromkeys(["one", "other"], "%1$s مسارات")))
        problems = check([self.root])
        self.assertEqual(1, len(problems))
        for category in ["zero", "two", "few", "many"]:
            self.assertIn(category, problems[0])

    def test_store_links_must_be_the_live_listings(self):
        good = "https://play.google.com/store/apps/details?id=com.islam.senegal"
        bad = "https://apps.apple.com/app/islam-senegal/id6478439498"
        for folder in ["values", "values-en"]:
            self.resource(folder, f'<string name="share">Android: {good}\\niOS: {bad}</string>')
        problems = check([self.root])
        self.assertEqual(2, len(problems))
        self.assertTrue(all("unknown store link " + bad in problem for problem in problems))

    def test_real_resources_pass(self):
        mobile = Path(__file__).resolve().parents[2]
        self.assertEqual([], check([
            mobile / "shared/src/commonMain/composeResources",
            mobile / "androidApp/src/main/res",
        ]))
