"""Testes de contrato estático do Lote 9: fichas premium e leitor/OSD Cinema Glass (Android e Roku)."""

from pathlib import Path
import unittest
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]


class TestLote9DetailsAndPlayerOsd(unittest.TestCase):
    def test_roku_playerscreen_cinema_glass_osd_and_ids(self):
        text = (ROOT / "roku" / "components" / "screens" / "PlayerScreen.xml").read_text(encoding="utf-8")
        root = ET.fromstring(text)
        ids = {el.attrib["id"] for el in root.iter() if "id" in el.attrib}
        for req_id in (
            "bg",
            "miniFrame",
            "miniBorder",
            "miniLabel",
            "video",
            "osd",
            "osdTitle",
            "osdHint",
            "status",
            "skipGroup",
            "skipBtn",
            "nextCard",
            "nextBar",
            "nextLabel",
            "nextCount",
            "nextBtns",
            "postPlay",
            "postHead",
            "postHero",
            "postTitle",
            "postBtns",
            "postGrid",
            "chGuide",
            "cgName",
            "cgNow",
            "cgPrev",
            "cgNext",
            "menu",
        ):
            self.assertIn(req_id, ids, f"ID em falta em PlayerScreen.xml: {req_id}")
        self.assertIn("0x171922EB", text)
        self.assertIn("0xFFFFFF14", text)
        self.assertIn("0xFFC55AFF", text)
        self.assertIn('itemSize="[176,264]"', text)
        grid = next(el for el in root.iter() if el.get("id") == "postGrid")
        vector = lambda key: tuple(map(int, grid.get(key).strip("[]").split(",")))
        x, y = vector("translation")
        w, h = vector("itemSize")
        dx, _ = vector("itemSpacing")
        cols = int(grid.get("numColumns"))
        self.assertEqual(cols, 5)
        self.assertLessEqual(x + cols * w + (cols - 1) * dx, 1920 - 72)
        self.assertLessEqual(y + h, 1080 - 40)

    def test_roku_detailsscreen_accent_bar(self):
        text = (ROOT / "roku" / "components" / "screens" / "DetailsScreen.xml").read_text(encoding="utf-8")
        ET.fromstring(text)
        self.assertIn('width="4" height="624" color="0xFFC55AFF"', text)

    def test_android_activity_details_theme_safe_accent_bar(self):
        text = (ROOT / "app" / "src" / "main" / "res" / "layout" / "activity_details.xml").read_text(encoding="utf-8")
        root = ET.fromstring(text)
        ids = {el.attrib["{http://schemas.android.com/apk/res/android}id"] for el in root.iter() if "{http://schemas.android.com/apk/res/android}id" in el.attrib}
        for req_id in ("@+id/bg_image", "@+id/title", "@+id/details_accent_bar", "@+id/info", "@+id/btn_play", "@+id/btn_sources"):
            self.assertIn(req_id, ids)
        self.assertIn("@drawable/bg_cinema_glass_accent_bar", text)
        self.assertIn('android:background="?attr/hfBg"', text)
        self.assertIn('android:textColor="?attr/hfText"', text)

    def test_android_activity_player_osd_card_and_ids(self):
        text = (ROOT / "app" / "src" / "main" / "res" / "layout" / "activity_player.xml").read_text(encoding="utf-8")
        root = ET.fromstring(text)
        ids = {el.attrib["{http://schemas.android.com/apk/res/android}id"] for el in root.iter() if "{http://schemas.android.com/apk/res/android}id" in el.attrib}
        for req_id in ("@+id/player_view", "@+id/loading_box", "@+id/top_bar", "@+id/btn_back", "@+id/btn_lock", "@+id/btn_subs", "@+id/btn_audio", "@+id/btn_sources", "@+id/btn_more"):
            self.assertIn(req_id, ids)
        self.assertIn("@drawable/bg_cinema_glass_osd", text)
        self.assertIn("@color/text", text)
        self.assertIn("@color/muted", text)

    def test_player_grid_can_navigate_extra_recommendation(self):
        code = (ROOT / "roku/components/screens/PlayerScreen.brs").read_text(encoding="utf-8")
        self.assertIn("m.postGrid.itemFocused < 5", code)
        self.assertIn("if i <= 6", code)

    def test_new_drawables_valid_xml(self):
        d = ROOT / "app" / "src" / "main" / "res" / "drawable"
        for name in ("bg_cinema_glass_osd.xml", "bg_cinema_glass_accent_bar.xml"):
            p = d / name
            self.assertTrue(p.exists())
            ET.fromstring(p.read_text(encoding="utf-8"))
        self.assertIn("?attr/hfFocus", (d / "bg_cinema_glass_accent_bar.xml").read_text())
        self.assertIn("#EB0F1014", (d / "bg_cinema_glass_osd.xml").read_text())


if __name__ == "__main__":
    unittest.main()
