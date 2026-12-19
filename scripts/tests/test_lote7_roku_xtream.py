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
        for kind in ("xtvodcats", "xtseriescats", "xtvod", "xtseries", "xtseriesinfo"):
            self.assertIn(f'kind = "{kind}"', task)
        self.assertIn("function loadXtreamVodCategories(", task)
        self.assertIn("function loadXtreamVodList(", task)
        self.assertIn("function loadXtreamSeriesInfo(", task)
        # Emits scoped opaque IDs
        self.assertIn('"xtv:" + acctKey + ":"', task)
        self.assertIn('"xts:" + acctKey + ":"', task)
        self.assertIn('"xte:" + acctKey + ":"', task)

    def test_cinema_glass_contract_matches_brand_tokens(self):
        md = CONTRACT_MD.read_text(encoding="utf-8")
        for token in ("#0F1014", "#171922", "#FFC55A", "#F4F5F7", "#9CA3B8"):
            self.assertIn(token, md)
        for plat in ("Android Mobile", "Android TV", "Roku"):
            self.assertIn(plat, md)


if __name__ == "__main__":
    unittest.main()
