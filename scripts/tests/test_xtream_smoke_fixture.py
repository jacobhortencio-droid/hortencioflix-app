"""Exercise the exact local HTTP fixture used by the emulator scenario, without an emulator."""
from concurrent.futures import ThreadPoolExecutor
import importlib.util
import json
from pathlib import Path
import tempfile
import threading
import unittest
from urllib.error import HTTPError
from urllib.request import Request, urlopen

SCRIPT = Path(__file__).resolve().parents[1] / "android-catalog-smoke.py"
SPEC = importlib.util.spec_from_file_location("android_catalog_smoke", SCRIPT)
assert SPEC and SPEC.loader
SMOKE = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(SMOKE)


class XtreamSmokeFixtureTest(unittest.TestCase):
    def test_account_catalogue_failure_and_playback_paths(self):
        with tempfile.TemporaryDirectory() as temp:
            video = Path(temp) / "fixture.mp4"
            video.write_bytes(b"fixture-video-data")
            reads = []
            with SMOKE.serve_fixture(video, xtream_reads=reads) as port:
                origin = f"http://127.0.0.1:{port}"

                def get(account, action):
                    with urlopen(f"{origin}/{account}/player_api.php?username=fixture&password=sample&action={action}", timeout=3) as response:
                        return json.load(response)

                self.assertEqual(get("alpha", "get_series"), [])
                self.assertEqual(get("alpha", "get_vod_streams"), [])
                self.assertEqual(len(get("alpha", "get_series_categories")), 2)
                with self.assertRaises(HTTPError) as failure:
                    get("alpha", "get_series&category_id=32")
                self.assertEqual(failure.exception.code, 503)
                alpha = get("alpha", "get_vod_streams&category_id=31")[0]
                beta = get("beta", "get_vod_streams")[0]
                self.assertEqual(alpha["stream_id"], beta["stream_id"])
                self.assertNotEqual(alpha["name"], beta["name"])
                grouped = get("alpha", "get_series_info&series_id=72")["episodes"]["1"][0]
                flat = get("beta", "get_series_info&series_id=72")["episodes"][0]
                self.assertEqual(grouped["id"], flat["id"])
                self.assertNotEqual(grouped["title"], flat["title"])
                for provider, path in (("alpha", "movie/91"), ("beta", "series/81")):
                    kind, media_id = path.split("/")
                    request = Request(f"{origin}/{provider}/{kind}/fixture/sample/{media_id}.mp4", headers={"Range": "bytes=0-6"})
                    with urlopen(request, timeout=3) as response:
                        self.assertEqual(response.status, 206)
                        self.assertEqual(response.read(), b"fixture")
                self.assertEqual(reads, [("alpha", "movie"), ("beta", "series")])


    def test_delayed_xstream_request_is_really_held_until_released(self):
        delay = {key: threading.Event() for key in ("armed", "started", "release")}
        delay["armed"].set()
        with SMOKE.serve_fixture(None, xtream_delay=delay) as port, ThreadPoolExecutor(max_workers=1) as executor:
            endpoint = f"http://127.0.0.1:{port}/alpha/player_api.php?username=fixture&password=sample&action=get_vod_streams"

            def retrieve():
                with urlopen(endpoint, timeout=4) as response:
                    return json.load(response)

            pending = executor.submit(retrieve)
            try:
                self.assertTrue(delay["started"].wait(timeout=2))
                self.assertFalse(pending.done())
            finally:
                delay["release"].set()
            self.assertEqual(pending.result(timeout=3), [])
