#!/usr/bin/env python3
"""Validate release identity and sign the manifest consumed by Hortêncioflix."""

import argparse
import base64
from dataclasses import dataclass
import hashlib
import json
import os
from pathlib import Path
import re
import stat
import subprocess
import tempfile
from zipfile import BadZipFile, ZipFile


DEFAULT_CONFIG = Path(__file__).resolve().parents[1] / 'release' / 'versions.properties'
PACKAGE_NAME = 'com.hortencioflix.tv'
APK_NAME = 'Hortencioflix-android.apk'
ROKU_NAME = 'Hortencioflix-roku.zip'
CHANNELS = ('debug', 'beta', 'stable')
PUBLISHABLE = ('beta', 'stable')
SHA256 = re.compile('[0-9a-f]{64}')
VERSION = re.compile(r'(?:0|[1-9][0-9]{0,8})(?:\.(?:0|[1-9][0-9]{0,8})){2}')
VERSION_FIELDS = ('major_version', 'minor_version', 'build_version')
EXPECTED_KEYS = {'roku.version', 'android.packageName', 'android.signerSha256', 'android.distributedFloor'}
for channel in CHANNELS:
    EXPECTED_KEYS.update((f'android.{channel}.versionCode', f'android.{channel}.versionName'))


class ReleaseError(Exception):
    pass


@dataclass(frozen=True)
class AndroidVersion:
    code: int
    name: str


@dataclass(frozen=True)
class RokuArchive:
    version: str
    files: dict[str, str]


@dataclass(frozen=True)
class ReleaseConfig:
    android: dict[str, AndroidVersion]
    roku: str
    signer_sha256: str
    distributed_floor: int


def version_code(value):
    if not re.fullmatch('[1-9][0-9]{0,9}', value) or int(value) > 2_100_000_000:
        raise ReleaseError(f'versionCode inválido ({value!r}).')
    return int(value)


def version_tuple(value):
    if not VERSION.fullmatch(value):
        raise ReleaseError(f'Versão Roku inválida ({value!r}).')
    return tuple(map(int, value.split('.')))


def read_config(path):
    values = {}
    for line in path.read_text(encoding='utf-8').splitlines():
        if not line.strip() or line.lstrip().startswith('#'):
            continue
        key, sep, value = map(str.strip, line.partition('='))
        if not sep or key not in EXPECTED_KEYS or key in values:
            raise ReleaseError(f'Chave de versão desconhecida, duplicada ou inválida ({key!r}).')
        values[key] = value
    missing = EXPECTED_KEYS - values.keys()
    if missing:
        raise ReleaseError(f'Chaves de versão em falta ({", ".join(sorted(missing))}).')
    if values['android.packageName'] != PACKAGE_NAME:
        raise ReleaseError('O applicationId difere do identificador original.')
    if not SHA256.fullmatch(values['android.signerSha256']):
        raise ReleaseError('Fingerprint SHA-256 do certificado inválido.')

    versions = {}
    for channel in CHANNELS:
        code = version_code(values[f'android.{channel}.versionCode'])
        name = values[f'android.{channel}.versionName']
        if channel == 'stable':
            base = name
        else:
            suffix = f'-{channel}'
            base = name.removesuffix(suffix) if name.endswith(suffix) else ''
        if not VERSION.fullmatch(base):
            raise ReleaseError(f'versionName inválido para o canal {channel} ({name!r}).')
        versions[channel] = AndroidVersion(code, name)
    if versions['beta'].code == versions['stable'].code:
        raise ReleaseError('Os canais beta e estável partilham o applicationId e exigem códigos distintos.')
    roku = values['roku.version']
    version_tuple(roku)
    return ReleaseConfig(versions, roku, values['android.signerSha256'], version_code(values['android.distributedFloor']))


def check_progress(config, channel, published_codes, published_roku_versions):
    if not published_codes:
        raise ReleaseError('É necessário medir pelo menos um versionCode já distribuído.')
    floor = max(config.distributed_floor, *map(version_code, published_codes))
    code = config.android[channel].code
    if code <= floor:
        raise ReleaseError(f'O versionCode {code} tem de ser superior ao maior já distribuído ({floor}).')
    for version in published_roku_versions:
        if version_tuple(config.roku) < version_tuple(version):
            raise ReleaseError(f'A versão Roku {config.roku} é inferior à versão distribuída {version}.')


def stream_sha256(stream):
    digest = hashlib.sha256()
    for data in iter(lambda: stream.read(65536), b''):
        digest.update(data)
    return digest.hexdigest()


def file_metadata(path, filename):
    with path.open('rb') as stream:
        return {'file': filename, 'sha256': stream_sha256(stream), 'size': os.fstat(stream.fileno()).st_size}


def manifest_roku_version(data):
    entries = {}
    for line in data.decode('utf-8-sig').splitlines():
        key, _, value = map(str.strip, line.partition('='))
        if key in VERSION_FIELDS:
            if key in entries or not re.fullmatch('0|[1-9][0-9]{0,8}', value):
                raise ReleaseError(f'Campo de versão Roku inválido ({key}).')
            entries[key] = value
    if not all(key in entries for key in VERSION_FIELDS):
        raise ReleaseError('Faltam campos de versão no manifesto Roku.')
    return '.'.join(entries[field] for field in VERSION_FIELDS)


def inspect_roku(path):
    try:
        with ZipFile(path) as archive:
            entries, files = set(), {}
            for entry in archive.infolist():
                name = entry.filename.removesuffix('/')
                if ('\\' in name or name in entries or entry.orig_filename != entry.filename
                        or any(part in ('', '.', '..') for part in name.split('/'))
                        or stat.S_ISLNK(entry.external_attr >> 16)):
                    raise ReleaseError(f'Entrada Roku inválida ou duplicada ({entry.filename!r}).')
                entries.add(name)
                if name.casefold() == 'source/seed.json':
                    raise ReleaseError('O ZIP Roku contém configurações pessoais.')
                if not entry.is_dir():
                    with archive.open(entry) as stream:
                        files[name] = stream_sha256(stream)
            if 'manifest' not in files or 'source/main.brs' not in files:
                raise ReleaseError('O ZIP Roku não contém o manifesto ou o script de arranque.')
            if archive.getinfo('manifest').file_size > 65536:
                raise ReleaseError('O manifesto Roku excede 64 KiB.')
            return RokuArchive(manifest_roku_version(archive.read('manifest')), files)
    except (BadZipFile, UnicodeDecodeError, RuntimeError, NotImplementedError) as error:
        raise ReleaseError(f'Não foi possível validar o ZIP Roku ({path.name}).') from error


def check_roku_contents(candidate, published):
    if version_tuple(candidate.version) < version_tuple(published.version):
        raise ReleaseError(f'A versão Roku {candidate.version} é inferior à versão distribuída {published.version}.')
    if candidate.version == published.version and candidate.files != published.files:
        raise ReleaseError(f'O ZIP Roku {candidate.version} difere do conteúdo já distribuído com a mesma versão.')


def android_tool(tool, build_tools):
    if build_tools is None:
        sdk = os.environ.get('ANDROID_HOME') or os.environ.get('ANDROID_SDK_ROOT')
        if sdk:
            build_tools = Path(sdk) / 'build-tools' / '34.0.0'
    return str(build_tools / tool) if build_tools else tool


def tool_output(args, description, stdin=None):
    try:
        return subprocess.run(args, input=stdin, stdout=subprocess.PIPE, stderr=subprocess.PIPE,
                              check=True).stdout.decode('utf-8')
    except (OSError, subprocess.CalledProcessError, UnicodeDecodeError) as error:
        raise ReleaseError(f'Falhou {description}.') from error


def verify_apk(path, build_tools, signer_sha256):
    badging = tool_output([android_tool('aapt', build_tools), 'dump', 'badging', str(path)],
                          'a leitura dos metadados APK')
    packages = re.findall(r"^package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'(?: |$)",
                          badging, re.MULTILINE)
    if len(packages) != 1 or packages[0][0] != PACKAGE_NAME:
        raise ReleaseError('O APK não corresponde ao applicationId original.')
    _, code, name = packages[0]
    signing = tool_output([android_tool('apksigner', build_tools), 'verify', '--print-certs', str(path)],
                          'a verificação da assinatura APK')
    signers = re.findall(r'^Signer #\d+ certificate SHA-256 digest: ([0-9a-fA-F]{64})$', signing, re.MULTILINE)
    if [signer.lower() for signer in signers] != [signer_sha256]:
        raise ReleaseError('O APK não está assinado exclusivamente com o certificado original.')
    return AndroidVersion(version_code(code), name)


def signed_envelope(payload, keystore, signer_sha256):
    if not os.environ.get('HF_KS_PASS'):
        raise ReleaseError('A palavra-passe HF_KS_PASS é necessária para assinar o manifesto.')
    raw = json.dumps(payload, ensure_ascii=False, sort_keys=True, separators=(',', ':')).encode('utf-8')
    signature = tool_output(['java', str(Path(__file__).with_name('SignRelease.java')),
                             str(keystore), signer_sha256], 'a assinatura do manifesto', stdin=raw).strip()
    try:
        if not base64.b64decode(signature, validate=True):
            raise ValueError('Assinatura vazia.')
    except ValueError as error:
        raise ReleaseError('A assinatura do manifesto veio num formato inválido.') from error
    return {'payload': base64.b64encode(raw).decode('ascii'), 'signature': signature}


def write_envelope(path, envelope):
    with tempfile.NamedTemporaryFile(dir=path.parent, mode='w', encoding='utf-8', delete=False) as output:
        temporary = Path(output.name)
        try:
            json.dump(envelope, output, separators=(',', ':'))
            output.write('\n')
            output.close()
            os.replace(temporary, path)
        finally:
            temporary.unlink(missing_ok=True)


def sign(config, args):
    check_progress(config, args.channel, args.published_code, args.published_roku_version)
    if not re.fullmatch('[0-9a-f]{40}', args.commit):
        raise ReleaseError('É necessário indicar o SHA completo do commit.')
    inputs = [args.config, args.apk, args.roku, args.keystore, *args.published_roku]
    if args.output.resolve() in {path.resolve() for path in inputs}:
        raise ReleaseError('A saída do manifesto coincide com um ficheiro de entrada.')
    android = config.android[args.channel]
    if verify_apk(args.apk, args.build_tools, config.signer_sha256) != android:
        raise ReleaseError('O versionName ou versionCode do APK não corresponde ao canal selecionado.')
    roku = inspect_roku(args.roku)
    if roku.version != config.roku:
        raise ReleaseError('A versão no ZIP Roku não corresponde à configuração.')
    published_roku = [inspect_roku(path) for path in args.published_roku]
    if roku.version in args.published_roku_version and not any(item.version == roku.version for item in published_roku):
        raise ReleaseError('Para voltar a publicar a mesma versão Roku, é necessário comparar o ZIP distribuído.')
    for published in published_roku:
        check_roku_contents(roku, published)

    payload = {
        'schema': 1,
        'channel': args.channel,
        'commit': args.commit,
        'android': {'version': android.name, 'versionCode': android.code, 'packageName': PACKAGE_NAME,
                    **file_metadata(args.apk, APK_NAME)},
        'roku': {'version': roku.version, **file_metadata(args.roku, ROKU_NAME)},
    }
    write_envelope(args.output, signed_envelope(payload, args.keystore, config.signer_sha256))


def get_config(config, args):
    android = config.android[args.channel]
    values = {
        'android_code': android.code,
        'android_version': android.name,
        'roku_version': config.roku,
        'package_name': PACKAGE_NAME,
        'signer_sha256': config.signer_sha256,
        'version_floor': config.distributed_floor,
    }
    if args.format == 'github':
        print('\n'.join(f'{key}={value}' for key, value in values.items()))
    else:
        print(json.dumps(values))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--config', type=Path, default=DEFAULT_CONFIG)
    commands = parser.add_subparsers(dest='command', required=True)
    setup = commands.add_parser('config')
    setup.add_argument('--channel', choices=CHANNELS, required=True)
    setup.add_argument('--format', choices=('github', 'json'), default='json')
    observe = commands.add_parser('observe')
    observe.add_argument('--apk', type=Path, required=True)
    observe.add_argument('--build-tools', type=Path)
    check = commands.add_parser('check')
    create = commands.add_parser('sign')
    for command in (check, create):
        command.add_argument('--channel', choices=PUBLISHABLE, required=True)
        command.add_argument('--published-code', action='append', default=[])
        command.add_argument('--published-roku-version', action='append', default=[])
    for name in ('apk', 'roku', 'keystore', 'output'):
        create.add_argument(f'--{name}', type=Path, required=True)
    create.add_argument('--commit', required=True)
    create.add_argument('--build-tools', type=Path)
    create.add_argument('--published-roku', type=Path, action='append', default=[])
    args = parser.parse_args()
    try:
        config = read_config(args.config)
        if args.command == 'config':
            get_config(config, args)
        elif args.command == 'observe':
            print(verify_apk(args.apk, args.build_tools, config.signer_sha256).code)
        elif args.command == 'check':
            check_progress(config, args.channel, args.published_code, args.published_roku_version)
        else:
            sign(config, args)
    except (ReleaseError, OSError, UnicodeError) as error:
        parser.exit(1, f'{error}\n')


if __name__ == '__main__':
    main()
