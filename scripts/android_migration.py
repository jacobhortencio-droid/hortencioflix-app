#!/usr/bin/env python3
"""Exercise an in-place production APK upgrade on a clean, offline test AVD."""

import argparse
import json
import os
from pathlib import Path
import re
import secrets
import subprocess
import tempfile
import time
import xml.etree.ElementTree as ET

if __package__:
    from . import release
else:
    import release


PACKAGE_NAME = release.PACKAGE_NAME
ReleaseError = release.ReleaseError
DATA = f'/data/user/0/{PACKAGE_NAME}'
PREFS = f'{DATA}/shared_prefs'
ACTIVITY = f'{PACKAGE_NAME}/.ui.MainActivity'
FULL_ACTIVITY = f'{PACKAGE_NAME}/{PACKAGE_NAME}.ui.MainActivity'
EMULATOR_SERIAL = re.compile(r'emulator-[0-9]+')
TEST_KEY_PASS = 'HF_MIGRATION_TEST_PASS'
HISTORICAL_FIXTURES = {
    release.AndroidVersion(134, '1.9.134'): '00e9d1f6c79cf291f12e891c10c1863e5766fe60a1ce4c1d6432ecc680537caa',
    release.AndroidVersion(135, '1.9.135'): '5ac608400b71a61f83a39e94c65cee8fa75a3c59c1f38c208f0eaceaa4ade41d',
}


def compact_json(value):
    return json.dumps(value, ensure_ascii=False, separators=(',', ':'))


def profile_fixture(movie, position, audio, query):
    return {
        'audioLang': audio,
        'watched': compact_json([f'{movie}:1:2']),
        'recentSearch': compact_json([query]),
        'progress': compact_json([{
            'm': movie, 'v': movie, 't': position, 'd': 600, 'n': 'Título de teste',
            'p': 'https://example.invalid/test-poster.png', 'y': 'movie', 'a': 1760000000,
        }]),
    }


FIXTURE = {
    'hortencioflix.xml': {
        'profile': 'pmigration',
        'profiles': compact_json([{'id': 'main', 'n': 'Principal', 'k': False},
                                  {'id': 'pmigration', 'n': 'Perfil de teste', 'k': False}]),
        'themeMode': 'amoled',
        'subLang': 'por',
        'autoNext': '0',
        'askedNotif': '1',
        **profile_fixture('tt99990001', 42, 'por', 'Pesquisa principal'),
    },
    'hortencioflix_p_pmigration.xml': profile_fixture('tt99990002', 76, 'eng', 'Pesquisa de perfil'),
}


def run(command, *, expected_failure=None, env=None, timeout=90):
    try:
        result = subprocess.run(command, capture_output=True, env=env, timeout=timeout)
    except (OSError, subprocess.TimeoutExpired) as error:
        raise ReleaseError(f'Falhou a execução de {Path(command[0]).name}.') from error
    if expected_failure:
        message = result.stdout + result.stderr
        if result.returncode == 0 or not re.search(rb'\b' + expected_failure.encode('ascii') + rb'\b', message):
            raise ReleaseError(f'O Package Manager não devolveu {expected_failure}: '
                               f'{message.decode("utf-8", errors="replace").strip()}')
    elif result.returncode:
        raise ReleaseError(f'Falhou {Path(command[0]).name}: '
                           f'{(result.stdout + result.stderr).decode("utf-8", errors="replace").strip()}')
    return result.stdout


class TestAvd:
    def __init__(self, serial, adb):
        if not EMULATOR_SERIAL.fullmatch(serial):
            raise ReleaseError('É necessário o serial emulator-NNNN de um AVD local descartável.')
        self.command = [adb, '-s', serial]

    def adb(self, *args, **kwargs):
        return run([*self.command, *map(str, args)], **kwargs)

    def shell(self, *args):
        return self.adb('shell', *args).decode('utf-8').strip()

    def prepare(self):
        is_emulator = self.shell('getprop', 'ro.kernel.qemu') == '1' or self.shell('getprop', 'ro.boot.qemu') == '1'
        if not is_emulator or self.shell('getprop', 'ro.debuggable') != '1':
            raise ReleaseError('O dispositivo não é um AVD de teste com root disponível.')
        if self.shell('getprop', 'sys.boot_completed') != '1':
            raise ReleaseError('O AVD ainda não terminou o arranque.')
        packages = self.shell('pm', 'list', 'packages', '-u', '--user', '0', PACKAGE_NAME)
        if f'package:{PACKAGE_NAME}' in packages.splitlines():
            raise ReleaseError('O AVD já contém o pacote de produção. Use um AVD descartável novo.')
        self.adb('root')
        self.adb('wait-for-device')
        if self.shell('id', '-u') != '0':
            raise ReleaseError('O AVD de teste não disponibilizou root.')
        self.shell('cmd', 'connectivity', 'airplane-mode', 'enable')
        self.shell('svc', 'wifi', 'disable')
        self.shell('svc', 'data', 'disable')
        if self.shell('settings', 'get', 'global', 'airplane_mode_on') != '1':
            raise ReleaseError('Não foi possível colocar o AVD de teste em modo de avião.')
        self.shell('wm', 'dismiss-keyguard')

    def install(self, apk, *, update=False, expected_failure=None):
        flags = ['-r'] if update else []
        output = self.adb('install', *flags, apk, expected_failure=expected_failure, timeout=180)
        if expected_failure is None and b'Success' not in output.splitlines():
            raise ReleaseError('O Package Manager não confirmou a instalação do APK.')

    def version(self):
        info = self.shell('dumpsys', 'package', PACKAGE_NAME)
        code = re.search(r'^\s+versionCode=(\d+)', info, re.MULTILINE)
        name = re.search(r'^\s+versionName=(\S+)', info, re.MULTILINE)
        if not code or not name:
            raise ReleaseError('O Package Manager não indicou a versão instalada.')
        return int(code.group(1)), name.group(1)

    def owner(self):
        owner = self.shell('stat', '-c', '%u:%g', DATA)
        if not re.fullmatch(r'\d+:\d+', owner):
            raise ReleaseError('Não foi possível confirmar o UID e GID do pacote de teste.')
        return owner

    def stop(self):
        self.shell('am', 'force-stop', PACKAGE_NAME)

    def launch(self):
        self.adb('logcat', '-b', 'crash', '-c')
        features = self.shell('pm', 'list', 'features').splitlines()
        leanback = 'feature:android.software.leanback' in features
        launcher = 'LEANBACK_LAUNCHER' if leanback else 'LAUNCHER'
        result = self.shell('am', 'start', '-W', '-a', 'android.intent.action.MAIN',
                            '-c', f'android.intent.category.{launcher}', '-n', ACTIVITY)
        lines = result.splitlines()
        if 'Status: ok' not in lines or not any(f'Activity: {component}' in lines for component in (ACTIVITY, FULL_ACTIVITY)):
            raise ReleaseError(f'A atividade inicial não arrancou: {result}')
        # Give delayed application startup (including the profile picker) time to finish.
        time.sleep(3)
        crashes = self.adb('logcat', '-b', 'crash', '-d').decode('utf-8', errors='replace')
        if f'Process: {PACKAGE_NAME},' in crashes or not self.shell('pidof', PACKAGE_NAME):
            raise ReleaseError('O processo da aplicação falhou após o arranque no AVD de teste.')

    def seed(self, directory):
        self.stop()
        owner = self.owner()
        self.shell('mkdir', '-p', PREFS)
        self.shell('chown', owner, PREFS)
        self.shell('chmod', '700', PREFS)
        for filename, values in FIXTURE.items():
            local = directory / filename
            pref_map = ET.Element('map')
            for name, value in values.items():
                ET.SubElement(pref_map, 'string', name=name).text = value
            ET.ElementTree(pref_map).write(local, encoding='utf-8', xml_declaration=True)
            remote = f'{PREFS}/{filename}'
            self.adb('push', local, remote)
            self.shell('chown', owner, remote)
            self.shell('chmod', '600', remote)
        self.shell('restorecon', '-RF', PREFS)

    def assert_state(self, version, owner):
        if self.version() != (version.code, version.name) or self.owner() != owner:
            raise ReleaseError('A versão instalada ou o UID/GID do pacote diferem do esperado.')
        for filename, expected in FIXTURE.items():
            validate_prefs(self.adb('exec-out', 'cat', f'{PREFS}/{filename}'), filename, expected)


def validate_prefs(raw, filename, expected):
    root = ET.fromstring(raw)
    if root.tag != 'map':
        raise ReleaseError(f'O ficheiro de preferências {filename} não contém um mapa.')
    values = {}
    for entry in root:
        name = entry.get('name')
        if name in expected:
            if name in values or entry.tag != 'string':
                raise ReleaseError(f'Tipo ou ocorrência inesperada de {filename}/{name}.')
            values[name] = entry.text
    for name, expected_value in expected.items():
        if values.get(name) != expected_value:
            raise ReleaseError(f'O valor de {filename}/{name} foi alterado ou perdeu-se.')


def different_signer(apk, directory, build_tools):
    env = {**os.environ, TEST_KEY_PASS: secrets.token_hex(24)}
    java_home = os.environ.get('JAVA_HOME')
    keytool = str(Path(java_home) / 'bin' / 'keytool') if java_home else 'keytool'
    ks, result = directory / 'migration-test.p12', directory / 'wrong-signer.apk'
    run([keytool, '-genkeypair', '-noprompt', '-keystore', str(ks), '-storetype', 'PKCS12',
         '-storepass:env', TEST_KEY_PASS, '-alias', 'migration', '-keyalg', 'RSA', '-keysize', '2048',
         '-validity', '1', '-dname', 'CN=Hortencioflix migration test'], env=env)
    run([release.android_tool('apksigner', build_tools), 'sign', '--ks', str(ks), '--ks-key-alias', 'migration',
         '--ks-pass', f'env:{TEST_KEY_PASS}', '--key-pass', f'env:{TEST_KEY_PASS}',
         '--v4-signing-enabled', 'false', '--out', str(result), str(apk)], env=env)
    run([release.android_tool('apksigner', build_tools), 'verify', str(result)])
    return result


def verify_pair(baseline_apk, candidate_apk, config, channel, build_tools, *, reference_history=False):
    baseline = release.verify_apk(baseline_apk, build_tools, config.signer_sha256)
    candidate = release.verify_apk(candidate_apk, build_tools, config.signer_sha256)
    if reference_history:
        if channel != 'stable' or (baseline, candidate) != tuple(HISTORICAL_FIXTURES):
            raise ReleaseError('O modo histórico requer a transição stable 1.9.134 → 1.9.135.')
        for apk, version in ((baseline_apk, baseline), (candidate_apk, candidate)):
            with apk.open('rb') as stream:
                digest = release.stream_sha256(stream)
            if digest != HISTORICAL_FIXTURES[version]:
                raise ReleaseError(f'O SHA-256 do APK histórico {version.name} não corresponde ao publicado.')
        return baseline, candidate
    if candidate != config.android[channel]:
        raise ReleaseError(f'O APK candidato não corresponde à versão do canal {channel}.')
    if candidate.code <= max(baseline.code, config.distributed_floor):
        raise ReleaseError('O versionCode candidato não supera a instalação anterior e o piso distribuído.')
    return baseline, candidate


def exercise(avd, baseline_apk, candidate_apk, baseline, candidate, directory, build_tools):
    wrong_apk = different_signer(candidate_apk, directory, build_tools)
    avd.prepare()
    avd.install(baseline_apk)
    avd.seed(directory)
    owner = avd.owner()
    avd.assert_state(baseline, owner)
    avd.launch()
    avd.stop()
    avd.assert_state(baseline, owner)
    avd.install(wrong_apk, update=True, expected_failure='INSTALL_FAILED_UPDATE_INCOMPATIBLE')
    avd.assert_state(baseline, owner)
    avd.install(candidate_apk, update=True)
    avd.assert_state(candidate, owner)
    avd.launch()
    avd.stop()
    avd.assert_state(candidate, owner)
    avd.install(baseline_apk, update=True, expected_failure='INSTALL_FAILED_VERSION_DOWNGRADE')
    avd.assert_state(candidate, owner)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--serial', required=True)
    parser.add_argument('--baseline', required=True, type=Path)
    parser.add_argument('--candidate', required=True, type=Path)
    parser.add_argument('--channel', required=True, choices=release.PUBLISHABLE)
    parser.add_argument('--reference-history', action='store_true',
                        help='Validar apenas a transição publicada 1.9.134 → 1.9.135 como referência histórica.')
    parser.add_argument('--output', required=True, type=Path)
    parser.add_argument('--build-tools', type=Path)
    sdk = os.environ.get('ANDROID_HOME') or os.environ.get('ANDROID_SDK_ROOT')
    parser.add_argument('--adb', default=str(Path(sdk) / 'platform-tools' / 'adb') if sdk else 'adb')
    args = parser.parse_args()

    try:
        if args.output.exists():
            raise ReleaseError('Use um caminho novo para o relatório, para evitar reutilizar evidências.')
        avd = TestAvd(args.serial, args.adb)
        config = release.read_config(release.DEFAULT_CONFIG)
        baseline, candidate = verify_pair(args.baseline, args.candidate, config, args.channel, args.build_tools,
                                          reference_history=args.reference_history)
        with tempfile.TemporaryDirectory(prefix='hf-migration-') as temporary:
            exercise(avd, args.baseline, args.candidate, baseline, candidate, Path(temporary), args.build_tools)
        evidence = {
            'mode': 'reference-history' if args.reference_history else 'release-candidate',
            'channel': args.channel,
            'packageName': PACKAGE_NAME,
            'signerSha256': config.signer_sha256,
            'androidSdk': avd.shell('getprop', 'ro.build.version.sdk'),
            'deviceCharacteristics': avd.shell('getprop', 'ro.build.characteristics'),
            'baseline': {**release.file_metadata(args.baseline, args.baseline.name, release.MAX_APK), 'versionCode': baseline.code,
                         'versionName': baseline.name},
            'candidate': {**release.file_metadata(args.candidate, args.candidate.name, release.MAX_APK), 'versionCode': candidate.code,
                          'versionName': candidate.name},
            'checks': {'inPlaceInstall': 'passed', 'launcherBeforeAndAfter': 'passed', 'uidAndGid': 'preserved',
                       'wrongSigner': 'INSTALL_FAILED_UPDATE_INCOMPATIBLE',
                       'downgrade': 'INSTALL_FAILED_VERSION_DOWNGRADE'},
            'preservedPreferenceKeys': {filename: sorted(values) for filename, values in FIXTURE.items()},
        }
        args.output.parent.mkdir(parents=True, exist_ok=True)
        with args.output.open('x', encoding='utf-8') as output:
            json.dump(evidence, output, ensure_ascii=False, indent=2)
            output.write('\n')
        print(f'Migração validada no AVD: {baseline.name} → {candidate.name}.')
    except (ReleaseError, OSError, ET.ParseError, UnicodeDecodeError) as error:
        parser.exit(1, f'Migração falhou: {error}\n')


if __name__ == '__main__':
    main()
