import json
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
FIXTURE = ROOT / "scripts" / "fixtures" / "media_id_cases.json"
MEDIA_ID_KT = ROOT / "app" / "src" / "main" / "java" / "com" / "hortencioflix" / "tv" / "data" / "MediaId.kt"
CONFIG_BRS = ROOT / "roku" / "components" / "utils" / "Config.brs"
SERVER_TASK_BRS = ROOT / "roku" / "components" / "utils" / "ServerTask.brs"


class TestMediaIdContract(unittest.TestCase):
    def test_fixture_schema_and_kinds(self):
        data = json.loads(FIXTURE.read_text(encoding="utf-8"))
        self.assertEqual(data.get("version"), 1)
        cases = data.get("cases", [])
        self.assertGreaterEqual(len(cases), 8)
        expected_kinds = {
            "stremio_movie",
            "stremio_episode",
            "xtream_movie",
            "xtream_series",
            "xtream_episode",
            "m3u",
            "unknown",
        }
        seen_kinds = {c["kind"] for c in cases}
        self.assertEqual(expected_kinds, seen_kinds)

    def test_kotlin_and_brightscript_declare_all_kinds(self):
        kt = MEDIA_ID_KT.read_text(encoding="utf-8")
        brs = CONFIG_BRS.read_text(encoding="utf-8")
        srv = SERVER_TASK_BRS.read_text(encoding="utf-8")
        for kind in ("stremio_movie", "stremio_episode", "xtream_movie", "xtream_series", "xtream_episode", "m3u"):
            self.assertIn(f'"{kind}"', kt)
            self.assertIn(f'"{kind}"', brs)
        self.assertIn('syncCaps: ["watchedV2"]', srv)
        self.assertIn("watchedV2: getWatchedV2()", srv)
        self.assertIn("setWatchedV2(d.watchedV2)", srv)


if __name__ == "__main__":
    unittest.main()
