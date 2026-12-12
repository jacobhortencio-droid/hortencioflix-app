import hashlib
import json
from pathlib import Path
import subprocess
import tempfile
import unittest
from unittest.mock import call, Mock, patch

from scripts import android_migration as migration
from scripts import release


class MigrationTest(unittest.TestCase):
    def setUp(self):
        self.config = release.read_config(release.DEFAULT_CONFIG)
        self.baseline = release.AndroidVersion(135, '1.9.135')
        self.candidate = self.config.android['stable']
        self.baseline_path = Path('baseline.apk')
        self.candidate_path = Path('candidate.apk')

    def test_rejects_physical_and_non_test_devices_before_mutating(self):
        with self.assertRaisesRegex(release.ReleaseError, 'emulator-NNNN'):
            migration.TestAvd('physical-phone-12', '/sdk/adb')
        avd = migration.TestAvd('emulator-5554', '/sdk/adb')
        avd.adb = Mock(side_effect=(b'1\n', b'0\n'))
        with self.assertRaisesRegex(release.ReleaseError, 'root disponível'):
            avd.prepare()
        self.assertEqual(avd.adb.call_args_list, [call('shell', 'getprop', 'ro.kernel.qemu'),
                                                 call('shell', 'getprop', 'ro.debuggable')])

    def test_rejects_an_emulator_with_the_production_package_already_present(self):
        avd = migration.TestAvd('emulator-5554', '/sdk/adb')
        avd.adb = Mock(side_effect=(b'1\n', b'1\n', b'1\n', b'package:com.hortencioflix.tv\n'))
        with self.assertRaisesRegex(release.ReleaseError, 'já contém'):
            avd.prepare()
        self.assertEqual(avd.adb.call_count, 4)
        self.assertTrue(all(action.args[0] == 'shell' for action in avd.adb.call_args_list))

    def test_requires_both_apks_to_have_the_configured_original_signer(self):
        with patch.object(release, 'verify_apk', side_effect=(self.baseline, self.candidate)) as verify:
            result = migration.verify_pair(self.baseline_path, self.candidate_path, self.config, 'stable', None)
        self.assertEqual(result, (self.baseline, self.candidate))
        self.assertEqual(verify.call_args_list, [call(self.baseline_path, None, self.config.signer_sha256),
                                                 call(self.candidate_path, None, self.config.signer_sha256)])

    def test_blocks_wrong_channel_and_nonincreasing_candidate(self):
        for baseline, candidate, message in (
                (self.baseline, self.config.android['beta'], 'não corresponde'),
                (self.candidate, self.candidate, 'não supera')):
            with self.subTest(candidate=candidate), self.assertRaisesRegex(release.ReleaseError, message):
                with patch.object(release, 'verify_apk', side_effect=(baseline, candidate)):
                    migration.verify_pair(self.baseline_path, self.candidate_path, self.config, 'stable', None)

    def test_history_mode_pins_order_exact_files_and_channel(self):
        with tempfile.TemporaryDirectory() as temp:
            baseline, candidate = Path(temp) / '134.apk', Path(temp) / '135.apk'
            baseline.write_bytes(b'134')
            candidate.write_bytes(b'135')
            versions = (release.AndroidVersion(134, '1.9.134'), self.baseline)
            pinned = {version: hashlib.sha256(apk.read_bytes()).hexdigest()
                      for version, apk in zip(versions, (baseline, candidate))}
            with patch.object(migration, 'HISTORICAL_FIXTURES', pinned):
                with patch.object(release, 'verify_apk', side_effect=versions):
                    self.assertEqual(migration.verify_pair(baseline, candidate, self.config, 'stable', None,
                                                           reference_history=True), versions)
                candidate.write_bytes(b'other')
                with patch.object(release, 'verify_apk', side_effect=versions):
                    with self.assertRaisesRegex(release.ReleaseError, 'SHA-256'):
                        migration.verify_pair(baseline, candidate, self.config, 'stable', None, reference_history=True)
                with patch.object(release, 'verify_apk', side_effect=versions):
                    with self.assertRaisesRegex(release.ReleaseError, 'requer a transição stable'):
                        migration.verify_pair(baseline, candidate, self.config, 'beta', None, reference_history=True)
                with patch.object(release, 'verify_apk', side_effect=reversed(versions)):
                    with self.assertRaisesRegex(release.ReleaseError, 'requer a transição stable'):
                        migration.verify_pair(baseline, candidate, self.config, 'stable', None, reference_history=True)

    def test_requires_exact_package_manager_failure_with_nonzero_exit(self):
        expected = 'INSTALL_FAILED_VERSION_DOWNGRADE'
        refusal = f'Failure [{expected}: Downgrade detected]'.encode()
        completed = subprocess.CompletedProcess(['adb'], 1, b'', refusal)
        with patch.object(subprocess, 'run', return_value=completed):
            migration.run(['adb'], expected_failure=expected)
        for exit_code, stderr in ((0, refusal), (1, refusal.replace(b'DOWNGRADE', b'INCOMPATIBLE'))):
            completed = subprocess.CompletedProcess(['adb'], exit_code, b'', stderr)
            with patch.object(subprocess, 'run', return_value=completed):
                with self.assertRaisesRegex(release.ReleaseError, expected):
                    migration.run(['adb'], expected_failure=expected)

    def test_detects_loss_or_changes_to_expected_preferences(self):
        expected = {'audioLang': 'eng'}
        migration.validate_prefs(b'<map><string name="audioLang">eng</string><int name="extra" value="1" /></map>',
                                 'profile.xml', expected)
        for xml in (b'<map/>', b'<map><string name="audioLang">por</string></map>',
                    b'<map><int name="audioLang" value="1" /></map>',
                    b'<map><string name="audioLang">eng</string><string name="audioLang">eng</string></map>'):
            with self.subTest(xml=xml), self.assertRaisesRegex(release.ReleaseError, 'profile.xml/audioLang'):
                migration.validate_prefs(xml, 'profile.xml', expected)

    def test_checks_data_after_each_install_attempt(self):
        avd = Mock(spec=migration.TestAvd)
        avd.owner.return_value = '10142:10142'
        wrong = Path('wrong.apk')
        with patch.object(migration, 'different_signer', return_value=wrong):
            migration.exercise(avd, self.baseline_path, self.candidate_path, self.baseline, self.candidate, Path('.'), None)
        self.assertEqual(avd.mock_calls, [
            call.prepare(), call.install(self.baseline_path), call.seed(Path('.')), call.owner(),
            call.assert_state(self.baseline, '10142:10142'), call.launch(), call.stop(),
            call.assert_state(self.baseline, '10142:10142'),
            call.install(wrong, update=True, expected_failure='INSTALL_FAILED_UPDATE_INCOMPATIBLE'),
            call.assert_state(self.baseline, '10142:10142'), call.install(self.candidate_path, update=True),
            call.assert_state(self.candidate, '10142:10142'), call.launch(), call.stop(),
            call.assert_state(self.candidate, '10142:10142'),
            call.install(self.baseline_path, update=True, expected_failure='INSTALL_FAILED_VERSION_DOWNGRADE'),
            call.assert_state(self.candidate, '10142:10142'),
        ])

    def test_cli_records_metadata_from_both_apks_after_success(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            baseline = root / 'baseline.apk'
            candidate = root / 'candidate.apk'
            report = root / 'migration.json'
            baseline.write_bytes(b'baseline fixture')
            candidate.write_bytes(b'candidate fixture')
            args = ['android_migration.py', '--serial', 'emulator-5554', '--channel', 'stable',
                    '--baseline', str(baseline), '--candidate', str(candidate), '--output', str(report)]
            with patch('sys.argv', args), \
                    patch.object(migration, 'TestAvd') as avd, \
                    patch.object(migration, 'verify_pair', return_value=(self.baseline, self.candidate)), \
                    patch.object(migration, 'exercise') as exercise:
                avd.return_value.shell.side_effect = ('34', 'emulator')
                migration.main()
            self.assertEqual(exercise.call_count, 1)
            evidence = json.loads(report.read_text())
            self.assertEqual(evidence['candidate']['versionCode'], self.candidate.code)
            self.assertEqual(evidence['baseline']['sha256'], hashlib.sha256(baseline.read_bytes()).hexdigest())
            self.assertEqual(evidence['candidate']['sha256'], hashlib.sha256(candidate.read_bytes()).hexdigest())
