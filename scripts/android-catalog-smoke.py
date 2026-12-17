#!/usr/bin/env python3
"""Check catalogue availability and the live guide on disposable Android emulators."""

import argparse
import contextlib
from datetime import datetime, timezone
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
from urllib.parse import parse_qs, unquote, urlsplit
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
            "-f", "lavfi", "-i", "color=c=0x29ee3a:s=320x180:r=12",
            "-f", "lavfi", "-i", "sine=frequency=440:sample_rate=48000",
            "-f", "lavfi", "-i", "sine=frequency=550:sample_rate=48000",
            "-map", "0:v", "-map", "1:a", "-map", "2:a", "-t", "135",
            "-c:v", "libx264", "-threads", "2", "-preset", "ultrafast",
            "-pix_fmt", "yuv420p", "-b:v", "4M", "-minrate", "4M", "-maxrate", "4M",
            "-bufsize", "4M", "-x264-params", "nal-hrd=cbr:force-cfr=1",
            "-c:a", "aac", "-b:a", "48k", "-metadata:s:a:0", "language=por", "-metadata:s:a:1", "language=eng",
            "-movflags", "+faststart", str(path),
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

    def send_guide_data(self, path):
        origin = f"http://{HOST}:{self.server.server_port}"
        if path == "/live.m3u":
            payload = f'''#EXTM3U url-tvg="{origin}/guide.xml"
#EXTINF:-1 tvg-id="horizonte" group-title="Teste" catchup="default" catchup-days="1" catchup-source="{origin}/archive.mp4?start={{utc}}&duration={{duration}}",Canal Horizonte
{origin}/horizonte.m3u8
#EXTINF:-1 tvg-id="noite" group-title="Teste",Canal Noite
{origin}/noite.m3u8
'''
            mime = "application/vnd.apple.mpegurl"
        else:
            def stamp(epoch):
                return datetime.fromtimestamp(epoch, timezone.utc).strftime("%Y%m%d%H%M%S +0000")
            start = int(time.time()) // 1800 * 1800
            programmes = (
                ("horizonte", start - 3600, start - 1800, "Arquivo Horizonte"),
                ("horizonte", start - 1800, start + 3600, "Emissão Horizonte"),
                ("horizonte", start + 3600, start + 7200, "Jornal Horizonte"),
                ("noite", start - 1800, start + 7200, "Cinema da Noite"),
            )
            payload = "<tv>" + "".join(
                f'<programme channel="{channel}" start="{stamp(a)}" stop="{stamp(b)}"><title>{title}</title></programme>'
                for channel, a, b, title in programmes
            ) + "</tv>"
            mime = "application/xml"
        raw = payload.encode()
        self.send_response(200)
        self.send_header("Content-Type", mime)
        self.send_header("Content-Length", str(len(raw)))
        self.end_headers()
        if self.command != "HEAD":
            self.wfile.write(raw)

    def serve_xtream(self, path):
        namespace, _, resource = path.lstrip("/").partition("/")
        if namespace not in {"alpha", "beta"}:
            return False
        label = namespace.title()
        if resource == "player_api.php":
            params = parse_qs(urlsplit(self.path).query)
            action = params.get("action", [""])[0]
            category = params.get("category_id", [""])[0]
            if params.get("username") != ["fixture"] or params.get("password") != ["sample"]:
                self.send_json({}, 401)
            elif action in {"get_vod_categories", "get_series_categories"}:
                categories = [{"category_id": "31", "category_name": "Seleção"}]
                if namespace == "alpha":
                    categories.append({"category_id": "32", "category_name": "Indisponível"})
                self.send_json(categories)
            elif action in {"get_vod_streams", "get_series"}:
                delay = self.server.xtream_delay
                if (delay is not None and delay["armed"].is_set()
                        and namespace == "alpha" and action == "get_vod_streams" and not category):
                    delay["started"].set()
                    if not delay["release"].wait(timeout=60):
                        self.send_json({}, 503)
                        return True
                if namespace == "alpha" and category == "32":
                    time.sleep(0.3)
                    self.send_json({}, 503)
                elif category == "31" or (namespace == "beta" and not category):
                    items = ([{"stream_id": 91, "name": f"Filme {label} Teste", "container_extension": "mp4"}]
                             if action == "get_vod_streams" else [{"series_id": 72, "name": f"Série {label} Teste"}])
                    self.send_json(items)
                else:
                    self.send_json([])
            elif action == "get_series_info" and params.get("series_id") == ["72"]:
                instances = [{"id": 81, "season": 1, "episode_num": 1, "title": f"Episódio {label}"}]
                self.send_json({"episodes": {"1": instances} if namespace == "alpha" else instances})
            else:
                self.send_json({}, 404)
        elif resource in {"movie/fixture/sample/91.mp4", "series/fixture/sample/81.mp4"} and self.server.video is not None:
            if self.command == "GET":
                with self.server.xtream_lock:
                    self.server.xtream_reads.append((namespace, resource.split("/", 1)[0]))
            self.serve_video()
        else:
            self.send_error(404)
        return True

    def do_HEAD(self):
        self.do_GET()

    def do_GET(self):
        path = unquote(urlsplit(self.path).path)
        if self.serve_xtream(path):
            return
        if path in {"/captions.vtt", "/captions.srt"}:
            if path.endswith(".vtt"):
                payload = b"WEBVTT\n\n00:00.000 --> 01:30.000 align:center\nFixture portuguesa\n"
                mime = "text/vtt"
            else:
                payload = b"1\n00:00:00,000 --> 00:01:30,000\nEnglish fixture\n"
                mime = "application/x-subrip"
            self.send_response(200)
            self.send_header("Content-Type", mime)
            self.send_header("Content-Length", str(len(payload)))
            self.end_headers()
            if self.command != "HEAD":
                self.wfile.write(payload)
            return
        if path in {"/live.m3u", "/guide.xml"}:
            self.send_guide_data(path)
            return
        if path == "/slow-cinema.png":
            time.sleep(1.5)
        if path in {"/brand-artwork.png", "/slow-cinema.png"}:
            data = (Path(__file__).resolve().parent.parent / "roku/images/splash_fhd.png").read_bytes()
            self.send_response(200)
            self.send_header("Content-Type", "image/png")
            self.send_header("Content-Length", str(len(data)))
            self.end_headers()
            if self.command != "HEAD":
                self.wfile.write(data)
            return
        if path in {"/test.mp4", "/archive.mp4"} and self.server.video is not None:
            self.serve_video()
            return

        provider, _, endpoint = path.lstrip("/").partition("/")
        if provider not in TITLES:
            self.send_error(404)
            return
        title_id = f"hf-test-{provider}"
        title = {
            "type": "movie", "id": title_id, "name": TITLES[provider],
            "releaseInfo": "2026",
            "description": "Uma sessão de teste para acompanhar a navegação pelo catálogo e confirmar o acesso às fontes.",
        }
        if provider == "playable" and getattr(self.server, "cinema", False):
            title["background"] = f"http://{HOST}:{self.server.server_port}/slow-cinema.png"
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
            term = endpoint.partition("/search=")[2]
            if term == "FalhaTeste.json" or (provider == "offline" and term in {"ParcialTeste.json", "IncertoTeste.json"}):
                self.send_json({"error": "Pesquisa indisponível"}, 503)
                return
            if term in {"NenhumTeste.json", "IncertoTeste.json"}:
                self.send_json({"metas": []})
                return
            entries = [title]
            if provider == "metadata" and endpoint == "catalog/movie/demo.json":
                entries.append({
                    **title, "id": f"{title_id}-second", "name": "Segundo destaque de teste",
                    "background": f"http://{HOST}:{self.server.server_port}/brand-artwork.png",
                })
            self.send_json({"metas": entries})
        elif endpoint == f"meta/movie/{title_id}.json":
            self.send_json({"meta": title})
        elif endpoint == f"subtitles/movie/{title_id}.json":
            origin = f"http://{HOST}:{self.server.server_port}"
            self.send_json({"subtitles": [
                {"url": f"{origin}/captions.vtt?fixture=1", "lang": "por"},
                {"url": f"{origin}/captions.srt?fixture=1", "lang": "eng"},
            ] if provider == "playable" else []})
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
def serve_fixture(video, *, cinema=False, xtream_reads=None, xtream_delay=None):
    with ThreadingHTTPServer(("127.0.0.1", 0), FixtureHandler) as server:
        server.video = video
        server.cinema = cinema
        server.xtream_lock = threading.Lock()
        server.xtream_reads = [] if xtream_reads is None else xtream_reads
        server.xtream_delay = xtream_delay
        listener = threading.Thread(target=server.serve_forever, daemon=True)
        listener.start()
        try:
            yield server.server_port
        finally:
            if xtream_delay is not None:
                xtream_delay["release"].set()
            server.shutdown()
            listener.join()


class MobileEmulator:
    def __init__(self, serial, output, *, guide_only=False):
        if not re.fullmatch(r"emulator-\d+", serial):
            raise RuntimeError("Use a disposable Android emulator serial (emulator-NNNN).")
        self.adb_prefix = ["adb", "-s", serial]
        self.output = output
        if self.shell("getprop ro.kernel.qemu").strip() != "1":
            raise RuntimeError("ADB did not identify an Android emulator.")
        self.tv = "android.software.leanback" in self.shell("pm list features")
        if self.tv and not guide_only:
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

    def temporary_addons(self, port):
        return self.temporary_preferences({
            "addons": json.dumps([f"http://{HOST}:{port}/{name}" for name in TITLES]),
            "stremioAddons": "[]",
            "disabledAddons": "[]",
            "askedNotif": "1",
            "curatorOn": "0",
            "ptMeta": "0",
            "restoreSession": "0",
            "heroAutoRotate": "0",
            "subLang": "por",
            "subColor": "1",
            "audioLang": "por",
        })

    @contextlib.contextmanager
    def temporary_preferences(self, overrides):
        self.shell(f"am force-stop {PACKAGE}")
        original = self.run_as_app(f"if [ -f {PREFS_FILE} ]; then cat {PREFS_FILE}; fi")
        prefs = ET.fromstring(original) if original else ET.Element("map")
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

    def await_node(self, resource, text=None, *, prefix=False, contains=False, evidence=None, timeout=45, focused=False):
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
                if resource is not None and not resource_id.endswith(f":id/{resource}"):
                    continue
                if focused and node.get("focused") != "true":
                    continue
                shown = node.get("text", "")
                match = text is None or shown == text or (prefix and shown.startswith(text)) or (contains and text in shown)
                if match:
                    if evidence:
                        (self.output / f"{evidence}.xml").write_bytes(raw)
                        self.capture(evidence)
                    return node
            time.sleep(0.5)
        with contextlib.suppress(subprocess.SubprocessError):
            self.capture("timeout")
            (self.output / "timeout-activities.txt").write_text(self.shell("dumpsys activity activities"))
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

    def await_video_frame(self, evidence="playback"):
        deadline = time.monotonic() + 55
        while time.monotonic() < deadline:
            if self.foreground("PlayerActivity"):
                png = self.capture("last-player")
                if rendered_fixture(png):
                    (self.output / f"{evidence}.png").write_bytes(png)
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
        playback = (self.output / "playback.png").read_bytes()
        target = self.output / "playback-controls.png"
        if rendered_player_controls(playback):
            target.write_bytes(playback)
            return

        width, height = self.screen_size()
        for _ in range(3):
            self.shell(f"input tap {width // 3} {height // 2}")
            time.sleep(0.75)
            png = self.capture("last-controls")
            if rendered_player_controls(png):
                target.write_bytes(png)
                return
        raise RuntimeError("The fixture screenshot did not show the player title and action row.")

    def check_release_history(self):
        self.shell(f"am force-stop {PACKAGE}; wm user-rotation lock 0; am start -W -n {ACTIVITY_PREFIX}MainActivity")
        deadline = time.monotonic() + 15
        while time.monotonic() < deadline:
            width, height = self.screen_size()
            if height > width:
                break
            time.sleep(0.4)
        else:
            raise RuntimeError("The emulator did not return to portrait before opening Settings.")
        self.tap(self.await_node("nav_settings"))
        self.tap(self.scroll_to("cat_title", "Atualizações", "list"))
        self.await_node("settings_title", "Atualizações")
        self.tap(self.await_node("set_title", "Histórico de versões"))
        self.tap(self.scroll_to("text1", "1.9.134", "select_dialog_listview"))
        self.await_node("message", "•  📺 Canais repetidos juntos", prefix=True, evidence="release-history")

    def scroll_to(self, resource, text, list_id):
        for attempt in range(7):
            try:
                return self.await_node(resource, text, timeout=4)
            except RuntimeError:
                if attempt == 6:
                    raise
            left, top, right, bottom = map(int, re.findall(r"\d+", self.await_node(list_id).get("bounds")))
            x = (left + right) // 2
            margin = (bottom - top) // 8
            self.shell(f"input swipe {x} {bottom - margin} {x} {top + margin} 400")

    def open_track_menu(self, label):
        # The Options key opens the same choices without waiting for the transient toolbar.
        self.shell("input keyevent KEYCODE_MENU")
        try:
            self.await_node(None, "Opções", timeout=8)
        except RuntimeError:
            self.shell("input keyevent KEYCODE_INFO")
            self.await_node(None, "Opções")
        self.tap(self.await_node(None, label))

    def check_external_subtitles(self):
        self.open_track_menu("Legendas")
        self.tap(self.await_node(None, "Atraso", contains=True, evidence="subtitle-tracks"))
        self.tap(self.await_node(None, "-1,00 s", prefix=True))
        deadline = time.monotonic() + 45
        while time.monotonic() < deadline:
            prefs = self.run_as_app(f"cat {PREFS_FILE}")
            if b'name="subDelay:hf-test-playable">-1000<' in prefs:
                break
            time.sleep(0.5)
        else:
            raise RuntimeError("The requested external subtitle shift was not recorded.")
        files = self.run_as_app('cat cache/subs-*/s*.vtt cache/subs-*/s*.srt')
        for expected in (b"00:00:00.000 --> 00:01:29.000 align:center", b"00:00:00,000 --> 00:01:29,000"):
            if expected not in files:
                raise RuntimeError("The external subtitle cue did not shift in both formats.")
        self.await_video_frame("subtitle-shifted-video")
        deadline = time.monotonic() + 20
        while time.monotonic() < deadline:
            png = self.capture("subtitle-candidate")
            width, height = 240, 108
            rgb = screenshot_rgb(png, width, height)
            colors = zip(rgb[::3], rgb[1::3], rgb[2::3])
            visible = sum(1 for index, (red, green, blue) in enumerate(colors)
                          if index // width >= height // 2 and red > 180 and green > 180 and blue < 90)
            if visible >= 12:
                (self.output / "subtitle-visible.png").write_bytes(png)
                break
            time.sleep(0.5)
        else:
            raise RuntimeError("The selected external subtitle was not visible over the fixture video.")
        print("Android mobile: applied a one-second offset to WebVTT and SRT during playback.", flush=True)

    def check_audio_preference(self):
        self.open_track_menu("Áudio")
        self.tap(self.await_node(None, "Inglês", prefix=True, evidence="audio-tracks"))
        deadline = time.monotonic() + 15
        audio = None
        selected = None
        read_error = None
        while time.monotonic() < deadline:
            try:
                prefs = ET.fromstring(self.run_as_app(f"if [ -s {PREFS_FILE} ]; then cat {PREFS_FILE}; fi"))
                read_error = None
            except (ET.ParseError, subprocess.CalledProcessError) as exc:
                # SharedPreferences may atomically replace the XML between the size check and cat.
                # Retry only this read, never the playback action or the persistence assertion.
                read_error = type(exc).__name__
                time.sleep(0.5)
                continue
            audio = prefs.find("./string[@name='audioLang']")
            memory = prefs.find("./string[@name='trackMem']")
            selected = json.loads(memory.text).get("hf-test-playable", {}).get("a") if memory is not None and memory.text else None
            if selected in {"eng", "en"}:
                break
            time.sleep(0.5)
        if audio is None or audio.text != "por" or selected not in {"eng", "en"}:
            raise RuntimeError("Selecting a title's audio track changed the profile default or failed to persist."
                               + (f" Last preference read failed: {read_error}." if read_error else ""))
        (self.output / "audio-remembered.json").write_text(json.dumps({
            "profileAudio": audio.text, "titleAudio": selected,
        }))
        self.await_node("player_view")
        self.open_track_menu("Áudio")
        self.await_node(None, "✓ Inglês", prefix=True, evidence="audio-selected")
        self.shell("input keyevent KEYCODE_BACK")
        print("Android mobile: selected English audio and preserved the profile's Portuguese default.", flush=True)


def screenshot_rgb(png, width, height):
    return subprocess.run(
        [
            "ffmpeg", "-hide_banner", "-loglevel", "error", "-f", "image2pipe",
            "-i", "pipe:0", "-vf", f"scale={width}:{height},format=rgb24", "-frames:v", "1",
            "-threads", "1", "-f", "rawvideo", "pipe:1",
        ],
        check=True,
        input=png,
        stdout=subprocess.PIPE,
        timeout=10,
    ).stdout


def rendered_fixture(png):
    rgb = screenshot_rgb(png, 80, 80)
    if len(rgb) != 80 * 80 * 3:
        return False
    bright_green = sum(red < 110 and green > 190 and blue < 120 for red, green, blue in zip(rgb[::3], rgb[1::3], rgb[2::3]))
    return bright_green >= 80 * 80 // 5


def rendered_player_controls(png):
    width, height = 320, 144
    rgb = screenshot_rgb(png, width, height)
    if len(rgb) != width * height * 3:
        return False

    def count_light_text(left, top, right, bottom):
        count = 0
        for y in range(top, bottom):
            row_start = y * width * 3
            for offset in range(row_start + left * 3, row_start + right * 3, 3):
                count += min(rgb[offset:offset + 3]) > 165
        return count

    # The generated green fixture has no white text of its own. Check the
    # title and the separate action row above Media3's native controls.
    return count_light_text(22, 5, 154, 16) >= 24 and count_light_text(24, 26, 213, 49) >= 24


def check_library_filter(phone):
    phone.shell(f"am force-stop {PACKAGE}")
    phone.shell(f"am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n {ACTIVITY_PREFIX}MainActivity")
    phone.tap(phone.await_node("nav_library"))
    phone.await_node("library_grid")
    phone.await_node("library_summary_profile", "Perfil · ", prefix=True, evidence="library-cinema-summary")
    phone.tap(phone.await_node(None, "Séries"))
    phone.await_node("library_message_title", "Sem títulos neste filtro", evidence="library-filtered")
    phone.shell(f"am force-stop {PACKAGE}")
    phone.shell(f"am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n {ACTIVITY_PREFIX}MainActivity")
    phone.tap(phone.await_node("nav_library"))
    phone.await_node("library_message_title", "Sem títulos neste filtro", evidence="library-filter-restored")
    phone.tap(phone.await_node("library_message_action", "Ver tudo"))
    phone.await_node(None, "● Tudo")
    print("Android mobile: library filter survived process restart and could be reset.", flush=True)


def capture_home_landscape(phone):
    phone.shell("wm user-rotation lock 1")
    try:
        phone.await_node("hero_title", "Segundo destaque de teste")
        deadline = time.monotonic() + 15
        while time.monotonic() < deadline:
            width, height = phone.screen_size()
            if width > height:
                details = phone.await_node("hero_details", "Ver detalhes")
                phone.await_node("hero_previous")
                phone.await_node("hero_next")
                phone.await_node("hero_position", "2 / 2", evidence="home-landscape")
                nav = phone.await_node("nav_home")
                left, top, right, bottom = map(int, re.findall(r"\d+", details.attrib["bounds"]))
                _, nav_top, _, _ = map(int, re.findall(r"\d+", nav.attrib["bounds"]))
                if not (0 <= left < right <= width and 0 <= top < bottom <= nav_top):
                    raise RuntimeError("The landscape hero action overlaps the navigation or falls outside the screen.")
                if details.get("enabled") != "true" or details.get("clickable") != "true":
                    raise RuntimeError("The landscape hero action is not actionable.")
                densities = re.findall(r"\d+", phone.shell("wm density"))
                if densities and bottom - top < int(40 * int(densities[-1]) / 160):
                    raise RuntimeError("The landscape hero action is vertically clipped.")
                phone.tap(details)
                phone.await_node("details_back", evidence="home-landscape-details")
                if not phone.foreground("DetailsActivity"):
                    raise RuntimeError("The landscape hero action did not open details.")
                phone.shell("input keyevent KEYCODE_BACK")
                phone.await_node("hero_title", "Segundo destaque de teste")
                phone.await_node("hero_position", "2 / 2")
                return
            time.sleep(0.4)
        raise RuntimeError("The mobile emulator did not rotate to landscape.")
    finally:
        phone.shell("wm user-rotation lock 0")
        deadline = time.monotonic() + 15
        while time.monotonic() < deadline:
            width, height = phone.screen_size()
            if height > width:
                break
            time.sleep(0.4)


def run_scenario(phone):
    phone.shell("input keyevent KEYCODE_WAKEUP; wm dismiss-keyguard")
    phone.shell(f"am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n {ACTIVITY_PREFIX}MainActivity")
    phone.await_node("hero_profile")
    phone.await_node("hero_title", TITLES["metadata"])
    phone.await_node("hero_position", "1 / 2")
    next_hero = phone.await_node("hero_next", evidence="home-portrait-controls")
    if next_hero.get("clickable") != "true" or next_hero.get("enabled") != "true":
        raise RuntimeError("The portrait hero carousel action is not actionable.")
    phone.tap(next_hero)
    phone.await_node("hero_title", "Segundo destaque de teste")
    phone.await_node("hero_position", "2 / 2", evidence="home-metadata-next")
    phone.tap(phone.await_node("hero_previous"))
    phone.await_node("hero_title", TITLES["metadata"])
    phone.await_node("hero_position", "1 / 2")
    phone.tap(phone.await_node("hero_next"))
    phone.await_node("hero_title", "Segundo destaque de teste")
    phone.await_node("hero_position", "2 / 2")
    capture_home_landscape(phone)
    phone.tap(phone.await_node("hero_previous"))
    phone.await_node("hero_title", TITLES["metadata"])
    phone.tap(phone.await_node("hero_details", "Ver detalhes", evidence="home-metadata"))

    phone.await_node("details_back")
    phone.tap(phone.await_node("btn_play", "Procurar fontes", evidence="details-unverified"))
    phone.await_node("streams_title", "Nenhuma fonte encontrada", prefix=True, evidence="details-none")
    if not phone.foreground("DetailsActivity"):
        raise RuntimeError("The metadata-only title advanced past the details screen.")
    phone.tap(phone.await_node("sources_close"))
    phone.await_node("btn_play", "Procurar novamente")
    phone.tap(phone.scroll_to("details_jump_synopsis", "Sinopse", "scroll"))
    phone.await_node("synopsis_heading", "Sinopse", evidence="details-cinema-synopsis")
    phone.shell("input keyevent KEYCODE_BACK")
    print("Android mobile: metadata title remained in details with an empty source result.", flush=True)

    phone.tap(phone.await_node("nav_search"))
    phone.tap(phone.await_node("query"))
    phone.shell("input text Teste; input keyevent KEYCODE_ENTER")
    phone.await_node("status", "3 títulos para «Teste» · fontes nos detalhes", evidence="search-discovery")

    phone.tap(phone.await_node("poster_fallback", TITLES["offline"]))
    phone.tap(phone.await_node("btn_play", "Procurar fontes"))
    phone.await_node("streams_title", "Não foi possível consultar todas as fontes", prefix=True, evidence="details-unreachable")
    phone.tap(phone.await_node("sources_retry", "Repetir consulta", evidence="details-recovery"))
    phone.await_node("streams_title", "Não foi possível consultar todas as fontes", prefix=True)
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
    phone.capture_player_controls()
    phone.check_external_subtitles()
    phone.check_audio_preference()


def guide_preferences(port):
    return {
        "iptvLast": f"http://{HOST}:{port}/live.m3u",
        "iptvLastName": "Estações de validação",
        "epgUrl": "",
        "hideDead": "0",
        "askedNotif": "1",
    }


def open_guide(emulator):
    launcher = "LEANBACK_LAUNCHER" if emulator.tv else "LAUNCHER"
    emulator.shell(
        f"am start -W -a android.intent.action.MAIN -c android.intent.category.{launcher} "
        f"-n {ACTIVITY_PREFIX}MainActivity"
    )
    live = (emulator.await_node(None, "TV ao vivo", evidence="home-tv-navigation") if emulator.tv
            else emulator.await_node("nav_live"))
    emulator.tap(live)
    emulator.await_node("status", "guia carregado", contains=True)
    emulator.tap(emulator.await_node("btn_guide"))


def check_archive(phone, port):
    with phone.temporary_preferences(guide_preferences(port)):
        open_guide(phone)
        phone.tap(phone.await_node(None, "← 1 h"))
        phone.tap(phone.await_node(None, "Arquivo Horizonte", prefix=True))
        phone.tap(phone.await_node("button1", "VER GRAVAÇÃO", evidence="archive-offer"))
        phone.await_video_frame("archive-playback")
        prefs = phone.run_as_app(f"cat {PREFS_FILE}")
        if b"/archive.mp4" in prefs:
            raise RuntimeError("The recording URL was persisted in the application preferences.")
    print("Android mobile: the past programme opened and displayed the fixture recording.", flush=True)


def run_guide(emulator):
    with serve_fixture(None) as port, emulator.temporary_preferences(guide_preferences(port)):
        open_guide(emulator)
        emulator.await_node(None, "Emissão Horizonte", prefix=True, evidence="guide-now")
        if not emulator.foreground("EpgGridActivity"):
            raise RuntimeError("Opening the guide did not enter the TV schedule activity.")
        emulator.tap(emulator.await_node(None, "1 h →"))
        emulator.await_node(None, "Jornal Horizonte", prefix=True, evidence="guide-forward")
        if emulator.tv:
            # The first key can leave Android touch mode after the toolbar tap.
            emulator.shell("input keyevent KEYCODE_DPAD_DOWN KEYCODE_DPAD_DOWN")
            emulator.await_node(None, " · ", contains=True, evidence="guide-directional")
        emulator.tap(emulator.await_node(None, "Agora"))
        emulator.await_node(None, "Emissão Horizonte", prefix=True)
    print("Android: XMLTV guide opened, advanced an hour and returned to the current programme.")


def check_search_states(phone):
    if phone.tv:
        verify_search_states(phone)
        return
    phone.shell("wm user-rotation lock 1")
    try:
        verify_search_states(phone, require_landscape=True)
    finally:
        phone.shell("wm user-rotation lock 0")


def verify_search_states(phone, *, require_landscape=False):
    launcher = "LEANBACK_LAUNCHER" if phone.tv else "LAUNCHER"
    phone.shell(f"am force-stop {PACKAGE}")
    phone.shell(
        f"am start -W -a android.intent.action.MAIN -c android.intent.category.{launcher} "
        f"-n {ACTIVITY_PREFIX}MainActivity"
    )
    navigation = phone.await_node(None, "Pesquisar") if phone.tv else phone.await_node("nav_search")
    phone.tap(navigation)

    def submit(term):
        phone.tap(phone.await_node("query"))
        phone.shell(f"input text {term}; input keyevent KEYCODE_ENTER")

    submit("Teste")
    phone.await_node("status", "3 títulos para «Teste» · fontes nos detalhes", evidence="search-results")
    if phone.tv:
        phone.shell("input keyevent KEYCODE_DPAD_DOWN")
        try:
            phone.await_node("f_all", focused=True, timeout=5)
        except RuntimeError:
            phone.shell("input keyevent KEYCODE_DPAD_DOWN")
        phone.await_node("f_all", focused=True, evidence="search-focus")
    phone.await_node("f_movie", "Filmes · 3")
    phone.await_node("f_series", "Séries · 0")
    phone.tap(phone.await_node("f_series"))
    phone.await_node("search_empty_title", "Sem títulos neste filtro", evidence="search-filter")
    if not phone.tv and require_landscape:
        # Recreate the activity twice and prove that the filter survives, not just the search text.
        for rotation, evidence in ((0, "search-filter-portrait"), (1, "search-filter-landscape-restored")):
            phone.shell(f"wm user-rotation lock {rotation}")
            deadline = time.monotonic() + 20
            while time.monotonic() < deadline:
                width, height = phone.screen_size()
                if (width > height) == (rotation == 1):
                    break
                time.sleep(0.5)
            else:
                raise RuntimeError("Search did not reach the requested orientation.")
            phone.await_node("search_empty_title", "Sem títulos neste filtro", evidence=evidence)
            phone.await_node("f_series", "Séries · 0")
    action = phone.await_node("search_empty_action", "Ver tudo", evidence="search-reset-action")
    if require_landscape:
        width, height = phone.screen_size()
        if width <= height:
            raise RuntimeError("The mobile search recovery action was not tested in landscape.")
        _, top, _, bottom = map(int, re.findall(r"\d+", action.get("bounds")))
        density = int(re.findall(r"density: (\d+)", phone.shell("wm density"))[-1])
        if bottom - top < 45 * density / 160:
            raise RuntimeError("The search recovery action is clipped in landscape.")
    phone.tap(action)
    phone.await_node("status", "3 títulos para «Teste» · fontes nos detalhes")
    phone.tap(phone.await_node("clear"))
    submit("FalhaTeste")
    phone.await_node("search_empty_title", "Pesquisa indisponível", evidence="search-provider")
    phone.tap(phone.await_node("clear"))
    submit("NenhumTeste")
    phone.await_node("search_empty_title", "Sem resultados para «NenhumTeste»", evidence="search-empty")
    phone.tap(phone.await_node("clear"))
    submit("ParcialTeste")
    phone.await_node("status", "Algumas fontes não responderam.", contains=True, evidence="search-partial")
    phone.await_node("poster_fallback", TITLES["playable"])
    phone.tap(phone.await_node("clear"))
    submit("IncertoTeste")
    phone.await_node("search_empty_title", "Pesquisa indisponível", evidence="search-incomplete-empty")
    print("Android: search distinguishes a filter, a provider failure and an empty query result.", flush=True)


def check_tv_library(phone):
    if not phone.tv:
        raise RuntimeError("This library scenario requires an Android TV emulator.")
    with serve_fixture(None) as port:
        title = TITLES["playable"]
        progress = [{"m": "hf-test-playable", "v": "hf-test-playable", "n": title,
                     "p": f"http://{HOST}:{port}/brand-artwork.png", "y": "movie", "t": 60, "d": 300}]
        with phone.temporary_preferences({
            "addons": json.dumps([f"http://{HOST}:{port}/playable"]),
            "stremioAddons": "[]", "askedNotif": "1", "curatorOn": "0",
            "continueTap": "details", "restoreSession": "0", "profile": "main",
            "profiles": "[]", "progress": json.dumps(progress), "hiddenContinue": "[]",
        }):
            phone.shell(f"am start -W -a android.intent.action.MAIN -c android.intent.category.LEANBACK_LAUNCHER -n {ACTIVITY_PREFIX}MainActivity")
            phone.tap(phone.await_node(None, "Biblioteca", evidence="tv-library-entry"))
            phone.await_node("tv_library_profile", "Perfil · Principal")
            phone.await_node("tv_library_feature_title", title, evidence="tv-library-progress")
            phone.await_node(None, "faltam 4 min")
            back = phone.await_node("tv_library_back", "Voltar")
            phone.shell("input keyevent KEYCODE_DPAD_DOWN")
            if back.get("focused") != "true":
                phone.shell("input keyevent KEYCODE_DPAD_DOWN")
            phone.shell("input keyevent KEYCODE_DPAD_CENTER")
            phone.await_node("title", title, evidence="tv-library-details")
            phone.shell("input keyevent KEYCODE_BACK")
            phone.await_node("tv_library_title", "Biblioteca")
            phone.await_node("tv_library_feature_title", title, evidence="tv-library-return")
    print("Android TV: the library displayed profile progress and returned to the shelf after opening details with D-pad.")


def check_cinema(phone, port):
    title = TITLES["playable"]
    launcher = "LEANBACK_LAUNCHER" if phone.tv else "LAUNCHER"
    with phone.temporary_preferences({
        "addons": json.dumps([f"http://{HOST}:{port}/playable"]),
        "stremioAddons": "[]", "disabledAddons": "[]", "askedNotif": "1",
        "curatorOn": "0", "ptMeta": "0", "restoreSession": "0", "progress": "[]",
        "reduceMotion": "1", "introAnim": "1" if phone.tv else "0",
    }):
        phone.shell(f"am start -W -a android.intent.action.MAIN -c android.intent.category.{launcher} -n {ACTIVITY_PREFIX}MainActivity")
        if phone.tv:
            phone.await_node("spotlight_title", title)
            # The earlier guide scenario uses touch. Exercise the transition back to D-pad.
            phone.shell("input keyevent KEYCODE_DPAD_LEFT")
            phone.await_node(None, "Início", focused=True, evidence="menu")
            for label in ("Filmes", "Séries", "Pesquisar", "Biblioteca", "TV ao vivo", "Definições", "Mais"):
                phone.shell("input keyevent KEYCODE_DPAD_RIGHT")
                phone.await_node(None, label, focused=True)
            phone.shell("input keyevent KEYCODE_DPAD_CENTER")
            phone.await_node(None, "Filmes e séries Xtream", evidence="menu-more")
            phone.shell("input keyevent KEYCODE_BACK")
            phone.await_node(None, "Mais", focused=True)
            phone.shell("input keyevent " + " ".join(["KEYCODE_DPAD_LEFT"] * 7))
            phone.await_node(None, "Início", focused=True)
            # A visible title is not proof that its parent card has focus.
            for _ in range(2):
                tree = ET.parse(phone.output / "last-window.xml")
                if any(n.get("resource-id", "").endswith(":id/spotlight_card") and
                       n.get("focused") == "true" for n in tree.iter("node")):
                    break
                phone.shell("input keyevent KEYCODE_DPAD_DOWN")
                phone.await_node("spotlight_title", title)
            phone.await_node("spotlight_card", focused=True, evidence="home")
            phone.shell("input keyevent KEYCODE_DPAD_CENTER")
        else:
            phone.await_node("hero_title", title, evidence="home")
            for label in ("Filmes", "Séries", "TV ao vivo"):
                phone.await_node(None, label)
            phone.tap(phone.await_node("hero_details"))
        phone.await_node("title", title, evidence="details")
        play = phone.await_node("btn_play", "Procurar fontes", focused=phone.tv)
        if phone.tv:
            phone.shell("input keyevent KEYCODE_DPAD_CENTER")
        else:
            phone.tap(play)
        phone.await_node("src_title", "Fixture H.264")
        phone.shell("input keyevent KEYCODE_BACK")
        ready = phone.await_node("btn_play", "▶ Ver", focused=phone.tv)
        if phone.tv:
            phone.shell("input keyevent KEYCODE_DPAD_CENTER")
        else:
            phone.tap(ready)
        phone.await_video_frame()
        # Back dismisses visible controls first. Never send Back past the player.
        for _ in range(2):
            if not phone.foreground("PlayerActivity"):
                break
            phone.shell("input keyevent KEYCODE_BACK")
            time.sleep(1.5)
        phone.await_node("btn_play", focused=phone.tv, evidence="details-return")
        phone.shell("input keyevent KEYCODE_BACK")
        phone.await_node("spotlight_title" if phone.tv else "hero_title", title, evidence="home-return")
        if phone.tv:
            phone.await_node("spotlight_card", focused=True, evidence="focus-return")
            # Prove the focused item by reopening it without directional input.
            phone.shell("input keyevent KEYCODE_DPAD_CENTER")
            phone.await_node("title", title, evidence="reopened")
    print("Cinema round trip passed", flush=True)



def check_xtream_round_trip(phone, video):
    reads = []
    delay = {key: threading.Event() for key in ("armed", "started", "release")}
    with serve_fixture(video, xtream_reads=reads, xtream_delay=delay) as port, phone.confirmed_fullscreen():
        lists = [
            {"n": f"Conta {account.title()}", "u": f"http://{HOST}:{port}/{account}/get.php?username=fixture&password=sample"}
            for account in ("alpha", "beta")
        ]
        with phone.temporary_preferences({
            "iptvLists": json.dumps(lists), "vodSourceMovie": "xtream", "vodSourceSeries": "xtream",
            "addons": "[]", "stremioAddons": "[]", "askedNotif": "1", "curatorOn": "0", "ptMeta": "0",
            "restoreSession": "0", "reduceMotion": "1", "introAnim": "0", "progress": "[]",
        }):
            phone.shell(f"wm user-rotation lock 0; am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n {ACTIVITY_PREFIX}MainActivity")
            phone.tap(phone.await_node("nav_settings"))
            phone.tap(phone.scroll_to("cat_title", "Conteúdo", "list"))
            option = "Filmes e séries Xtream"

            def open_account(label):
                phone.tap(phone.scroll_to("set_title", option, "list"))
                phone.tap(phone.await_node(None, f"Conta {label}"))
                phone.await_node("cat_title", f"Conta {label}")

            def record_playback(label, kind, evidence, before):
                phone.await_video_frame(evidence)
                observed = set(reads[before:])
                if observed != {(label.lower(), kind)}:
                    raise RuntimeError(f"Wrong Xtream playback namespace/type: {sorted(observed)!r}.")
                for _ in range(3):
                    if not phone.foreground("PlayerActivity"):
                        break
                    phone.shell("input keyevent KEYCODE_BACK")
                    time.sleep(1.25)
                phone.await_node("cat_title", f"Conta {label}")

            for label in ("Alpha", "Beta"):
                open_account(label)
                film = f"Filme {label} Teste"
                # Both accounts share numeric IDs. The successful fallback must present this account's title.
                phone.await_node("poster_title", film, evidence=f"{label}-aggregate-recovered")
                if label == "Alpha":
                    phone.await_node(None, "Parcial ·", prefix=True, evidence="Alpha-partial")
                phone.tap(phone.await_node(None, "Seleção"))
                search = phone.await_node("xtream_catalog_query")
                phone.tap(search)
                phone.shell("input text Teste; input keyevent KEYCODE_BACK")
                phone.await_node("xtream_catalog_query", "Teste")
                before = len(reads)
                phone.tap(phone.await_node("poster_title", film))
                record_playback(label, "movie", f"{label}-film", before)
                phone.await_node("xtream_catalog_query", "Teste")
                phone.await_node(None, "● Seleção", evidence=f"{label}-movie-return")
                phone.await_node("poster_title", film)

                phone.tap(phone.await_node(None, "📺 Séries"))
                series = f"Série {label} Teste"
                phone.await_node("poster_title", series)
                phone.tap(phone.await_node(None, "Seleção"))
                phone.tap(phone.await_node("poster_title", series))
                entry = phone.await_node(None, f"Episódio {label}", contains=True)
                before = len(reads)
                phone.tap(entry)
                record_playback(label, "series", f"{label}-episode", before)
                phone.await_node("xtream_catalog_query", "Teste")
                phone.await_node(None, "● Seleção", evidence=f"{label}-series-return")
                phone.await_node("poster_title", series)
                # Recreate the Activity in landscape without reopening a different account or its default category.
                phone.shell("wm user-rotation lock 1")
                try:
                    deadline = time.monotonic() + 20
                    while time.monotonic() < deadline:
                        width, height = phone.screen_size()
                        if width > height:
                            break
                        time.sleep(0.5)
                    else:
                        raise RuntimeError("The Xtream catalogue did not rotate to landscape.")
                    phone.await_node("cat_title", f"Conta {label}")
                    phone.await_node("xtream_catalog_query", "Teste")
                    phone.await_node(None, "● Seleção", evidence=f"{label}-series-rotation")
                finally:
                    phone.shell("wm user-rotation lock 0")
                    time.sleep(2)
                phone.shell("input keyevent KEYCODE_BACK")
                phone.await_node("settings_title", "Conteúdo")

            # Use the actual new Settings controls rather than seeding the pinned account.
            for label, excluded in (("Alpha", "Beta"), ("Beta", "Alpha")):
                phone.tap(phone.scroll_to("set_title", "Fonte do catálogo", "list"))
                phone.tap(phone.await_node(None, "Só Xtream — reprodução direta, sem Debrid"))
                phone.tap(phone.await_node(None, f"Conta {label}"))
                phone.tap(phone.await_node("nav_home"))
                phone.await_node("hero_title", f"Filme {label} Teste")
                phone.await_node("catalogue_scope_name", f"Xtream · Conta {label}", evidence=f"Scope-{label}-home")
                home_tree = ET.parse(phone.output / "last-window.xml")
                if any(f"Filme {excluded} Teste" == node.get("text") for node in home_tree.iter("node")):
                    raise RuntimeError(f"Home retained the other Xtream account while {label} was selected.")
                phone.tap(phone.await_node("nav_search"))
                query = phone.await_node("query")
                phone.tap(query)
                if query.get("text") == "Filme":
                    phone.shell("input keyevent KEYCODE_MOVE_END; input keyevent KEYCODE_DEL KEYCODE_DEL KEYCODE_DEL KEYCODE_DEL KEYCODE_DEL")
                phone.shell("input text Filme; input keyevent KEYCODE_ENTER")
                phone.await_node("status", "1 título para «Filme»", contains=True)
                phone.await_node("poster_title", f"Filme {label} Teste")
                phone.await_node("catalogue_scope_name", f"Xtream · Conta {label}", evidence=f"Scope-{label}-search")
                result_tree = ET.parse(phone.output / "last-window.xml")
                if any(f"Filme {excluded} Teste" == node.get("text") for node in result_tree.iter("node")):
                    raise RuntimeError(f"Search retained the other Xtream account while {label} was selected.")
                if label == "Alpha":
                    phone.tap(phone.await_node("catalogue_scope_change", "Alterar"))
                    phone.await_node("settings_title", "Conteúdo")
                    phone.await_node("set_title", "Fonte do catálogo", evidence="Scope-change-shortcut")

            # Suspend a real lookup to A, remove A through the normal app UI, then allow
            # the old response to finish. B is still configured but is not selected.
            phone.tap(phone.await_node("nav_settings"))
            phone.tap(phone.scroll_to("cat_title", "Conteúdo", "list"))
            phone.tap(phone.scroll_to("set_title", "Fonte do catálogo", "list"))
            phone.tap(phone.await_node(None, "Só Xtream — reprodução direta, sem Debrid"))
            phone.tap(phone.await_node(None, "Conta Alpha"))
            phone.tap(phone.await_node("nav_home"))
            phone.await_node("hero_title", "Filme Alpha Teste")
            phone.tap(phone.await_node("nav_search"))
            query = phone.await_node("query")
            phone.tap(query)
            if query.get("text") == "Filme":
                phone.shell("input keyevent KEYCODE_MOVE_END; input keyevent KEYCODE_DEL KEYCODE_DEL KEYCODE_DEL KEYCODE_DEL KEYCODE_DEL")
            delay["armed"].set()
            phone.shell("input text Filme; input keyevent KEYCODE_ENTER")
            if not delay["started"].wait(timeout=20):
                raise RuntimeError("Did not observe the suspended catalogue request for Alpha.")
            try:
                phone.tap(phone.await_node("nav_live"))
                phone.tap(phone.await_node("btn_lists", "Listas"))
                phone.tap(phone.await_node(None, "Remover uma lista", contains=True))
                phone.tap(phone.await_node(None, "Conta Alpha"))
                phone.await_node("btn_lists", "Listas")
            finally:
                delay["release"].set()
            phone.tap(phone.await_node("nav_search"))
            query = phone.await_node("query")
            if query.get("text") != "Filme":
                phone.tap(query)
                phone.shell("input text Filme; input keyevent KEYCODE_ENTER")
            phone.await_node(None, "A conta Xtream selecionada já não está disponível", evidence="Scope-removed-while-loading")
            tree = ET.parse(phone.output / "last-window.xml")
            if any(node.get("text", "") in {"Filme Alpha Teste", "Filme Beta Teste"} for node in tree.iter("node")):
                raise RuntimeError("Removed account or unrelated account supplied a visible search result.")
            phone.tap(phone.await_node("nav_home"))
            phone.await_node("home_notice_title", "A conta Xtream selecionada já não está disponível")
            phone.await_node("catalogue_scope_name", "Xtream · Conta indisponível", evidence="Scope-removed-home")
    print("Xtream round trip: account playback, strict switching and removal during a suspended request", flush=True)


def check_tv_catalogue_scope(phone):
    if not phone.tv:
        raise RuntimeError("This source-surface scenario requires an Android TV emulator.")
    with phone.temporary_preferences({
        "iptvLists": "[]", "vodSourceMovie": "xtream", "vodSourceSeries": "xtream",
        "vodXtreamAccount": "removed-fixture", "addons": "[]", "stremioAddons": "[]",
        "askedNotif": "1", "restoreSession": "0", "reduceMotion": "1", "introAnim": "0",
    }):
        phone.shell(
            f"am start -W -a android.intent.action.MAIN -c android.intent.category.LEANBACK_LAUNCHER"
            f" -n {ACTIVITY_PREFIX}MainActivity"
        )
        phone.await_node("cinema_tv_message", "Escolhe outra conta em Definições.", prefix=True)
        phone.await_node("catalogue_scope_name", "Xtream · Conta indisponível", evidence="tv-source-removed")
        phone.tap(phone.await_node("catalogue_scope_change", "Alterar"))
        phone.await_node("settings_title", "Conteúdo")
        phone.await_node("set_title", "Fonte do catálogo", evidence="tv-source-settings")
    print("Android TV: removed account, catalogue notice and settings shortcut verified.", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", required=True)
    parser.add_argument("--output", required=True, type=Path)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--guide-only", action="store_true")
    mode.add_argument("--archive-only", action="store_true")
    mode.add_argument("--search-only", action="store_true")
    mode.add_argument("--library-tv", action="store_true")
    mode.add_argument("--catalogue-scope-tv", action="store_true")
    mode.add_argument("--cinema", action="store_true")
    mode.add_argument("--xtream", action="store_true")
    args = parser.parse_args()
    no_video = args.guide_only or args.search_only or args.library_tv or args.catalogue_scope_tv
    for tool in (("adb",) if no_video else ("adb", "ffmpeg")):
        if shutil.which(tool) is None:
            parser.error(f"{tool} is required")
    args.output.mkdir(parents=True, exist_ok=True)
    phone = MobileEmulator(args.serial, args.output, guide_only=no_video or args.cinema)
    if args.guide_only:
        run_guide(phone)
        return
    if args.search_only:
        with serve_fixture(None) as port, phone.temporary_addons(port):
            verify_search_states(phone)
        return
    if args.library_tv:
        check_tv_library(phone)
        return
    if args.catalogue_scope_tv:
        check_tv_catalogue_scope(phone)
        return
    with tempfile.TemporaryDirectory(prefix="hf-android-catalog-") as temp:
        video = Path(temp) / "test.mp4"
        generate_video(video)
        if args.xtream:
            check_xtream_round_trip(phone, video)
            return
        if args.cinema:
            with serve_fixture(video, cinema=True) as port, phone.confirmed_fullscreen():
                try:
                    check_cinema(phone, port)
                except Exception:
                    with contextlib.suppress(subprocess.SubprocessError):
                        (phone.output / "cinema-crash.txt").write_bytes(phone.adb("logcat", "-d", "-b", "crash", "-t", "150"))
                        (phone.output / "cinema-stack.txt").write_text(phone.shell("dumpsys activity activities"))
                    raise
            return
        with serve_fixture(video) as port, phone.temporary_addons(port), phone.confirmed_fullscreen():
            try:
                if args.archive_only:
                    check_archive(phone, port)
                    return
                run_scenario(phone)
                check_search_states(phone)
                check_library_filter(phone)
                check_archive(phone, port)
                phone.check_release_history()
            except Exception:
                with contextlib.suppress(subprocess.SubprocessError):
                    (args.output / "last-anr.txt").write_text(phone.shell("dumpsys activity lastanr"))
                with contextlib.suppress(subprocess.SubprocessError):
                    (args.output / "anr-events.txt").write_bytes(phone.adb("logcat", "-d", "-b", "events", "-s", "am_anr"))
                raise
    print("Android mobile: metadata-only, unreachable and playable catalogues verified. Decoded video frame captured.")


if __name__ == "__main__":
    main()
