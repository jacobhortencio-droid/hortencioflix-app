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


LIVE_LISTS = {"a": "Lista A de validação", "b": "Lista B de validação"}
LIVE_REGIONS = {"AO": "Angola", "PT": "Portugal"}
LIVE_KINDS = ("Desporto", "Notícias")


def live_playlist(port, key):
    lines = ["#EXTM3U"]
    for region in LIVE_REGIONS:
        for kind_index, kind in enumerate(LIVE_KINDS):
            # 32 channels per country keeps both facets visible after narrowing.
            for index in range(1, 17):
                label = f"Teste {key.upper()} {region} {kind} {index:02d}"
                lines.extend((
                    f'#EXTINF:-1 group-title="{region} | {kind}",{label}',
                    f"http://{HOST}:{port}/live/{key}/{region}/{kind_index}/{index}",
                ))
    return ("\n".join(lines) + "\n").encode("utf-8")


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
        if path == "/test.mp4" or re.fullmatch(r"/live/[ab]/(?:AO|PT)/[01]/(?:[1-9]|1[0-6])", path):
            self.serve_video()
            return
        match = re.fullmatch(r"/lists/([ab])\.m3u", path)
        if match:
            payload = live_playlist(self.server.server_port, match[1])
            self.send_response(200)
            self.send_header("Content-Type", "audio/x-mpegurl")
            self.send_header("Content-Length", str(len(payload)))
            self.end_headers()
            if self.command != "HEAD":
                self.wfile.write(payload)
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
    def temporary_immersive_confirmation(self):
        # The disposable emulator's first-run system tutorial dims the video.
        # Pre-acknowledge that tutorial without changing app behavior or the frame assertion.
        setting = "immersive_mode_confirmations"
        before = self.shell(f"settings get secure {setting}").strip()
        try:
            self.shell(f"settings put secure {setting} confirmed")
            if self.shell(f"settings get secure {setting}").strip() != "confirmed":
                raise RuntimeError("Could not prepare the emulator for unobstructed playback.")
            yield
        finally:
            if before == "null":
                self.shell(f"settings delete secure {setting}")
            else:
                self.shell(f"settings put secure {setting} {shlex.quote(before)}")

    @contextlib.contextmanager
    def temporary_sources(self, port, *, live=False):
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
        if live:
            lists = [{"n": name, "u": f"http://{HOST}:{port}/lists/{key}.m3u"} for key, name in LIVE_LISTS.items()]
            overrides.update({
                "iptvLists": json.dumps(lists),
                "iptvLast": lists[0]["u"],
                "iptvLastName": lists[0]["n"],
                "iptvGrid": "0",
                "themeMode": "dark",
            })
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

    def save_ui_failure(self):
        self.capture("ui-failure")
        (self.output / "ui-activities.txt").write_text(self.shell("dumpsys activity activities"))
        (self.output / "ui-logcat.txt").write_bytes(self.adb("logcat", "-d", "-b", "main,system,events", "-t", "2500"))
        # Input dispatch ANRs are not recorded in the crash buffer.
        events = self.adb("logcat", "-d", "-b", "events", "-s", "am_anr", "am_crash", "wm_finish_activity", "wm_set_resumed_activity")
        (self.output / "ui-events.txt").write_bytes(events)
        (self.output / "ui-exit-info.txt").write_text(self.shell(f"dumpsys activity exit-info {PACKAGE}"))
        report = self.shell("dumpsys activity lastanr")
        (self.output / "ui-lastanr.txt").write_text(report)

    def await_node(self, resource, text=None, *, prefix=False, evidence=None, timeout=45, container=None, activity=None):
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
            if any(node.get("resource-id") == "android:id/aerr_close" for node in tree.iter("node")):
                self.save_ui_failure()
                raise RuntimeError(f"Android displayed an ANR dialog while waiting for {resource!r}.")
            roots = [tree] if container is None else [
                node for node in tree.iter("node") if node.get("resource-id", "").endswith(f":id/{container}")
            ]
            for node in (item for root in roots for item in root.iter("node")):
                if not node.get("resource-id", "").endswith(f":id/{resource}"):
                    continue
                shown = node.get("text", "")
                if text is None or (shown.startswith(text) if prefix else shown == text):
                    if evidence:
                        (self.output / f"{evidence}.xml").write_bytes(raw)
                        self.capture(evidence)
                    return node
            if activity is not None and not self.foreground(activity):
                self.save_ui_failure()
                raise RuntimeError(f"{activity} left the foreground while waiting for {resource!r}.")
            time.sleep(0.5)
        self.save_ui_failure()
        raise RuntimeError(f"Timed out waiting for {resource!r} with text {text!r}.")

    def tap(self, node):
        coordinates = re.findall(r"\d+", node.attrib["bounds"])
        left, top, right, bottom = map(int, coordinates)
        self.shell(f"input tap {(left + right) // 2} {(top + bottom) // 2}")

    def capture(self, name):
        png = self.adb("exec-out", "screencap", "-p")
        (self.output / f"{name}.png").write_bytes(png)
        return png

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
    phone.await_node("streams_title", "Nenhuma fonte encontrada", prefix=True, evidence="details-none", activity="DetailsActivity")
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
    with phone.temporary_immersive_confirmation():
        phone.tap(phone.await_node("btn_play", "▶ Ver", evidence="details-ready"))
        phone.await_video_frame()


def leave_live_player(phone):
    # Back can first dismiss the Media3 controls. Never accept a return to Home
    # or a player left in the foreground as a successful return to live TV.
    for _ in range(2):
        if not phone.foreground("PlayerActivity"):
            break
        phone.shell("input keyevent KEYCODE_BACK")
        deadline = time.monotonic() + 4
        while time.monotonic() < deadline:
            if phone.foreground("IptvActivity"):
                return
            if not phone.foreground("PlayerActivity"):
                break
            time.sleep(0.25)
        # Allow a pending transition to settle before sending a second Back.
        if phone.foreground("IptvActivity"):
            return
    phone.await_node("list_name", evidence="return-to-live", timeout=12)
    if not phone.foreground("IptvActivity"):
        raise RuntimeError("Back did not return playback to the live-TV screen.")


def run_live_scenario(phone):
    def open_live():
        phone.shell("input keyevent KEYCODE_WAKEUP; wm dismiss-keyguard")
        phone.shell(f"am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n {ACTIVITY_PREFIX}MainActivity")
        phone.tap(phone.await_node("nav_live"))

    def choose_country(country):
        phone.tap(phone.await_node("btn_region"))
        phone.tap(phone.await_node("text1", country + "  (", prefix=True))
        phone.await_node("btn_region", country)

    def choose_kind(kind):
        phone.tap(phone.await_node("row_title", kind + "  ", prefix=True, container="types"))

    def choose_list(key):
        phone.tap(phone.await_node("btn_lists"))
        phone.tap(phone.await_node("text1", "📋 " + LIVE_LISTS[key]))

    def remove_list(key):
        phone.tap(phone.await_node("btn_lists"))
        phone.tap(phone.await_node("text1", "🗑 Remover uma lista"))
        phone.tap(phone.await_node("text1", LIVE_LISTS[key]))

    def check_filters(key, region, kind, evidence):
        phone.await_node("list_name", LIVE_LISTS[key])
        country = LIVE_REGIONS[region]
        phone.await_node("btn_region", country)
        phone.await_node("status", f"{kind} · {country}  ·  16 ", prefix=True)
        return phone.await_node("ch_name", f"Teste {key.upper()} {region} {kind} 01", evidence=evidence)

    open_live()
    phone.await_node("list_name", LIVE_LISTS["a"])
    choose_country("Angola")
    choose_kind("Desporto")
    channel = check_filters("a", "AO", "Desporto", "a-selected")
    with phone.temporary_immersive_confirmation():
        phone.tap(channel)
        phone.await_video_frame()
        leave_live_player(phone)
    check_filters("a", "AO", "Desporto", "a-return-from-player")

    phone.shell(f"am force-stop {PACKAGE}")
    open_live()
    check_filters("a", "AO", "Desporto", "a-cold-reopen")

    choose_list("b")
    phone.await_node("list_name", LIVE_LISTS["b"])
    phone.await_node("btn_region", "País", evidence="b-starts-unfiltered")
    choose_country("Portugal")
    choose_kind("Notícias")
    check_filters("b", "PT", "Notícias", "b-selected")
    choose_list("a")
    check_filters("a", "AO", "Desporto", "a-restored")
    choose_list("b")
    check_filters("b", "PT", "Notícias", "b-restored")

    remove_list("a")
    check_filters("b", "PT", "Notícias", "b-after-removing-a")
    remove_list("b")
    phone.await_node("status", "Escolhe outra lista em «Listas».", evidence="b-removed")
    tree = ET.parse(phone.output / "b-removed.xml")
    if any(node.get("resource-id", "").endswith(":id/ch_name") for node in tree.iter("node")):
        raise RuntimeError("Removed playlist still has channels on the screen.")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", required=True)
    parser.add_argument("--output", required=True, type=Path)
    parser.add_argument("--scenario", choices=("catalog", "live"), default="catalog")
    args = parser.parse_args()
    for tool in ("adb", "ffmpeg"):
        if shutil.which(tool) is None:
            parser.error(f"{tool} is required")
    args.output.mkdir(parents=True, exist_ok=True)
    phone = MobileEmulator(args.serial, args.output)
    with tempfile.TemporaryDirectory(prefix="hf-android-catalog-") as temp:
        video = Path(temp) / "test.mp4"
        generate_video(video)
        with serve_fixture(video) as port:
            with phone.temporary_sources(port, live=args.scenario == "live"):
                if args.scenario == "live":
                    run_live_scenario(phone)
                    print("Android mobile: live filters verified after playback, cold reopen and playlist switching.")
                else:
                    run_scenario(phone)
                    print("Android mobile: metadata-only, unreachable and playable catalogues verified. Decoded video frame captured.")


if __name__ == "__main__":
    main()
