#!/usr/bin/env python3
"""Rasterize the existing app icons and the original Cinema stage for SceneGraph."""
import argparse
from pathlib import Path
import subprocess
import tempfile
from xml.etree import ElementTree as ET

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
OUTPUT = ROOT / "roku/images"
ICONS = {
    "home": "home", "search": "search", "vod": "movie", "library": "library",
    "live": "live", "settings": "settings", "explore": "explore", "downloads": "download",
}
NS = "{http://schemas.android.com/apk/res/android}"


def build(dest):
    for name, source in ICONS.items():
        vector = ET.parse(ROOT / f"app/src/main/res/drawable/ic_{source}.xml").getroot()
        svg = ET.Element("svg", xmlns="http://www.w3.org/2000/svg", viewBox="0 0 24 24")
        for path in vector.findall("path"):
            ET.SubElement(svg, "path", fill="#F5F2ED", d=path.attrib[NS + "pathData"])
        with tempfile.TemporaryDirectory() as directory:
            filename = Path(directory) / "glyph.svg"
            ET.ElementTree(svg).write(filename)
            raster = Path(directory) / "glyph.png"
            subprocess.run(["inkscape", str(filename), f"--export-filename={raster}",
                            "--export-width=72", "--export-height=72"], check=True, capture_output=True)
            with Image.open(raster) as icon:
                icon.convert("RGBA").save(dest / f"cinema_nav_{name}.png", optimize=True)

    w, h = 480, 270
    stage = Image.new("RGB", (w, h))
    shade = Image.new("RGBA", (w, h))
    surface = stage.load()
    overlay = shade.load()

    def clamp(value):
        return min(1, max(0, value))

    for y in range(h):
        fy = y / (h - 1)
        for x in range(w):
            fx = x / (w - 1)
            # Warm projector reflection from the right; cool, quiet negative space for typography.
            warm = max(0, 1 - ((fx - .88) / .70) ** 2 - ((fy - .46) / .68) ** 2) ** 1.65
            plum = max(0, 1 - ((fx - .56) / .65) ** 2 - ((fy - .67) / .53) ** 2) ** 1.8
            floor = 1 - .37 * clamp((fy - .72) / .28)
            surface[x, y] = tuple(round((base + warm * rise + plum * bias) * floor)
                                 for base, rise, bias in [(18, 56, 21), (13, 20, 8), (29, 23, 26)])
            left = 1 - clamp((fx - .26) / .46)
            bottom = clamp((fy - .40) / .60)
            alpha = 1 - (1 - .94 * left) * (1 - bottom ** 1.60)
            overlay[x, y] = (21, 13, 28, round(255 * alpha))
    stage.save(dest / "cinema_stage.png", optimize=True)
    shade.save(dest / "cinema_blend.png", optimize=True)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    if args.check:
        with tempfile.TemporaryDirectory() as directory:
            temp = Path(directory)
            build(temp)
            for candidate in temp.glob("*.png"):
                with Image.open(candidate) as actual, Image.open(OUTPUT / candidate.name) as expected:
                    assert (actual.mode, actual.size, actual.tobytes()) == (expected.mode, expected.size, expected.tobytes()), candidate.name
            print("10 Roku Cinema assets match")
    else:
        build(OUTPUT)


if __name__ == "__main__":
    main()
