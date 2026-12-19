"""Static regression gates for TCL runtime failure and Xtream diagnostics."""
import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ROKU = ROOT / "roku"


class TclRuntimeRegression(unittest.TestCase):
    def test_clear_nav_no_unsupported_filesystem_access(self):
        source = (ROKU / "components/MainScene.brs").read_text(encoding="utf-8")
        body = re.search(r"(?ims)^sub clearNav\(\)\s*\n(.*?)^end sub\b", source).group(1)
        self.assertNotIn('CreateObject("roFileSystem")', body)
        self.assertIn('WriteAsciiFile(navPath(), "")', body)
        self.assertIn("catch e", body)
        self.assertIn("m.restoring = false\n            logEvent", source)

    def test_no_undefined_profile_accessor(self):
        paths = list(ROKU.rglob("*.brs"))
        self.assertTrue(paths)
        for path in paths:
            self.assertNotRegex(path.read_text(encoding="utf-8"),
                                r"(?i)\bactiveProfile\s*\(")

    def test_catalog_diagnostics_and_cache_contract(self):
        task = (ROKU / "components/utils/AddonTask.brs").read_text(encoding="utf-8")
        helper = task.split("function xtFetchJson(", 1)[1].split("end function", 1)[0]
        for code in ("XT-NET", "XT-AUTH", "XT-RATE", "XT-SERVER", "XT-HTTP",
                     "XT-BODY", "XT-HTML", "XT-JSON", "XT-SHAPE"):
            self.assertIn(code, helper)
        self.assertNotIn("logEvent(", helper)
        self.assertNotIn("print ", helper)
        self.assertNotIn("error: response.body", helper)
        for limit in ("d.Count() <= 600", "snapshotBudget <= 524288", "snapshot.Count() = total"):
            self.assertIn(limit, task)
        for name in ("HomeScreen", "ExploreScreen", "SearchScreen", "DetailsScreen"):
            source = (ROKU / "components/screens" / (name + ".brs")).read_text(encoding="utf-8")
            self.assertIn("xtCatalogDiagnostic(res)", source)
        self.assertIn("m.curCat = -1", (ROKU / "components/screens/ExploreScreen.brs").read_text())


if __name__ == "__main__":
    unittest.main()
