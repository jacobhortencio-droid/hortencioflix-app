"""Exercise Git publication against local refs and a fixture GitHub release service."""

import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import unittest

from scripts import release
from scripts.tests.test_release import CONFIG, make_zip


GH = """
from pathlib import Path
import json, os, shutil, sys

_, group, command, tag, *args = sys.argv
assert group == "release"
release = Path(os.environ["HF_TEST_GH"]) / tag
state = release / "status.json"
files = release / "assets"

def arg(flag):
    return args[args.index(flag) + 1]

if command == "create":
    assert "--draft" in args and "--verify-tag" in args
    release.mkdir()
    files.mkdir()
    state.write_text(json.dumps({"isDraft": True, "isPrerelease": "--prerelease" in args, "latest": False}))
elif command == "view":
    if not state.exists():
        sys.exit(1)
    print(json.dumps({**json.loads(state.read_text()), "assets": [{"name": f.name} for f in files.iterdir()]}))
elif command == "download":
    shutil.copy(files / arg("--pattern"), arg("--dir"))
elif command == "upload":
    assert json.loads(state.read_text())["isDraft"]
    asset = Path(args[0])
    interruption = release / "interrupted"
    if asset.name == os.getenv("HF_TEST_INTERRUPT_ASSET") and not interruption.exists():
        interruption.touch()
        sys.exit(77)
    assert not (files / asset.name).exists()
    shutil.copy(asset, files)
elif command == "edit":
    record = json.loads(state.read_text())
    assert record["isDraft"]
    assert {f.name for f in files.iterdir()} == {
        "Hortencioflix-android.apk", "Hortencioflix-roku.zip", "release.json", "SHA256SUMS"
    }
    record["isDraft"] = False
    assert "--draft=false" in args
    record["latest"] = "--latest=true" in args
    state.write_text(json.dumps(record))
else:
    sys.exit(64)
"""

AAPT = """
from pathlib import Path
import sys
code, version = Path(sys.argv[-1]).read_text().splitlines()
print(f"package: name='com.hortencioflix.tv' versionCode='{code}' versionName='{version}'")
"""

APKSIGNER = """
import os
print("Signer #1 certificate SHA-256 digest: " + os.environ["HF_TEST_SIGNER"])
"""


@unittest.skipUnless(all(shutil.which(tool) for tool in ('git', 'bash', 'java', 'keytool')), 'Git, Bash e JDK 17 necessários')
class PublicationTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        temporary = tempfile.TemporaryDirectory()
        cls.addClassCleanup(temporary.cleanup)
        cls.crypto = Path(temporary.name)
        cls.keystore = cls.crypto / 'fixture.jks'
        cls.cert = cls.crypto / 'fixture.der'
        cls.fixture_password = 'hortencioflix-fixture-key'
        env = {'PATH': os.environ['PATH'], 'HF_KS_PASS': cls.fixture_password}
        command = ['keytool', '-keystore', str(cls.keystore), '-alias', 'hortencioflix', '-storepass:env', 'HF_KS_PASS']
        subprocess.run(command + ['-genkeypair', '-storetype', 'JKS', '-keypass:env', 'HF_KS_PASS',
                                  '-keyalg', 'RSA', '-keysize', '2048', '-dname', 'CN=Publicação de teste'],
                       env=env, capture_output=True, check=True)
        certificate = subprocess.run(command + ['-exportcert'], env=env, capture_output=True, check=True).stdout
        cls.cert.write_bytes(certificate)
        cls.fingerprint = hashlib.sha256(certificate).hexdigest()

    def setUp(self):
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.root = Path(temporary.name)
        self.source = self.root / 'source'
        self.remote = self.root / 'remote.git'
        self.gh = self.root / 'github-local'
        self.runner = self.root / 'runner'
        self.sdk = self.root / 'sdk'
        tools = self.sdk / 'build-tools' / '34.0.0'
        tools.mkdir(parents=True)
        binaries = self.root / 'bin'
        for directory in (self.source, self.gh, self.runner, binaries):
            directory.mkdir()
        for path, code in [(binaries / 'gh', GH), (tools / 'aapt', AAPT), (tools / 'apksigner', APKSIGNER)]:
            path.write_text(f'#!{sys.executable}\n' + code, encoding='utf-8')
            path.chmod(0o700)
        self.env = {
            'PATH': str(binaries) + os.pathsep + os.environ['PATH'],
            'ANDROID_HOME': str(self.sdk),
            'GIT_CONFIG_NOSYSTEM': '1',
            'GIT_CONFIG_GLOBAL': os.devnull,
            'GIT_AUTHOR_NAME': 'Teste Hortencioflix',
            'GIT_AUTHOR_EMAIL': 'teste@example.invalid',
            'GIT_COMMITTER_NAME': 'Teste Hortencioflix',
            'GIT_COMMITTER_EMAIL': 'teste@example.invalid',
            'HF_TEST_GH': str(self.gh),
            'HF_TEST_SIGNER': self.fingerprint,
            'RUNNER_TEMP': str(self.runner),
        }
        self.git('init', '--bare', str(self.remote))
        self.git('init', '-b', 'apk')
        self.git('remote', 'add', 'origin', str(self.remote))
        (self.source / release.APK_NAME).write_text('135\n1.9.135\n')
        make_zip(self.source / release.ROKU_NAME, version='0.22.2')
        self.git('add', '.')
        self.git('commit', '-m', 'Baseline distribuída')
        self.git('push', 'origin', 'apk')
        self.git('checkout', '--orphan', 'main')
        self.git('rm', '-rf', '.')
        for name in ('scripts/release.py', 'scripts/SignRelease.java', 'release/check-live.sh', 'release/publish.sh'):
            target = self.source / name
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(release.ROOT / name, target)
        self.config = self.source / 'release/versions.properties'
        self.config.write_text(CONFIG.format(fingerprint=self.fingerprint), encoding='utf-8')
        cert = self.source / release.TRUSTED_CERTIFICATE.relative_to(release.ROOT)
        cert.parent.mkdir(parents=True)
        shutil.copyfile(self.cert, cert)
        self.git('add', '.')
        self.git('commit', '-m', 'Fonte inicial de teste')
        self.git('push', 'origin', 'main')
        self.commit = self.git('rev-parse', 'HEAD').stdout.strip()

    def run_command(self, args, env=None, check=True):
        result = subprocess.run(args, cwd=self.source, env=self.env | (env or {}), capture_output=True, text=True,
                                timeout=60)
        if check:
            self.assertEqual(result.returncode, 0, f'{args}: {result.stdout}\n{result.stderr}')
        return result

    def git(self, *args):
        return self.run_command(['git', *args])

    def distribution_refs(self):
        return self.git('ls-remote', '--refs', 'origin', 'refs/heads/apk', 'refs/heads/apk-beta', 'refs/tags/*').stdout

    def bundle(self, channel, **zip_args):
        destination = self.root / (channel + '-bundle')
        destination.mkdir()
        android = release.read_config(self.config).android[channel]
        code, version = android.code, android.name
        apk = destination / release.APK_NAME
        apk.write_text(f'{code}\n{version}\n', encoding='ascii')
        roku = destination / release.ROKU_NAME
        make_zip(roku, **zip_args)
        manifest = destination / release.MANIFEST_NAME
        self.run_command([sys.executable, 'scripts/release.py', 'sign', '--channel', channel, '--commit', self.commit,
                          '--apk', str(apk), '--roku', str(roku), '--keystore', str(self.keystore), '--output',
                          str(manifest), '--published-code', '135'], env={'HF_KS_PASS': self.fixture_password})
        (destination / 'version.txt').write_text(version + '\n', encoding='ascii')
        (destination / 'roku-version.txt').write_text('0.22.3\n', encoding='ascii')
        (destination / 'release-notes.md').write_text(f'# Hortêncioflix {version}\n\nNotas de teste\n', encoding='utf-8')
        checksums = '\n'.join(f'{hashlib.sha256(path.read_bytes()).hexdigest()}  {path.name}' for path in (apk, roku, manifest))
        (destination / 'SHA256SUMS').write_text(checksums + '\n', encoding='ascii')
        return destination

    def publish(self, channel, bundle, interrupt='', check=True):
        env = {'GITHUB_REF': 'refs/heads/main', 'GITHUB_SHA': self.commit, 'HF_TEST_INTERRUPT_ASSET': interrupt}
        return self.run_command(['bash', 'release/publish.sh', channel, str(bundle)], env=env, check=check)

    def test_beta_reservation_then_stable_recovery_preserves_distributed_artifacts(self):
        initial = self.git('ls-remote', '--refs', 'origin', 'refs/heads/apk').stdout
        beta = self.bundle('beta')
        self.publish('beta', beta)

        beta_status = json.loads((self.gh / 'v1.9.136-beta/status.json').read_text())
        self.assertTrue(beta_status['isPrerelease'])
        self.assertFalse(beta_status['isDraft'])
        self.assertFalse(beta_status['latest'])
        self.assertIn('refs/tags/hf-android-code-136', self.distribution_refs())
        self.assertEqual(initial, self.git('ls-remote', '--refs', 'origin', 'refs/heads/apk').stdout)

        stable = self.bundle('stable', dated=True)
        failed = self.publish('stable', stable, interrupt='release.json', check=False)
        self.assertEqual(failed.returncode, 77, failed.stderr)
        refs = self.distribution_refs()
        self.assertIn('refs/tags/hf-android-code-137', refs)
        published = {ref: sha for sha, ref in (line.split() for line in refs.splitlines())}
        snapshot_tag = f'refs/tags/hf-stable-artifact-{self.commit}'
        self.assertEqual(self.commit, published['refs/tags/hf-android-code-137'])
        self.assertEqual(published['refs/heads/apk'], published[snapshot_tag])
        self.assertNotEqual(self.commit, published[snapshot_tag])
        stable_release = self.gh / 'v1.9.137'
        self.assertTrue(json.loads((stable_release / 'status.json').read_text())['isDraft'])
        self.assertEqual({asset.name for asset in (stable_release / 'assets').iterdir()}, {release.APK_NAME, release.ROKU_NAME})

        self.git('commit', '--allow-empty', '-m', 'main avançou após a interrupção')
        self.git('push', 'origin', 'main')
        self.git('checkout', '--detach', self.commit)
        status_file = stable_release / 'status.json'
        interrupted_status = status_file.read_text()
        status_file.write_text(json.dumps({**json.loads(interrupted_status), 'isPrerelease': True}))
        mismatched = self.publish('stable', stable, check=False)
        self.assertNotEqual(mismatched.returncode, 0)
        self.assertIn('registada no canal incorreto', mismatched.stderr)
        self.assertEqual(refs, self.distribution_refs())
        self.assertTrue(json.loads(status_file.read_text())['isDraft'])
        status_file.write_text(interrupted_status)
        self.publish('stable', stable)
        self.assertEqual(refs, self.distribution_refs())
        for asset in (stable_release / 'assets').iterdir():
            self.assertEqual(asset.read_bytes(), (stable / asset.name).read_bytes())
        self.assertEqual(json.loads((stable_release / 'status.json').read_text()),
                         {'isDraft': False, 'isPrerelease': False, 'latest': True})
        self.publish('stable', stable)
        self.assertEqual(refs, self.distribution_refs())

    def test_rejects_a_preexisting_artifact_tag_without_publication(self):
        tag = f'hf-stable-artifact-{self.commit}'
        self.git('tag', tag, self.commit)
        self.git('push', 'origin', f'refs/tags/{tag}')
        refs = self.distribution_refs()
        failed = self.publish('stable', self.bundle('stable'), check=False)
        self.assertNotEqual(failed.returncode, 0)
        self.assertEqual(refs, self.distribution_refs())
        self.assertEqual([], list(self.gh.iterdir()))

    def test_stable_hotfix_authenticates_new_index_without_reactivating_legacy_clients(self):
        config = self.config.read_text().replace('versionCode=137', 'versionCode=144').replace('1.9.137', '1.9.144')
        self.config.write_text(config)
        self.git('add', str(self.config))
        self.git('commit', '-m', 'Configuração da correção Stable')
        self.git('push', 'origin', 'main')
        self.commit = self.git('rev-parse', 'HEAD').stdout.strip()
        stable = self.bundle('stable')
        self.publish('stable', stable)
        published = next(sha for sha, ref in (line.split() for line in self.distribution_refs().splitlines())
                         if ref == 'refs/heads/apk')
        self.assertEqual((stable / 'release.json').read_text(),
                         self.git('show', f'{published}:release-v2.json').stdout)
        self.assertNotIn('release.json', self.git('ls-tree', '--name-only', published).stdout.splitlines())
        self.assertIn('  release-v2.json', self.git('show', f'{published}:SHA256SUMS').stdout)
        self.assertEqual('1.9.144', self.git('show', f'{published}:version.txt').stdout.strip())
        self.publish('stable', stable)

    def test_promotes_signed_ancestor_from_current_main_without_rebuilding(self):
        stable = self.bundle('stable')
        self.git('commit', '--allow-empty', '-m', 'Integração revista')
        self.git('push', 'origin', 'main')
        deployment_sha = self.git('rev-parse', 'HEAD').stdout.strip()
        args = ['bash', 'release/publish.sh', 'stable', str(stable), self.commit]
        rejected = self.run_command(args, env={'GITHUB_REF': 'refs/heads/security/recovery',
                                               'GITHUB_SHA': deployment_sha}, check=False)
        self.assertNotEqual(rejected.returncode, 0)
        self.assertFalse((self.gh / 'v1.9.137').exists())
        self.run_command(args, env={'GITHUB_REF': 'refs/heads/main', 'GITHUB_SHA': deployment_sha})
        published = {ref: sha for sha, ref in (line.split() for line in self.distribution_refs().splitlines())}
        self.assertEqual(self.commit, published['refs/tags/v1.9.137'])
        self.assertEqual(published['refs/heads/apk'], published[f'refs/tags/hf-stable-artifact-{self.commit}'])
        migration_ref = self.git('show', f"{published['refs/heads/apk']}:version.txt").stdout.strip()
        self.assertEqual('1.9.137', migration_ref)

    def test_refuses_beta_behind_an_existing_code_reservation(self):
        beta = self.bundle('beta')
        self.git('tag', 'hf-android-code-137', self.commit)
        self.git('push', 'origin', 'refs/tags/hf-android-code-137')
        refs = self.distribution_refs()
        failed = self.publish('beta', beta, check=False)
        self.assertNotEqual(failed.returncode, 0)
        self.assertIn('superior ao maior já distribuído (137)', failed.stderr)
        self.assertEqual(refs, self.distribution_refs())
        self.assertEqual([], list(self.gh.iterdir()))

    def test_refuses_changed_roku_content_under_a_distributed_version(self):
        beta = self.bundle('beta', source=b'print "beta"\n')
        stable = self.bundle('stable', source=b'print "outro"\n')
        self.publish('beta', beta)
        refs = self.distribution_refs()
        failed = self.publish('stable', stable, check=False)
        self.assertNotEqual(failed.returncode, 0)
        self.assertIn('difere do conteúdo já distribuído', failed.stderr)
        self.assertEqual(refs, self.distribution_refs())
        self.assertFalse((self.gh / 'v1.9.137').exists())

    def test_refuses_corrupted_manifest_even_with_recomputed_checksum(self):
        stable = self.bundle('stable')
        manifest = stable / release.MANIFEST_NAME
        previous_hash = hashlib.sha256(manifest.read_bytes()).hexdigest()
        wrapper = json.loads(manifest.read_text())
        signature = wrapper['signature']
        wrapper['signature'] = ('B' if signature.startswith('A') else 'A') + signature[1:]
        manifest.write_text(json.dumps(wrapper), encoding='utf-8')
        checksums = stable / 'SHA256SUMS'
        checksums.write_text(checksums.read_text().replace(previous_hash, hashlib.sha256(manifest.read_bytes()).hexdigest()))
        refs = self.distribution_refs()
        failed = self.publish('stable', stable, check=False)
        self.assertNotEqual(failed.returncode, 0)
        self.assertIn('a autenticação do manifesto', failed.stderr)
        self.assertEqual(refs, self.distribution_refs())
        self.assertFalse((self.gh / 'v1.9.137').exists())


if __name__ == '__main__':
    unittest.main()
