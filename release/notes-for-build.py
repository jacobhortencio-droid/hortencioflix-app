"""Render the bundled version history for a signed distribution."""
import json
import pathlib
import sys

channel, commit, branch, destination = sys.argv[1:]
root = pathlib.Path(__file__).resolve().parent
config = dict(line.split("=", 1) for line in (root / "versions.properties").read_text().splitlines() if line)
code = int(config[f"android.{channel}.versionCode"])
version = config[f"android.{channel}.versionName"]
notes = json.loads((root / "notes/history.json").read_text(encoding="utf-8"))
entry, = [note for note in notes if (note["channel"], note["version"], note["versionCode"]) == (channel, version, code)]
details = [
    f"# Hortêncioflix {version}", "", *[f"- {change}" for change in entry["changes"]],
    "", f"- Android {version}, versionCode {code}, assinatura de produção.",
    f"- Roku {config['roku.version']}, pacote para instalação manual.",
    f"- Canal {channel}. Commit `{commit}` no ramo `{branch}`.",
    "- CI de distribuição verificou Kotlin, testes de release, lint Android e a estrutura do ZIP Roku.",
    "- APK e ZIP acompanhados de manifesto autenticado e SHA-256.",
    "- Validação em dispositivos físicos e certificação Roku fora desta execução.",
]
out = pathlib.Path(destination)
(out / "release-notes.md").write_text("\n".join(details) + "\n", encoding="utf-8")
(out / "version.txt").write_text(version + "\n", encoding="utf-8")
(out / "roku-version.txt").write_text(config["roku.version"] + "\n", encoding="utf-8")
