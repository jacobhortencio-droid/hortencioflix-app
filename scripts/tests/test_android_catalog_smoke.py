import importlib.util
from pathlib import Path
import unittest
from tempfile import TemporaryDirectory
from unittest.mock import Mock, patch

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

    def test_frame_detector_still_rejects_a_dimmed_or_black_frame(self):
        for color, expected in (((41, 238, 58), True), ((28, 113, 29), False), ((0, 0, 0), False)):
            with self.subTest(color=color):
                decoded = Mock(stdout=bytes(color) * (80 * 80))
                with patch.object(smoke.subprocess, "run", return_value=decoded):
                    self.assertEqual(smoke.rendered_fixture(b"screenshot"), expected)
