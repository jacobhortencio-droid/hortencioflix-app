import hashlib
import json
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
FIXTURE = ROOT / "scripts" / "fixtures" / "media_id_cases.json"
ROKU_SYNC_KT = ROOT / "app" / "src" / "main" / "java" / "com" / "hortencioflix" / "tv" / "data" / "RokuSync.kt"
CONFIG_BRS = ROOT / "roku" / "components" / "utils" / "Config.brs"
SERVER_TASK_BRS = ROOT / "roku" / "components" / "utils" / "ServerTask.brs"


def ref_parse_media_id(raw_input: str) -> dict:
    raw = raw_input.strip()
    if not raw:
        return {"k": "unknown", "raw": ""}
    low = raw.lower()
    if low.startswith("iptv:"):
        hv = raw[5:].strip().lower()
        if hv and len(hv) <= 64 and all(c in "0123456789abcdef" for c in hv):
            return {"k": "m3u", "h": hv}
        return {"k": "unknown", "raw": raw}
    if low.startswith(("http://", "https://", "m3u:")):
        u = raw[4:].strip() if low.startswith("m3u:") else raw
        if not u:
            return {"k": "unknown", "raw": raw}
        return {"k": "m3u", "h": hashlib.sha256(u.encode("utf-8")).hexdigest()[:16]}
    if raw.startswith("xtv:"):
        p = raw.split(":")
        if len(p) == 3 and p[1].isdigit() and 1 <= len(p[2]) <= 8 and p[2].isalnum():
            return {"k": "xtream_movie", "id": p[1], "ext": p[2]}
        if len(p) == 4 and len(p[1]) >= 6 and all(c in "0123456789abcdef" for c in p[1].lower()) and p[2].isdigit() and 1 <= len(p[3]) <= 8:
            return {"k": "xtream_movie", "a": p[1].lower(), "id": p[2], "ext": p[3]}
        return {"k": "unknown", "raw": raw}
    if raw.startswith("xts:"):
        p = raw.split(":")
        if len(p) == 2 and p[1].isdigit():
            return {"k": "xtream_series", "id": p[1]}
        if len(p) == 3 and len(p[1]) >= 6 and all(c in "0123456789abcdef" for c in p[1].lower()) and p[2].isdigit():
            return {"k": "xtream_series", "a": p[1].lower(), "id": p[2]}
        return {"k": "unknown", "raw": raw}
    if raw.startswith("xte:"):
        p = raw.split(":")
        if len(p) == 3 and p[1].isdigit() and 1 <= len(p[2]) <= 8 and p[2].isalnum():
            return {"k": "xtream_episode", "id": p[1], "ext": p[2]}
        if len(p) == 4 and len(p[1]) >= 6 and all(c in "0123456789abcdef" for c in p[1].lower()) and p[2].isdigit() and 1 <= len(p[3]) <= 8:
            return {"k": "xtream_episode", "a": p[1].lower(), "id": p[2], "ext": p[3]}
        return {"k": "unknown", "raw": raw}
    p = raw.split(":")
    if len(p) == 3 and p[0] and p[1].isdigit() and p[2].isdigit():
        return {"k": "stremio_episode", "id": p[0], "s": int(p[1]), "e": int(p[2])}
    if ":" not in raw:
        return {"k": "stremio_movie", "id": raw}
    return {"k": "unknown", "raw": raw}


class TestMediaIdContract(unittest.TestCase):
    def test_fixture_behavior_and_no_credential_leakage(self):
        data = json.loads(FIXTURE.read_text(encoding="utf-8"))
        self.assertEqual(data.get("version"), 2)
        for case in data["cases"]:
            parsed = ref_parse_media_id(case["raw"])
            self.assertEqual(parsed["k"], case["kind"], f"Mismatch for {case['raw']}")
            if case.get("v2OpaqueDigest"):
                serialized = json.dumps(parsed)
                self.assertNotIn("://", serialized)
                self.assertNotIn("username=", serialized)
                self.assertNotIn("password=", serialized)
                self.assertEqual(len(parsed["h"]), 16)
            elif case.get("v2") is None:
                self.assertEqual(parsed["k"], "unknown")
            else:
                self.assertEqual(parsed, case["v2"])

    def test_protocol_v2_negotiation_wired_on_both_sides(self):
        roku_sync = ROKU_SYNC_KT.read_text(encoding="utf-8")
        self.assertIn("in 1..2", roku_sync)
        srv = SERVER_TASK_BRS.read_text(encoding="utf-8")
        self.assertIn("v: 2", srv)
        self.assertIn('syncCaps: ["watchedV2"]', srv)
        cfg = CONFIG_BRS.read_text(encoding="utf-8")
        self.assertIn("mediaIdOpaqueDigest", cfg)
        self.assertIn("watchedV2FirstN(existing, 250)", cfg)
        self.assertIn("watchedV2FirstN(arr, 250)", cfg)


if __name__ == "__main__":
    unittest.main()
