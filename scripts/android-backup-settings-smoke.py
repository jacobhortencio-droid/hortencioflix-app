#!/usr/bin/env python3
"""Exercise Android's settings and document picker with synthetic backups."""

import argparse
import json
from pathlib import Path
import re
import runpy
import shlex
import tempfile
import time
from xml.etree import ElementTree as ET


def main():
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("--serial", required=True)
    cli.add_argument("--output", required=True, type=Path)
    args = cli.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    common = runpy.run_path(str(Path(__file__).with_name("android-catalog-smoke.py")))
    phone = common["MobileEmulator"](args.serial, args.output)
    package = common["PACKAGE"]
    activity = common["ACTIVITY_PREFIX"]
    prefs = common["PREFS_FILE"]

    def backup(language):
        return json.dumps({"app": "hortencioflix", "v": 1, "prefs": {"audioLang": language}}, separators=(",", ":"))

    def menu(choice):
        phone.tap(phone.await_node(None, "Cópia de segurança"))
        phone.tap(phone.await_node(None, choice, contains=True))

    def assert_language(expected):
        for _ in range(20):
            xml = phone.run_as_app(f"if [ -s {prefs} ]; then cat {prefs}; fi")
            try:
                observed = ET.fromstring(xml).findtext("./string[@name='audioLang']")
                if observed == expected:
                    return
            except ET.ParseError:
                pass
            time.sleep(0.5)
        raise RuntimeError("The settings restore did not persist the expected preference.")

    with phone.temporary_preferences({"profile": "main", "profiles": "[]", "askedNotif": "1", "audioLang": "por"}):
        phone.shell("input keyevent KEYCODE_WAKEUP; wm dismiss-keyguard")
        phone.shell(f"am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n {activity}MainActivity")
        phone.tap(phone.await_node("nav_settings"))
        phone.tap(phone.await_node("settings_search"))
        phone.shell("input text copia")
        phone.await_node(None, "Cópia de segurança")
        phone.shell("input keyevent KEYCODE_BACK")
        phone.await_node("settings_search", "copia")
        menu("Colar texto")
        phone.await_node("button1", "RESTAURAR")
        field = phone.await_node(None, "Cola aqui o conteúdo do ficheiro JSON")
        phone.tap(field)
        phone.await_node(None, "Cola aqui o conteúdo do ficheiro JSON", focused=True)
        phone.shell(f"input text {shlex.quote(backup('eng'))}")
        phone.await_node(None, backup("eng"), evidence="backup-paste")
        phone.tap(phone.await_node("button1", "RESTAURAR"))
        assert_language("eng")
        print("Android Settings: pasted a legacy backup and restored the audio preference.", flush=True)

        with tempfile.TemporaryDirectory(prefix="hf-android-backup-fixture-") as directory:
            test_file = Path(directory) / "hortencioflix-fixture.json"
            test_file.write_text(backup("fra"))
            phone.shell("mkdir -p /sdcard/Download")
            phone.adb("push", str(test_file), f"/sdcard/Download/{test_file.name}")
            menu("Restaurar de um ficheiro")
            try:
                file_node = phone.await_node(None, test_file.name, timeout=6)
            except RuntimeError:
                toolbar = phone.await_node("toolbar")
                window = ET.parse(args.output / "last-window.xml")
                roots = next((n for n in window.iter("node") if "show roots" in n.get("content-desc", "").lower()), None)
                if roots is not None:
                    phone.tap(roots)
                else:
                    left, top, _, bottom = map(int, re.findall(r"d+", toolbar.attrib["bounds"]))
                    phone.shell(f"input tap {left + (bottom - top) // 2} {(top + bottom) // 2}")
                phone.tap(phone.await_node(None, "Downloads"))
                file_node = phone.await_node(None, test_file.name, evidence="backup-file")
            phone.tap(file_node)
            assert_language("fra")
            print("Android Settings: restored a backup through the system document picker.", flush=True)
        phone.shell(f"am force-stop {package}")


if __name__ == "__main__":
    main()
