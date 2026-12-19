import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
CONFIG_BRS = ROOT / "roku" / "components" / "utils" / "Config.brs"
ADDON_TASK_BRS = ROOT / "roku" / "components" / "utils" / "AddonTask.brs"
CONTRACT_MD = ROOT / "docs" / "CINEMA_GLASS_CONTRACT.md"


class TestLote7RokuXtreamAndCinemaGlass(unittest.TestCase):
    def test_roku_exclusive_source_and_xtream_account_helpers(self):
        cfg = CONFIG_BRS.read_text(encoding="utf-8")
        self.assertIn("function getActiveSourceKey()", cfg)
        self.assertIn("sub setActiveSourceKey(", cfg)
        self.assertIn("function getXtreamAccounts()", cfg)
        self.assertIn('pkey("activeSource")', cfg)
        # Keys must be SHA-256 digest based (no raw password inside key)
        self.assertIn("roEVPDigest", cfg)

    def test_addon_task_dispatches_native_xtream_vod_actions(self):
        task = ADDON_TASK_BRS.read_text(encoding="utf-8")
        for kind in ("xtvodcats", "xtseriescats", "xtvod", "xtseries", "xtseriesinfo", "xtstream"):
            self.assertIn(f'kind = "{kind}"', task)
        self.assertIn("function loadXtreamVodCategories(", task)
        self.assertIn("function loadXtreamVodList(", task)
        self.assertIn("function loadXtreamSeriesInfo(", task)
        # Emits scoped opaque IDs
        self.assertIn('"xtv:" + acctKey + ":"', task)
        self.assertIn('"xts:" + acctKey + ":"', task)
        self.assertIn('"xte:" + acctKey + ":"', task)

    def test_account_contract_and_credential_free_catalogue_structure(self):
        cfg = CONFIG_BRS.read_text(encoding="utf-8")
        task = ADDON_TASK_BRS.read_text(encoding="utf-8")
        self.assertIn('scheme + "://" + host + ":" + port.ToStr() + path + "|" + user', cfg)
        self.assertIn('cfgRead(pkey("activeSource"), "")', cfg)
        self.assertIn("if isKidProfile() then return out", cfg)
        engine = task[task.index("function xtNumericId("):]
        self.assertNotIn("urlEnc(", engine)
        self.assertIn("xtNumericId(c.category_id)", engine)
        self.assertIn("xtNumericId(e.id)", engine)
        self.assertIn('if p[1] <> sOr(acct.key)', engine)
        self.assertNotIn("streamUrl:", engine[engine.index("function loadXtreamVodList("):])
        self.assertNotIn("filtered = []", engine)

    def test_cinema_glass_contract_matches_brand_tokens(self):
        md = CONTRACT_MD.read_text(encoding="utf-8")
        for token in ("#0F1014", "#171922", "#FFC55A", "#F4F5F7", "#9CA3B8"):
            self.assertIn(token, md)
        for plat in ("Android Mobile", "Android TV", "Roku"):
            self.assertIn(plat, md)



    def test_homescreen_wires_exclusive_source_switcher_and_cinema_glass(self):
        hs = (ROOT / "roku" / "components" / "screens" / "HomeScreen.brs").read_text(encoding="utf-8")
        self.assertIn("applyCinemaGlassHome()", hs)
        self.assertIn("openSourceSwitcher()", hs)
        self.assertIn("onXtHomeLoaded", hs)
        self.assertIn("findActiveXtreamAccount()", hs)
        self.assertIn("0x0F1014FF", hs)
        self.assertIn("0xFFC55AFF", hs)



    def test_lote7_2_home_strict_isolation_and_details_xtstream(self):
        hs = (ROOT / "roku" / "components" / "screens" / "HomeScreen.brs").read_text(encoding="utf-8")
        self.assertIn("isXtOnly", hs)
        self.assertIn("m.xtSourceMissing", hs)
        self.assertIn("m.xtFailed", hs)
        self.assertIn('if Left(getActiveSourceKey(), 3) = "xt:" then return', hs)
        ds = (ROOT / "roku" / "components" / "screens" / "DetailsScreen.brs").read_text(encoding="utf-8")
        self.assertIn("onXtSeriesInfo", ds)
        self.assertIn("resolveAndPlayXtream", ds)
        self.assertIn('kind: "xtstream"', ds)
        task = ADDON_TASK_BRS.read_text(encoding="utf-8")
        self.assertIn('kind = "xtstream"', task)
        self.assertIn("function resolveXtreamVodStream(", task)
        self.assertIn("res.streamUrl", ds)
        self.assertIn('kind: "vod"', ds)
        self.assertIn("xtAccountForDetails", ds)
        self.assertIn("buildSeasons(validEps)", ds)


if __name__ == "__main__":
    unittest.main()
