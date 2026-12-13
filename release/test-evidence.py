"""Identify the bytes produced by the unsigned publication-free validation workflow."""
import hashlib
import json
import os
import pathlib
import re
import subprocess
import sys
import zipfile

platform, directory = sys.argv[1:]
out = pathlib.Path(directory)
config = dict(line.split("=", 1) for line in (pathlib.Path(__file__).parent / "versions.properties").read_text().splitlines() if line)
commit = subprocess.check_output(["git", "rev-parse", "HEAD"], text=True).strip()
branch = os.environ.get("GITHUB_HEAD_REF") or os.environ.get("GITHUB_REF_NAME") or subprocess.check_output(
    ["git", "rev-parse", "--abbrev-ref", "HEAD"], text=True
).strip()
if platform == "android":
    artifact = out / "Hortencioflix-android-debug.apk"
    text = (out / "apk-metadata.txt").read_text(encoding="utf-8")
    match = re.search(r"^package: name='([^']+)' versionCode='([0-9]+)' versionName='([^']+)'", text, re.M)
    if match is None or match.groups() != (
        config["android.packageName"] + ".debug", config["android.debug.versionCode"], config["android.debug.versionName"]
    ):
        raise SystemExit("O APK debug não corresponde à configuração versionada.")
    extra = {"packageName": match[1], "versionCode": int(match[2]), "version": match[3], "signing": "android-debug"}
    checks = ["Android JVM unit tests", "Android lint", "APK signature and alignment"]
    limitations = ["Test certificate", "Emulator evidence belongs to the smoke jobs"]
elif platform == "roku":
    artifact = out / "Hortencioflix-roku.zip"
    with zipfile.ZipFile(artifact) as archive:
        lines = dict(line.split("=", 1) for line in archive.read("manifest").decode("utf-8").splitlines() if "=" in line)
    version = ".".join(lines[field + "_version"] for field in ("major", "minor", "build"))
    if version != config["roku.version"]:
        raise SystemExit("O manifesto Roku não corresponde à configuração versionada.")
    extra = {"version": version, "signing": "unsigned-sideload"}
    checks = ["BrighterScript static validation", "ZIP integrity and package layout"]
    limitations = ["Physical Roku and store certification pending"]
else:
    raise SystemExit("Plataforma inválida")
with artifact.open("rb") as data:
    digest = hashlib.file_digest(data, "sha256").hexdigest()
record = {
    "channel": "debug",
    "platform": platform,
    "branch": branch,
    "commit": commit,
    "file": artifact.name,
    "sha256": digest,
    "checks": checks,
    "limitations": limitations,
    **extra,
}
(out / "evidence.json").write_text(json.dumps(record, indent=2) + "\n")
