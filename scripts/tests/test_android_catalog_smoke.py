import importlib.util
from pathlib import Path
import unittest
from tempfile import TemporaryDirectory
from unittest.mock import Mock, patch
from urllib.request import Request, urlopen

spec = importlib.util.spec_from_file_location(
    "android_catalog_smoke", Path(__file__).resolve().parents[1] / "android-catalog-smoke.py"
)
smoke = importlib.util.module_from_spec(spec)
spec.loader.exec_module(smoke)


class AndroidCatalogSmokeTests(unittest.TestCase):
    def phone(self, *results):
        device = smoke.MobileEmulator.__new__(smoke.MobileEmulator)
        device.shell = Mock(side_effect=results)
        return device

    def test_immersive_confirmation_is_removed_if_originally_absent(self):
        phone = self.phone("null\n", "", "confirmed\n", "")
        with phone.temporary_immersive_confirmation():
            self.assertEqual(phone.shell.call_count, 3)
        phone.shell.assert_called_with("settings delete secure immersive_mode_confirmations")

    def test_immersive_confirmation_is_restored_when_playback_fails(self):
        phone = self.phone("prior value\n", "", "confirmed\n", "")
        with self.assertRaisesRegex(RuntimeError, "playback failed"):
            with phone.temporary_immersive_confirmation():
                raise RuntimeError("playback failed")
        phone.shell.assert_called_with("settings put secure immersive_mode_confirmations 'prior value'")

    def test_immersive_confirmation_requires_successful_readback(self):
        phone = self.phone("null\n", "", "null\n", "")
        with self.assertRaisesRegex(RuntimeError, "unobstructed playback"):
            with phone.temporary_immersive_confirmation():
                self.fail("scenario must not run with unverified settings")
        phone.shell.assert_called_with("settings delete secure immersive_mode_confirmations")

    def test_aborts_on_anr_and_preserves_ui_evidence(self):
        phone = self.phone("")
        phone.adb = Mock(return_value=b'<hierarchy><node resource-id="android:id/aerr_close"/></hierarchy>')
        phone.save_ui_failure = Mock()
        with TemporaryDirectory() as output:
            phone.output = Path(output)
            with self.assertRaisesRegex(RuntimeError, "Android displayed an ANR"):
                phone.await_node("btn_play")
            self.assertIn(b"aerr_close", (phone.output / "last-window.xml").read_bytes())
        phone.save_ui_failure.assert_called_once_with()

    def test_live_fixtures_serve_isolated_playlists_and_seekable_media(self):
        with TemporaryDirectory() as output:
            video = Path(output) / "clip"
            video.write_bytes(b"abcdefgh")
            with smoke.serve_fixture(video) as port:
                host = f"http://127.0.0.1:{port}"
                links = {}
                for key in ("a", "b"):
                    with urlopen(host + f"/lists/{key}.m3u", timeout=3) as response:
                        playlist = response.read().decode()
                    rows = playlist.splitlines()
                    self.assertEqual(rows[0], "#EXTM3U")
                    self.assertEqual(len(rows[1::2]), 64)
                    for prefix in ("AO", "PT"):
                        for kind in smoke.LIVE_KINDS:
                            self.assertEqual(playlist.count(f'group-title="{prefix} | {kind}"'), 16)
                    links[key] = set(rows[2::2])
                    self.assertEqual(len(links[key]), 64)
                self.assertFalse(links["a"] & links["b"])
                request = Request(host + "/live/a/AO/0/1", headers={"Range": "bytes=2-4"})
                with urlopen(request, timeout=3) as response:
                    self.assertEqual(response.status, 206)
                    self.assertEqual(response.headers["Content-Range"], "bytes 2-4/8")
                    self.assertEqual(response.read(), b"cde")

    def test_chip_lookup_is_scoped_to_the_types_row(self):
        phone = self.phone("")
        xml = b"""<hierarchy>
          <node resource-id="pkg:id/groups"><node resource-id="pkg:id/row_title" text="Desporto" /></node>
          <node resource-id="pkg:id/types"><node resource-id="pkg:id/row_title" text="Desporto" selected="true" /></node>
        </hierarchy>"""
        phone.adb = Mock(return_value=xml)
        with TemporaryDirectory() as output:
            phone.output = Path(output)
            node = phone.await_node("row_title", "Desporto", container="types")
        self.assertEqual(node.get("selected"), "true")

    def test_live_back_requires_iptv_not_the_home_screen(self):
        phone = Mock()
        phone.foreground.side_effect = lambda name: name == "PlayerActivity" and not phone.shell.called
        with self.assertRaisesRegex(RuntimeError, "did not return playback"):
            smoke.leave_live_player(phone)
        phone.shell.assert_called_once_with("input keyevent KEYCODE_BACK")

    def test_live_back_accepts_confirmed_iptv_foreground(self):
        phone = Mock()
        phone.foreground.side_effect = lambda name: name == ("IptvActivity" if phone.shell.called else "PlayerActivity")
        smoke.leave_live_player(phone)
        phone.shell.assert_called_once_with("input keyevent KEYCODE_BACK")
        phone.await_node.assert_not_called()

    def test_frame_detector_still_rejects_a_dimmed_or_black_frame(self):
        for color, expected in (((41, 238, 58), True), ((28, 113, 29), False), ((0, 0, 0), False)):
            with self.subTest(color=color):
                decoded = Mock(stdout=bytes(color) * (80 * 80))
                with patch.object(smoke.subprocess, "run", return_value=decoded):
                    self.assertEqual(smoke.rendered_fixture(b"screenshot"), expected)
