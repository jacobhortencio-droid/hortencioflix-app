#!/usr/bin/env python3
"""Install a signed test update through the app on an offline disposable Android AVD."""

import argparse
import hashlib
import os
from pathlib import Path
import re
import tempfile
import time
import xml.etree.ElementTree as ET

from android_migration import DATA, PACKAGE_NAME, TestAvd, release, verify_pair

INSTALLERS = {
    'com.android.packageinstaller', 'com.google.android.packageinstaller',
    'com.android.permissioncontroller', 'com.google.android.permissioncontroller',
}
CONFIRM = {'install', 'update', 'instalar', 'atualizar'}
DIAGNOSTICS = Path('migration')


def tap(avd, node):
    bounds = re.fullmatch(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]', node.get('bounds', ''))
    if bounds is None:
        raise release.ReleaseError('O controlo Android não indicou coordenadas.')
    left, top, right, bottom = map(int, bounds.groups())
    avd.shell('input', 'tap', (left + right) // 2, (top + bottom) // 2)


def select(avd, packages, labels, *, version=None, timeout=60):
    window = '/data/local/tmp/hf-isolated-update.xml'
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        try:
            avd.shell('rm', '-f', window)
            avd.shell('uiautomator', 'dump', window)
            raw = avd.adb('exec-out', 'cat', window)
            nodes = list(ET.fromstring(raw).iter('node'))
        except (release.ReleaseError, ET.ParseError):
            continue
        (DIAGNOSTICS / 'last-window.xml').write_bytes(raw)
        if version:
            profile = next((node for node in nodes if node.get('package') == PACKAGE_NAME
                            and node.get('resource-id') == 'android:id/text1'
                            and node.get('text', '').casefold().endswith('perfil de teste')), None)
            if profile is not None:
                tap(avd, profile)
                continue
            if not any(version in node.get('text', '') for node in nodes):
                time.sleep(1)
                continue
        for node in nodes:
            if (node.get('package') in packages and node.get('enabled') == 'true'
                    and node.get('text', '').strip().casefold() in labels):
                return node
        time.sleep(1)
    return None


def confirm(avd, packages, labels, **options):
    node = select(avd, packages, labels, **options)
    if node is None:
        raise release.ReleaseError(f'Não apareceu a confirmação esperada: {sorted(labels)}.')
    return node


def assert_preserved(avd, candidate, owner):
    # The installer can complete just before Android finishes relabelling CE data.
    for attempt in range(5):
        try:
            avd.assert_state(candidate, owner)
            return
        except (release.ReleaseError, ET.ParseError):
            if attempt == 4:
                raise
            time.sleep(2)


def exercise(avd, args, baseline, candidate, directory):
    avd.prepare()
    avd.install(args.baseline)
    avd.seed(directory)
    owner = avd.owner()
    avd.assert_state(baseline, owner)
    avd.shell('appops', 'set', PACKAGE_NAME, 'REQUEST_INSTALL_PACKAGES', 'allow')
    avd.adb('install', '-t', args.instrumentation, timeout=180)
    result = avd.adb('shell', 'am', 'instrument', '-w', '-r', '-e', 'cycle', 'true',
                     f'{PACKAGE_NAME}.test/{PACKAGE_NAME}.ReleaseManifestInstrumentation', timeout=180)
    (DIAGNOSTICS / 'isolated-update-runtime.txt').write_bytes(result)
    lines = result.splitlines()
    markers = {b'PASS_ANDROID_UPDATE_CYCLE', b'INSTRUMENTATION_RESULT: stream=PASS_ANDROID_UPDATE_CYCLE'}
    if markers.isdisjoint(lines) or b'INSTRUMENTATION_CODE: -1' not in lines:
        raise release.ReleaseError(f'Falhou o teste Android da transferência: {result.decode(errors="replace")}')

    avd.launch()
    tap(avd, confirm(avd, {PACKAGE_NAME}, CONFIRM, version=candidate.name))
    install = confirm(avd, INSTALLERS, CONFIRM)
    with args.candidate.open('rb') as stream:
        digest = hashlib.file_digest(stream, 'sha256').hexdigest()
    staged = f'{DATA}/cache/signed-updates/update-{candidate.code}-{digest}.apk'
    if avd.shell('sha256sum', staged).split()[0] != digest:
        raise release.ReleaseError('O instalador recebeu um APK com SHA-256 diferente do candidato.')
    tap(avd, install)

    deadline = time.monotonic() + 60
    while time.monotonic() < deadline:
        if avd.version() == (candidate.code, candidate.name):
            break
        time.sleep(1)
    done = select(avd, INSTALLERS, {'done', 'concluído', 'ok'}, timeout=10)
    if done is not None:
        tap(avd, done)
    assert_preserved(avd, candidate, owner)
    avd.launch()
    avd.stop()
    assert_preserved(avd, candidate, owner)
    avd.install(args.baseline, update=True, expected_failure='INSTALL_FAILED_VERSION_DOWNGRADE')
    avd.assert_state(candidate, owner)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--serial', required=True)
    for name in ('baseline', 'candidate', 'instrumentation', 'config'):
        parser.add_argument('--' + name, type=Path, required=True)
    args = parser.parse_args()
    config = release.read_config(args.config)
    baseline, candidate = verify_pair(args.baseline, args.candidate, config, 'stable', None)
    if baseline != release.read_config(release.DEFAULT_CONFIG).android['stable']:
        raise release.ReleaseError('O APK inicial difere do candidato Stable deste workflow.')
    avd = TestAvd(args.serial, str(Path(os.environ['ANDROID_HOME']) / 'platform-tools' / 'adb'))
    DIAGNOSTICS.mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory() as directory:
        try:
            exercise(avd, args, baseline, candidate, Path(directory))
        except (release.ReleaseError, ET.ParseError):
            for name, command in (
                ('screen.png', ('exec-out', 'screencap', '-p')),
                ('logcat.txt', ('logcat', '-d', '-t', '600')),
            ):
                try:
                    (DIAGNOSTICS / name).write_bytes(avd.adb(*command))
                except release.ReleaseError:
                    pass
            raise
    report = (
        f'{baseline.name} → {candidate.name} no emulador Android. '
        'Descoberta e manifesto autenticado, retoma HTTP 206, SHA-256, certificado original, '
        'instalação na interface, dados preservados e downgrade recusado.\n'
    )
    (DIAGNOSTICS / 'isolated-update-result.txt').write_text(report, encoding='utf-8')
    print(report, end='')


if __name__ == '__main__':
    try:
        main()
    except (release.ReleaseError, ET.ParseError) as error:
        raise SystemExit(str(error))
