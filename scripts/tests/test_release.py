import base64
from contextlib import redirect_stdout
import hashlib
import io
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
from types import SimpleNamespace
import unittest
from unittest.mock import patch
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED


from scripts import release


CONFIG = """\
android.debug.versionCode=1
android.debug.versionName=1.9.137-debug
android.beta.versionCode=136
android.beta.versionName=1.9.136-beta
android.stable.versionCode=137
android.stable.versionName=1.9.137
roku.version=0.22.3
android.packageName=com.hortencioflix.tv
android.signerSha256={fingerprint}
android.distributedFloor=135
"""
FINGERPRINT = 'a' * 64
SHA = 'b' * 40
AAPT = "package: name='com.hortencioflix.tv' versionCode='137' versionName='1.9.137' compileSdkVersion='34'\n"


def apk_signature(fingerprint=FINGERPRINT):
    return f'Signer #1 certificate SHA-256 digest: {fingerprint}\n'


def make_zip(path, version='0.22.3', source=b'print \"ola\"\n', dated=False, seed=False):
    parts = version.split('.')
    manifest = '\n'.join(f'{key}={value}' for key, value in zip(release.VERSION_FIELDS, parts))
    with ZipFile(path, 'w', compression=ZIP_DEFLATED) as archive:
        source_info = ZipInfo('source/main.brs', (2023, 1, 2, 0, 0, 0)) if dated else 'source/main.brs'
        if dated:
            archive.writestr('source/', '')
        archive.writestr(source_info, source)
        archive.writestr('manifest', manifest)
        if seed:
            archive.writestr('source/seed.json', '{}')


class ReleaseTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.work = Path(self.temp.name)
        self.config_file = self.work / 'versions.properties'
        self.config = self.write_config()

    def write_config(self, fingerprint=FINGERPRINT):
        self.config_file.write_text(CONFIG.format(fingerprint=fingerprint), encoding='utf-8')
        return release.read_config(self.config_file)

    def test_tracked_roku_manifest_matches_release_config(self):
        config = release.read_config(release.DEFAULT_CONFIG)
        manifest = dict(line.split('=', 1) for line in
                        (release.ROOT / 'roku' / 'manifest').read_text(encoding='utf-8').splitlines()
                        if '=' in line and not line.lstrip().startswith('#'))
        self.assertEqual(config.roku, '.'.join(manifest[key] for key in release.VERSION_FIELDS))

    def test_selects_channel_and_fixed_identity(self):
        self.assertEqual(self.config.android['stable'], release.AndroidVersion(137, '1.9.137'))
        self.assertEqual(self.config.android['beta'], release.AndroidVersion(136, '1.9.136-beta'))
        self.assertEqual(self.config.android['debug'], release.AndroidVersion(1, '1.9.137-debug'))

        output = io.StringIO()
        with redirect_stdout(output):
            release.get_config(self.config, SimpleNamespace(channel='beta', format='github'))
        self.assertEqual(dict(line.split('=',1) for line in output.getvalue().splitlines()), {
            'android_code': '136', 'android_version': '1.9.136-beta', 'roku_version': '0.22.3',
            'package_name': 'com.hortencioflix.tv', 'signer_sha256': FINGERPRINT, 'version_floor': '135'
        })

    def test_publication_floor_uses_live_codes_from_all_channels(self):
        release.check_progress(self.config, 'stable', ['130', '136', '135'], ['0.22.2', '0.22.3'])
        release.check_progress(self.config, 'beta', ['135', '123'], ['0.22.2'])
        for code in ('137', '138', '2100000000'):
            with self.subTest(code=code), self.assertRaisesRegex(release.ReleaseError, 'superior ao maior'):
                release.check_progress(self.config, 'stable', ['135', code], [])
        with self.assertRaisesRegex(release.ReleaseError, 'superior ao maior'):
            release.check_progress(self.config, 'beta', ['137'], [])
        with self.assertRaisesRegex(release.ReleaseError, 'inferior'):
            release.check_progress(self.config, 'stable', ['135'], ['0.22.4'])
        with self.assertRaisesRegex(release.ReleaseError, 'medir'):
            release.check_progress(self.config, 'stable', [], ['0.22.2'])

    def test_rejects_malformed_version_properties(self):
        fixtures = [
            (CONFIG.replace('136-beta','136'), 'versionName'),
            (CONFIG.replace('versionCode=136','versionCode=137'), 'códigos distintos'),
            (CONFIG.replace('versionCode=137','versionCode=2100000001'), 'versionCode inválido'),
            (CONFIG.replace('roku.version=0.22.3','roku.version=0.22.3\nroku.version=0.22.4'), 'duplicada'),
            (CONFIG.replace('roku.version=0.22.3\n',''), 'em falta'),
            (CONFIG.replace('roku.version=0.22.3','roku.version=0.022.3'), 'Roku inválida'),
            (CONFIG.replace('com.hortencioflix.tv','com.example.tv'), 'identificador original'),
        ]
        for settings, message in fixtures:
            with self.subTest(message=message):
                self.config_file.write_text(settings.format(fingerprint=FINGERPRINT), encoding='utf-8')
                with self.assertRaisesRegex(release.ReleaseError, message):
                    release.read_config(self.config_file)

    def test_roku_equal_version_depends_on_member_bytes(self):
        original = self.work / 'original.zip'
        copy = self.work / 'copy.zip'
        edited = self.work / 'edited.zip'
        old = self.work / 'old.zip'
        make_zip(original)
        make_zip(copy, dated=True)
        make_zip(edited, source=b'print \"diferente\"\n')
        make_zip(old, version='0.22.2')
        previous = release.inspect_roku(original)
        self.assertNotEqual(original.read_bytes(), copy.read_bytes())
        release.check_roku_contents(release.inspect_roku(copy), previous)
        with self.assertRaisesRegex(release.ReleaseError, 'difere do conteúdo'):
            release.check_roku_contents(release.inspect_roku(edited), previous)
        with self.assertRaisesRegex(release.ReleaseError, 'inferior'):
            release.check_roku_contents(release.inspect_roku(old), previous)

    def test_rejects_malformed_roku_package_and_seed(self):
        path = self.work / 'malformed.zip'
        path.write_bytes(b'bad ZIP')
        with self.assertRaisesRegex(release.ReleaseError, 'validar o ZIP'):
            release.inspect_roku(path)
        make_zip(path, seed=True)
        with self.assertRaisesRegex(release.ReleaseError, 'pessoais'):
            release.inspect_roku(path)
        make_zip(path)
        with ZipFile(path, 'a') as archive:
            archive.writestr('../unexpected', 'data')
        with self.assertRaisesRegex(release.ReleaseError, 'Entrada Roku inválida'):
            release.inspect_roku(path)
        with ZipFile(path, 'w') as archive:
            archive.writestr('manifest', 'major_version=1\n')
            archive.writestr('source/main.brs', 'sub Main()\nend sub\n')
        with self.assertRaisesRegex(release.ReleaseError, 'Faltam campos'):
            release.inspect_roku(path)

    def test_requires_the_original_apk_signer_and_identity(self):
        for fixture_apk, fixture_signing, expected_error in (
            (AAPT.replace(release.PACKAGE_NAME, 'com.example.test'), apk_signature(), 'applicationId'),
            (AAPT, apk_signature('b' * 64), 'certificado original'),
            (AAPT, apk_signature() + apk_signature().replace('#1','#2'), 'certificado original'),
        ):
            with self.subTest(error=expected_error), patch.object(release, 'tool_output', side_effect=[fixture_apk, fixture_signing]):
                with self.assertRaisesRegex(release.ReleaseError, expected_error):
                    release.verify_apk(self.work / 'file.apk', None, FINGERPRINT)

    def test_signing_uses_the_verified_apk_metadata(self):
        apk = self.work / 'input.apk'
        apk.write_bytes(b'fixture APK')
        roku = self.work / 'input.zip'
        make_zip(roku)
        args = SimpleNamespace(
            apk=apk, roku=roku, keystore=self.work / 'fixture.jks', config=self.config_file, build_tools=None,
            channel='stable', commit=SHA, output=self.work / 'release.json',
            published_code=['135'], published_roku=[], published_roku_version=['0.22.2'],
        )

        def attest(body, *_):
            raw = json.dumps(body).encode('utf-8')
            return {'payload': base64.b64encode(raw).decode('ascii'), 'signature': 'c2ln'}

        with patch.object(release, 'verify_apk', return_value=release.AndroidVersion(136, '1.9.136-beta')):
            with self.assertRaisesRegex(release.ReleaseError, 'não corresponde ao canal'):
                release.sign(self.config, args)
        with patch.object(release, 'verify_apk', return_value=release.AndroidVersion(137, '1.9.137')), \
                patch.object(release, 'signed_envelope', side_effect=attest):
            release.sign(self.config, args)
        body = json.loads(base64.b64decode(json.loads(args.output.read_text())['payload']))
        self.assertEqual(body['schema'], 1)
        self.assertEqual(body['channel'], 'stable')
        self.assertEqual(body['commit'], SHA)
        self.assertEqual(body['android']['versionCode'], 137)
        self.assertEqual(body['android']['packageName'], release.PACKAGE_NAME)
        self.assertEqual(body['android']['file'], release.APK_NAME)
        self.assertEqual(body['android']['sha256'], hashlib.sha256(apk.read_bytes()).hexdigest())
        self.assertEqual(body['roku']['version'], '0.22.3')
        self.assertEqual(body['roku']['size'], roku.stat().st_size)


@unittest.skipUnless(shutil.which('java') and shutil.which('keytool'), 'JDK 17 necessário')
class SignatureTests(unittest.TestCase):
    def test_binary_envelope_is_signed_with_original_fixture_certificate(self):
        with tempfile.TemporaryDirectory() as directory:
            work = Path(directory)
            keystore = work / 'release-fixture.jks'
            certificate = work / 'certificate.der'
            environment = {'HF_KS_PASS': 'fixture-local-key'}
            with patch.dict(os.environ, environment):
                self.keytool('-genkeypair', '-storetype', 'JKS', '-keystore', str(keystore), '-alias', 'hortencioflix',
                             '-dname', 'CN=Test Fixture', '-keyalg', 'RSA', '-keysize', '2048',
                             '-storepass:env', 'HF_KS_PASS', '-keypass:env', 'HF_KS_PASS')
                certificate.write_bytes(self.keytool('-exportcert', '-keystore', str(keystore), '-alias', 'hortencioflix',
                                                     '-storepass:env', 'HF_KS_PASS'))
                fingerprint = hashlib.sha256(certificate.read_bytes()).hexdigest()
                data = {'schema': 1, 'channel': 'stable', 'notes': 'Ação'}
                wrapper = release.signed_envelope(data, keystore, fingerprint)
                with self.assertRaisesRegex(release.ReleaseError, 'assinatura do manifesto'):
                    release.signed_envelope(data, keystore, 'a' * 64)

            payload = work / 'payload.json'
            signed = work / 'payload.sig'
            verify = work / 'VerifyFixture.java'
            verify.write_text(
                '''
import java.nio.file.*;
import java.security.*;
import java.security.cert.*;
class VerifyFixture {
    public static void main(String[] args) throws Exception {
        var signature = Signature.getInstance("SHA256withRSA");
        try (var cert = Files.newInputStream(Path.of(args[0]))) {
            signature.initVerify(CertificateFactory.getInstance("X.509").generateCertificate(cert));
        }
        signature.update(Files.readAllBytes(Path.of(args[1])));
        System.out.print(signature.verify(Files.readAllBytes(Path.of(args[2]))));
    }
}
''', encoding='utf-8')
            payload.write_bytes(base64.b64decode(wrapper['payload']))
            signed.write_bytes(base64.b64decode(wrapper['signature']))
            self.assertEqual(json.loads(payload.read_bytes()), data)
            command = ['java', str(verify), str(certificate), str(payload), str(signed)]
            self.assertEqual(subprocess.check_output(command), b'true')
            payload.write_bytes(payload.read_bytes().replace(b'stable', b'beta'))
            self.assertEqual(subprocess.check_output(command), b'false')

    @staticmethod
    def keytool(*args):
        result = subprocess.run(['keytool', *args], stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=True)
        return result.stdout


if __name__ == '__main__':
    unittest.main()
