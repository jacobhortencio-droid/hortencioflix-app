"""Static integration checks; no claim of Roku runtime execution."""
from pathlib import Path
import unittest
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
class CinemaGlassIntegration(unittest.TestCase):
    def test_theme_resources(self):
        res = ROOT / "app/src/main/res"
        for name in ("bg_cinema_glass_card", "bg_cinema_glass_pill", "bg_cinema_glass_hero", "bg_cinema_glass_hero_tv"):
            p = res / "drawable" / (name + ".xml")
            ET.parse(p)
            self.assertIn("?attr/hf", p.read_text())
        for name in ("item_hero", "item_tv_spotlight", "item_episode", "item_source", "bottom_nav", "item_home_notice"):
            ET.parse(res / "layout" / (name + ".xml"))
    def test_source_context(self):
        for name, guard in (("SearchScreen", "searchContextValid"), ("ExploreScreen", "exploreContextValid")):
            code = (ROOT / "roku/components/screens" / (name + ".brs")).read_text()
            self.assertIn(guard, code)
            self.assertIn("currentProfileId()", code)
            self.assertIn("isSameNode", code)
    def test_snapshot_contract(self):
        task = (ROOT / "roku/components/utils/AddonTask.brs").read_text()
        screen = (ROOT / "roku/components/screens/ExploreScreen.brs").read_text()
        for token in ("d.Count() <= 600", "snapshotBudget <= 524288", "snapshot.Count() = total", "xtAccountValid(acct)"):
            self.assertIn(token, task)
        self.assertIn("xtSnapshotAge <= 180", screen)
        self.assertIn("m.xtSnapshot = invalid", screen)
        self.assertNotIn("m.global.xtCatalogCache", task)
        self.assertIn("resolveXtreamVodStream", task)
