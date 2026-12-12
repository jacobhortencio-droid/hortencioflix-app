#!/usr/bin/env python3
"""Check catalogue availability on a disposable Android mobile emulator with the debug APK installed."""

import argparse
import contextlib
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json
from pathlib import Path
import re
import shlex
import shutil
import struct
import subprocess
import tempfile
import threading
import time
from urllib.parse import unquote, urlsplit
import xml.etree.ElementTree as ET


PACKAGE = "com.hortencioflix.tv.debug"
ACTIVITY_PREFIX = f"{PACKAGE}/com.hortencioflix.tv.ui."
PREFS_FILE = "shared_prefs/hortencioflix.xml"
TREE_FILE = "/data/local/tmp/hortencioflix-catalog-window.xml"
HOST = "10.0.2.2"
TITLES = {
    "metadata": "Teste Catálogo Sem Fontes",
    "playable": "Teste Catálogo Com Vídeo",
    "offline": "Teste Catálogo Servidor Indisponível",
}


def generate_video(path):
    # The player's movie probe requires at least 60 MiB. Use constant-rate H.264 for a repeatable test.
    subprocess.run(
        [
            "ffmpeg", "-hide_banner", "-loglevel", "error", "-nostdin",
            "-f", "lavfi", "-i", "color=c=0x29ee3a:s=320x180:r=12", "-t", "135",
            "-c:v", "libx264", "-threads", "2", "-preset", "ultrafast",
            "-pix_fmt", "yuv420p", "-b:v", "4M", "-minrate", "4M", "-maxrate", "4M",
            "-bufsize", "4M", "-x264-params", "nal-hrd=cbr:force-cfr=1", "-movflags", "+faststart", str(path),
        ],
        check=True,
        timeout=90,
    )
    if path.stat().st_size < 60 * 1024 * 1024:
        raise RuntimeError("The generated movie falls below the player probe's size threshold.")


class FixtureHandler(BaseHTTPRequestHandler):
    def send_json(self, value, status=200):
        payload = json.dumps(value, ensure_ascii=False).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(payload)))
        self.end_headers()
        if self.command != "HEAD":
            self.wfile.write(payload)

    def do_HEAD(self):
        self.do_GET()

    def do_GET(self):
        path = unquote(urlsplit(self.path).path)
        if path == "/test.mp4":
            self.serve_video()
            return

        provider, _, endpoint = path.lstrip("/").partition("/")
        if provider not in TITLES:
            self.send_error(404)
            return
        title_id = f"hf-test-{provider}"
        title = {"type": "movie", "id": title_id, "name": TITLES[provider]}
        if endpoint == "manifest.json":
            resources = ["catalog", "meta", "subtitles"]
            if provider != "metadata":
                resources.append("stream")
            self.send_json({
                "id": f"org.example.hortencioflix.fixture.{provider}",
                "version": "1.0.0",
                "name": TITLES[provider],
                "types": ["movie"],
                "idPrefixes": [title_id],
                "resources": resources,
                "catalogs": [{
                    "type": "movie",
                    "id": "demo",
                    "name": "Catálogo de validação",
                    "extra": [{"name": "search"}],
                }],
            })
        elif endpoint == "catalog/movie/demo.json" or endpoint.startswith("catalog/movie/demo/search="):
            self.send_json({"metas": [title]})
        elif endpoint == f"meta/movie/{title_id}.json":
            self.send_json({"meta": title})
        elif endpoint == f"subtitles/movie/{title_id}.json":
            self.send_json({"subtitles": []})
        elif endpoint == f"stream/movie/{title_id}.json" and provider == "playable":
            self.send_json({"streams": [{
                "name": "Fixture H.264",
                "title": "Fixture H.264",
                "url": f"http://{HOST}:{self.server.server_port}/test.mp4",
            }]})
        elif endpoint == f"stream/movie/{title_id}.json" and provider == "offline":
            self.send_json({"error": "Indisponibilidade de teste"}, 503)
        else:
            self.send_error(404)

    def serve_video(self):
        size = self.server.video.stat().st_size
        requested = self.headers.get("Range")
        match = re.fullmatch(r"bytes=(\d+)-(\d*)", requested or "")
        if requested and not match:
            self.send_error(416)
            return
        start = int(match[1]) if match else 0
        end = min(int(match[2]), size - 1) if match and match[2] else size - 1
        if start > end:
            self.send_error(416)
            return
        self.send_response(206 if match else 200)
        self.send_header("Content-Type", "video/mp4")
        self.send_header("Accept-Ranges", "bytes")
        self.send_header("Content-Length", str(end - start + 1))
        if match:
            self.send_header("Content-Range", f"bytes {start}-{end}/{size}")
        self.end_headers()
        if self.command == "HEAD":
            return
        with self.server.video.open("rb") as video:
            video.seek(start)
            remaining = end - start + 1
            with contextlib.suppress(BrokenPipeError, ConnectionResetError):
                while remaining:
                    chunk = video.read(min(remaining, 64 * 1024))
                    self.wfile.write(chunk)
                    remaining -= len(chunk)


@contextlib.contextmanager
def serve_fixture(video):
    with ThreadingHTTPServer(("127.0.0.1", 0), FixtureHandler) as server:
        server.video = video
        listener = threading.Thread(target=server.serve_forever, daemon=True)
        listener.start()
        try:
            yield server.server_port
        finally:
            server.shutdown()
            listener.join()


class MobileEmulator:
    def __init__(self, serial, output):
        if not re.fullmatch(r"emulator-\d+", serial):
            raise RuntimeError("Use a disposable Android emulator serial (emulator-NNNN).")
        self.adb_prefix = ["adb", "-s", serial]
        self.output = output
        if self.shell("getprop ro.kernel.qemu").strip() != "1":
            raise RuntimeError("ADB did not identify an Android emulator.")
        if "android.software.leanback" in self.shell("pm list features"):
            raise RuntimeError("This scenario uses the Android mobile catalogue layout.")

    def adb(self, *args, data=None):
        return subprocess.run(
            [*self.adb_prefix, *args], check=True, input=data, stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=25,
        ).stdout

    def shell(self, command):
        return self.adb("shell", "-T", command).decode()

    def run_as_app(self, command, data=None):
        return self.adb("shell", "-T", f"run-as {PACKAGE} sh -c {shlex.quote(command)}", data=data)

    @contextlib.contextmanager
    def confirmed_fullscreen(self):
        # Android's one-time immersive tutorial dims the rendered pixels on fresh AVDs.
        setting = "immersive_mode_confirmations"
        original = self.shell(f"settings get secure {setting}").strip()
        self.shell(f"settings put secure {setting} confirmed")
        try:
            yield
        finally:
            if original == "null":
                self.shell(f"settings delete secure {setting}")
            else:
                self.shell(f"settings put secure {setting} {shlex.quote(original)}")

    @contextlib.contextmanager
    def temporary_addons(self, port):
        self.shell(f"am force-stop {PACKAGE}")
        original = self.run_as_app(f"if [ -f {PREFS_FILE} ]; then cat {PREFS_FILE}; fi")
        prefs = ET.fromstring(original) if original else ET.Element("map")
        overrides = {
            "addons": json.dumps([f"http://{HOST}:{port}/{name}" for name in TITLES]),
            "stremioAddons": "[]",
            "disabledAddons": "[]",
            "askedNotif": "1",
            "curatorOn": "0",
            "ptMeta": "0",
            "restoreSession": "0",
            "subLang": "off",
        }
        for name, value in overrides.items():
            for old in prefs.findall(f"./*[@name='{name}']"):
                prefs.remove(old)
            ET.SubElement(prefs, "string", name=name).text = value
        seed = ET.tostring(prefs, encoding="utf-8", xml_declaration=True)
        self.run_as_app(f"mkdir -p shared_prefs && cat > {PREFS_FILE}", data=seed)
        try:
            yield
        finally:
            self.shell(f"am force-stop {PACKAGE}")
            if original:
                self.run_as_app(f"cat > {PREFS_FILE}", data=original)
            else:
                self.run_as_app(f"rm -f {PREFS_FILE}")

    def await_node(self, resource, text=None, *, prefix=False, evidence=None, timeout=45):
        deadline = time.monotonic() + timeout
        while time.monotonic() < deadline:
            try:
                self.shell(f"rm -f {TREE_FILE}; uiautomator dump {TREE_FILE}")
                raw = self.adb("exec-out", "cat", TREE_FILE)
                tree = ET.fromstring(raw)
            except (subprocess.CalledProcessError, ET.ParseError):
                time.sleep(0.5)
                continue
            (self.output / "last-window.xml").write_bytes(raw)
            for node in tree.iter("node"):
                resource_id = node.get("resource-id", "")
                if resource_id == "android:id/aerr_wait":
                    raise RuntimeError("Android displayed an application-not-responding dialog.")
                if not resource_id.endswith(f":id/{resource}"):
                    continue
                shown = node.get("text", "")
                if text is None or (shown.startswith(text) if prefix else shown == text):
                    if evidence:
                        (self.output / f"{evidence}.xml").write_bytes(raw)
                        self.capture(evidence)
                    return node
            time.sleep(0.5)
        raise RuntimeError(f"Timed out waiting for {resource!r} with text {text!r}.")

    def tap(self, node):
        coordinates = re.findall(r"\d+", node.attrib["bounds"])
        left, top, right, bottom = map(int, coordinates)
        self.shell(f"input tap {(left + right) // 2} {(top + bottom) // 2}")

    def capture(self, name):
        png = self.adb("exec-out", "screencap", "-p")
        (self.output / f"{name}.png").write_bytes(png)
        return png

    def screen_size(self):
        # wm size reports the natural orientation even when the player rotates.
        return struct.unpack(">II", self.adb("exec-out", "screencap", "-p")[16:24])

    def foreground(self, activity):
        target = ACTIVITY_PREFIX + activity
        lines = self.shell("dumpsys activity activities").splitlines()
        return any(target in line and ("topResumedActivity" in line or "mResumedActivity" in line) for line in lines)

    def await_video_frame(self):
        deadline = time.monotonic() + 55
        while time.monotonic() < deadline:
            if self.foreground("PlayerActivity"):
                png = self.capture("last-player")
                if rendered_fixture(png):
                    (self.output / "playback.png").write_bytes(png)
                    return
            time.sleep(0.5)
        # Preserve diagnostic evidence without weakening the rendered-frame assertion.
        (self.output / "playback-activities.txt").write_text(self.shell("dumpsys activity activities"))
        (self.output / "playback-logcat.txt").write_bytes(
            self.adb("logcat", "-d", "-t", "1500", "-s",
                     "AndroidRuntime", "ExoPlayerImplInternal", "MediaCodec", "MediaCodecVideoRenderer", "LoadTask", "Hortencioflix")
        )
        self.capture("playback-failure")
        raise RuntimeError("The player did not display the fixture's green video frame.")

    def capture_player_controls(self):
        def bounds(node):
            return tuple(map(int, re.findall(r"\d+", node.attrib["bounds"])))

        width, height = self.screen_size()
        for attempt in range(3):
            self.shell(f"input tap {width // 3} {height // 2}")
            time.sleep(0.75)
            self.capture(f"playback-controls-attempt-{attempt + 1}")
            # Pause through Media3's centre button. Its advancing time label can
            # keep UiAutomator waiting for idle until the toolbar has autohidden.
            self.shell(f"input tap {width // 2} {height // 2}")
            self.shell(f"rm -f {TREE_FILE}; uiautomator dump {TREE_FILE}")
            raw = self.adb("exec-out", "cat", TREE_FILE)
            (self.output / "last-controls-window.xml").write_bytes(raw)
            nodes = {node.get("resource-id", "").split("/")[-1]: node for node in ET.fromstring(raw).iter("node")}
            if "btn_more" in nodes:
                for name, description in (("btn_back", "Voltar"), ("btn_lock", "Bloquear o ecrã"),
                                          ("btn_more", "Opções de reprodução")):
                    if name not in nodes or nodes[name].get("content-desc") != description:
                        raise RuntimeError(f"The player control {name} has no accessible name.")
                if "top_title" not in nodes or nodes["top_title"].get("text") != TITLES["playable"]:
                    raise RuntimeError("The player heading does not show the title.")
                if bounds(nodes["top_title"])[3] > bounds(nodes["btn_more"])[1]:
                    raise RuntimeError("Player actions intersect the title.")
                (self.output / "playback-controls.xml").write_bytes(raw)
                self.capture("playback-controls")
                return
        raise RuntimeError("The mobile player toolbar did not open.")

    def check_release_history(self):
        self.shell(f"am force-stop {PACKAGE}; am start -W -n {ACTIVITY_PREFIX}MainActivity")
        self.tap(self.await_node("nav_settings"))
        self.tap(self.await_node("settings_search"))
        self.shell("input text Hist")
        self.tap(self.await_node("set_title", "Histórico de versões"))
        try:
            source = self.await_node("text1", "1.9.134", timeout=8)
        except RuntimeError:
            width, height = self.screen_size()
            self.shell(f"input swipe {width // 2} {height * 2 // 3} {width // 2} {height // 3} 450")
            source = self.await_node("text1", "1.9.134")
        self.tap(source)
        self.await_node("message", "•  📺 Canais repetidos juntos", prefix=True, evidence="release-history")


def rendered_fixture(png):
    rgb = subprocess.run(
        [
            "ffmpeg", "-hide_banner", "-loglevel", "error", "-f", "image2pipe",
            "-i", "pipe:0", "-vf", "scale=80:80,format=rgb24", "-frames:v", "1",
            "-threads", "1", "-f", "rawvideo", "pipe:1",
        ],
        check=True,
        input=png,
        stdout=subprocess.PIPE,
        timeout=10,
    ).stdout
    if len(rgb) != 80 * 80 * 3:
        return False
    bright_green = sum(red < 110 and green > 190 and blue < 120 for red, green, blue in zip(rgb[::3], rgb[1::3], rgb[2::3]))
    return bright_green >= 80 * 80 // 5


def run_scenario(phone):
    phone.shell("input keyevent KEYCODE_WAKEUP; wm dismiss-keyguard")
    phone.shell(f"am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n {ACTIVITY_PREFIX}MainActivity")
    phone.await_node("hero_title", TITLES["metadata"])
    phone.tap(phone.await_node("hero_details", "Ver detalhes", evidence="home-metadata"))

    phone.tap(phone.await_node("btn_play", "Procurar fontes", evidence="details-unverified"))
    phone.await_node("streams_title", "Nenhuma fonte encontrada", prefix=True, evidence="details-none")
    if not phone.foreground("DetailsActivity"):
        raise RuntimeError("The metadata-only title advanced past the details screen.")
    phone.tap(phone.await_node("sources_close"))
    phone.await_node("btn_play", "Procurar novamente")
    phone.shell("input keyevent KEYCODE_BACK")
    print("Android mobile: metadata title remained in details with an empty source result.", flush=True)

    phone.tap(phone.await_node("nav_search"))
    phone.tap(phone.await_node("query"))
    phone.shell("input text Teste; input keyevent KEYCODE_ENTER")
    phone.await_node("status", "3 títulos para «Teste» · fontes nos detalhes", evidence="search-discovery")

    phone.tap(phone.await_node("poster_fallback", TITLES["offline"]))
    phone.tap(phone.await_node("btn_play", "Procurar fontes"))
    phone.await_node("streams_title", "Não foi possível consultar todas as fontes", prefix=True, evidence="details-unreachable")
    phone.tap(phone.await_node("sources_close"))
    phone.await_node("btn_play", "Repetir consulta")
    phone.shell("input keyevent KEYCODE_BACK")
    print("Android mobile: provider failure displayed a separate retry state.", flush=True)

    phone.tap(phone.await_node("poster_fallback", TITLES["playable"]))
    phone.tap(phone.await_node("btn_play", "Procurar fontes"))
    phone.await_node("src_title", "Fixture H.264", evidence="details-source")
    phone.tap(phone.await_node("sources_close"))
    phone.tap(phone.await_node("btn_play", "▶ Ver", evidence="details-ready"))
    phone.await_video_frame()
    try:
        phone.capture_player_controls()
    finally:
        phone.check_release_history()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", required=True)
    parser.add_argument("--output", required=True, type=Path)
    args = parser.parse_args()
    for tool in ("adb", "ffmpeg"):
        if shutil.which(tool) is None:
            parser.error(f"{tool} is required")
    args.output.mkdir(parents=True, exist_ok=True)
    phone = MobileEmulator(args.serial, args.output)
    with tempfile.TemporaryDirectory(prefix="hf-android-catalog-") as temp:
        video = Path(temp) / "test.mp4"
        generate_video(video)
        with serve_fixture(video) as port, phone.temporary_addons(port), phone.confirmed_fullscreen():
            try:
                run_scenario(phone)
            except Exception:
                with contextlib.suppress(subprocess.SubprocessError):
                    (args.output / "last-anr.txt").write_text(phone.shell("dumpsys activity lastanr"))
                with contextlib.suppress(subprocess.SubprocessError):
                    (args.output / "anr-events.txt").write_bytes(phone.adb("logcat", "-d", "-b", "events", "-s", "am_anr"))
                raise
    print("Android mobile: metadata-only, unreachable and playable catalogues verified. Decoded video frame captured.")


if __name__ == "__main__":
    main()
