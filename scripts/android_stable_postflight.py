#!/usr/bin/env python3
"""Exercise discovery and installation from the public Stable feed on a disposable AVD."""

import argparse
import hashlib
import os
from pathlib import Path
from shutil import which
import re
import tempfile
import time
from types import SimpleNamespace
from urllib.request import urlopen
from urllib.error import HTTPError, URLError
import xml.etree.ElementTree as ET

from android_migration import DATA, PACKAGE_NAME, TestAvd, release, verify_pair


REPO = 'https://raw.githubusercontent.com/jacobhortencio-droid/hortencioflix-app'
SIGNED_COMMIT = '2a45bb237cf91aaf7d3816f161e069d0984716b6'
BASELINES = {
    150: "4472be4b6cdf82d11d8ab34a6600308010d279b0ce3129afcb2caa77d1bac921",
    148: "9e7fa369e0be3e2d5dcf8ab0ca803612ceec0dc48ed194e4e22ffdbdf25c0cae",
    146: "4a2bebe1e38b658bef57d2677cb9504d0a415e26fda7ea785b7e3b9778dc6ed5",
    144: "d47ff3084bcd97ca3880e65fabb4f13f93dde644ebb051c8c824fa5efa3add8c",
    135: '5ac608400b71a61f83a39e94c65cee8fa75a3c59c1f38c208f0eaceaa4ade41d',
    141: '8ecb45cb768825c16074821a40a8be3268e40924559fd12b2032ff0de2270b1c',
}
INSTALLERS = {'com.android.packageinstaller', 'com.google.android.packageinstaller',
              'com.android.permissioncontroller', 'com.google.android.permissioncontroller'}


def check_live(bundle, candidate, commit):
    index = 'release-v2.json' if candidate.code >= 144 else 'release.json'
    for name, public_name in [('version.txt', 'version.txt'), ('release.json', index)]:
        expected = (bundle / name).read_bytes()
        with urlopen(f'{REPO}/apk/{public_name}?release={commit}', timeout=20) as response:
            if response.read(len(expected) + 1) != expected:
                raise release.ReleaseError(f'O feed público difere do candidato {candidate.name} ({public_name}).')
    if candidate.code >= 144:
        try:
            with urlopen(f'{REPO}/apk/release.json?release={commit}', timeout=20):
                raise release.ReleaseError('O índice incompatível com as versões anteriores voltou a estar acessível.')
        except HTTPError as error:
            if error.code != 404:
                raise


def await_match(avd, packages, predicate, *, expected_version=None, timeout=90):
    window = '/data/local/tmp/hf-stable-postflight.xml'
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        try:
            avd.shell('rm', '-f', window)
            avd.shell('uiautomator', 'dump', window)
            raw = avd.adb('exec-out', 'cat', window)
            tree = ET.fromstring(raw)
        except (release.ReleaseError, ET.ParseError):
            continue
        Path('migration').mkdir(exist_ok=True)
        Path('migration/last-window.xml').write_bytes(raw)
        if PACKAGE_NAME in packages and any(
            n.get('text') == 'A app fechou inesperadamente' for n in tree.iter('node')
        ):
            Path('migration/crash-dialog.xml').write_bytes(raw)
            Path('migration/crash-buffer.txt').write_bytes(avd.adb('logcat', '-d', '-b', 'crash'))
            for node in tree.iter('node'):
                if node.get('package') == PACKAGE_NAME and node.get('text', '').casefold() == 'ignorar':
                    target = node_bounds(node)
                    if target is not None:
                        tap(avd, target)
                        break
            continue
        if expected_version and not any(expected_version in n.get('text', '') for n in tree.iter('node')):
            time.sleep(1)
            continue
        for node in tree.iter('node'):
            if node.get('package') not in packages or node.get('enabled') != 'true' or not predicate(node):
                continue
            target = node_bounds(node)
            if target is not None:
                return target
        time.sleep(1)
    return None


def node_bounds(node):
    coords = re.fullmatch(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]', node.get('bounds', ''))
    return tuple(map(int, coords.groups())) if coords else None


def await_button(avd, packages, labels, *, expected_version=None, timeout=90):
    result = await_match(avd, packages, lambda node: node.get('text', '').strip().casefold() in labels,
                         expected_version=expected_version, timeout=timeout)
    if result is None:
        raise release.ReleaseError(f'Não apareceu o botão esperado em {sorted(packages)}: {sorted(labels)}.')
    return result


def tap(avd, bounds):
    left, top, right, bottom = bounds
    avd.shell('input', 'tap', str((left + right) // 2), str((top + bottom) // 2))


def open_update_from_settings(avd):
    for resource in ('nav_settings', 'settings_search'):
        target = await_match(avd, {PACKAGE_NAME}, lambda node: node.get('resource-id', '').endswith(f':id/{resource}'),
                             timeout=35)
        if target is None:
            raise release.ReleaseError(f'Não foi encontrado o controlo {resource} nas Definições.')
        tap(avd, target)
    avd.shell('input', 'text', 'Procurar')
    tap(avd, await_button(avd, {PACKAGE_NAME}, {'procurar atualizações'}, timeout=35))


def exercise(avd, baseline_apk, baseline, candidate, bundle, directory):
    apk = bundle / release.APK_NAME
    expected_digest = hashlib.sha256(apk.read_bytes()).hexdigest()
    avd.prepare()
    avd.install(baseline_apk)
    avd.seed(directory)
    owner = avd.owner()
    avd.assert_state(baseline, owner)
    avd.shell('appops', 'set', PACKAGE_NAME, 'REQUEST_INSTALL_PACKAGES', 'allow')
    avd.shell('cmd', 'connectivity', 'airplane-mode', 'disable')
    avd.shell('svc', 'wifi', 'enable')
    avd.shell('svc', 'data', 'enable')
    avd.launch()

    labels = {'atualizar', 'instalar'}
    print(f'{baseline.name} instalada com os dois perfis e dados de teste.', flush=True)
    profile = await_match(
        avd, {PACKAGE_NAME},
        lambda node: node.get('resource-id') == 'android:id/text1'
        and node.get('text', '').strip().casefold().endswith('perfil de teste'),
        timeout=12,
    )
    if profile is not None:
        tap(avd, profile)
        print('Perfil de teste confirmado no seletor inicial.', flush=True)
    notice = await_match(avd, {PACKAGE_NAME}, lambda node: node.get('text', '').strip().casefold() in labels,
                         expected_version=candidate.name, timeout=20)
    if notice is None:
        open_update_from_settings(avd)
        notice = await_button(avd, {PACKAGE_NAME}, labels, expected_version=candidate.name, timeout=60)
    print(f'{candidate.name} anunciada pela aplicação.', flush=True)
    tap(avd, notice)
    confirm = await_button(avd, INSTALLERS, {'update', 'install', 'instalar', 'atualizar'}, timeout=120)
    if baseline.code == 135:
        staged = f'{DATA}/cache/updates/update-{candidate.code}.apk'
    else:
        staged = f'{DATA}/cache/signed-updates/update-{candidate.code}-{expected_digest}.apk'
    observed = avd.shell('sha256sum', staged).split()[0]
    if observed != expected_digest:
        raise release.ReleaseError('O APK preparado pela aplicação não corresponde ao candidato autenticado.')
    print('APK transferido e SHA-256 confirmado junto do instalador Android.', flush=True)
    tap(avd, confirm)
    deadline = time.monotonic() + 60
    while time.monotonic() < deadline:
        if avd.version() == (candidate.code, candidate.name):
            break
        time.sleep(1)
    installed = avd.version()
    print(f'Package Manager: {installed[1]}, código {installed[0]}.', flush=True)
    done = await_match(avd, INSTALLERS, lambda node: node.get('text', '').strip().casefold()
                       in {'done', 'concluído', 'ok'}, timeout=15)
    if done is not None:
        tap(avd, done)
    assert_preserved(avd, candidate, owner)
    avd.launch()
    avd.stop()
    assert_preserved(avd, candidate, owner)


def assert_preserved(avd, version, owner):
    # App replacement and CE storage relabelling can briefly overlap.
    for attempt in range(5):
        try:
            avd.assert_state(version, owner)
            return
        except release.ReleaseError:
            if attempt == 4:
                raise
            time.sleep(2)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--serial', required=True)
    parser.add_argument('--baseline', required=True, type=Path, help='APK Android assinado de referência')
    parser.add_argument('--bundle', required=True, type=Path, help='Artefacto assinado Stable descompactado')
    parser.add_argument('--config', default=release.DEFAULT_CONFIG, type=Path)
    parser.add_argument('--commit', default=SIGNED_COMMIT)
    parser.add_argument('--build-tools', type=Path)
    sdk = os.environ.get('ANDROID_HOME') or os.environ.get('ANDROID_SDK_ROOT')
    parser.add_argument('--adb', default=str(Path(sdk) / 'platform-tools' / 'adb') if sdk else which('adb') or 'adb')
    args = parser.parse_args()
    config = release.read_config(args.config)
    baseline, candidate = verify_pair(args.baseline, args.bundle / release.APK_NAME, config, 'stable', args.build_tools)
    if BASELINES.get(baseline.code) != hashlib.sha256(args.baseline.read_bytes()).hexdigest():
        raise release.ReleaseError('O APK de origem não é uma das referências aprovadas para testar atualização.')
    release.validate(config, SimpleNamespace(bundle=args.bundle, channel='stable', commit=args.commit,
                     certificate=release.TRUSTED_CERTIFICATE, build_tools=args.build_tools, published_roku=[]))
    check_live(args.bundle, candidate, args.commit)
    avd = TestAvd(args.serial, args.adb)
    with tempfile.TemporaryDirectory() as directory:
        try:
            exercise(avd, args.baseline, baseline, candidate, args.bundle, Path(directory))
        except release.ReleaseError:
            diagnostics = Path('migration')
            diagnostics.mkdir(exist_ok=True)
            for name, cmd in [('screen.png', ('exec-out', 'screencap', '-p')),
                              ('activities.txt', ('shell', 'dumpsys', 'activity', 'activities')),
                              ('network.txt', ('shell', 'dumpsys', 'connectivity')),
                              ('package.txt', ('shell', 'dumpsys', 'package', PACKAGE_NAME)),
                              ('logcat.txt', ('logcat', '-d', '-t', '900'))]:
                try:
                    (diagnostics / name).write_bytes(avd.adb(*cmd))
                except release.ReleaseError:
                    pass
            raise
    print(f'Stable: instalação pela aplicação {baseline.name} → {candidate.name} e dados preservados.')


if __name__ == '__main__':
    try:
        main()
    except (release.ReleaseError, URLError) as error:
        raise SystemExit(str(error))
