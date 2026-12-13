#!/usr/bin/env python3
"""Render the Hortêncioflix identity with its bundled Poppins font and Pillow."""

import argparse
import math
import struct
import wave
from io import BytesIO
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont


ROOT = Path(__file__).resolve().parents[2]
ANDROID = ROOT / "app/src/main/res"
ROKU = ROOT / "roku/images"
INK = "#0F1014"
BONE = "#F6EFE4"
CORAL = "#FF4D69"
AMBER = "#FFC55A"
GARNET = "#9F2146"
WHITE = "#FFFFFF"

# Each facet is authored on the same 100-unit grid. The offset edges
# leave an open aperture in the centre at even the smallest icon size.
FACETS = (
    (CORAL, ((0, 21), (29, 4), (29, 37), (68, 37), (68, 58), (29, 58), (29, 81), (0, 98))),
    (GARNET, ((0, 80), (29, 63), (29, 81), (0, 98))),
    (AMBER, ((72, 20), (100, 3), (100, 79), (72, 96), (72, 63), (44, 63), (55, 42), (72, 42))),
)

ASSETS = {}


def png(path, image):
    stream = BytesIO()
    image.save(stream, format="PNG", optimize=True)
    ASSETS[path] = stream.getvalue()


def mark(size, facets=FACETS):
    canvas = Image.new("RGBA", (size * 4, size * 4))
    draw = ImageDraw.Draw(canvas)
    for color, points in facets:
        draw.polygon([(round(x * size * .04), round(y * size * .04)) for x, y in points], fill=color)
    return canvas.resize((size, size), Image.Resampling.LANCZOS)


def place(canvas, artwork, x, y):
    canvas.alpha_composite(artwork, (round(x), round(y)))


def center(canvas, artwork, y):
    place(canvas, artwork, (canvas.width - artwork.width) / 2, y)


def wordmark(width, height):
    canvas = Image.new("RGBA", (width, height))
    draw = ImageDraw.Draw(canvas)
    font_file = ANDROID / "font/poppins_bold.ttf"
    size = height
    parts = (("Hortêncio", BONE), ("flix", AMBER))
    for size in range(height, 0, -1):
        font = ImageFont.truetype(str(font_file), size)
        left, top, right, bottom = draw.textbbox((0, 0), "Hortêncioflix", font=font, anchor="ls")
        if right - left <= .97 * width and bottom - top <= .86 * height:
            break
    x = (width - right - left) / 2
    y = (height - bottom - top) / 2
    for label, color in parts:
        draw.text((x, y), label, font=font, anchor="ls", fill=color)
        x += draw.textlength(label, font=font)
    return canvas


def glow(size):
    # Compute falloff on a small grid and resize smoothly for the largest asset.
    small = Image.new("RGBA", (160, 160))
    small.putdata([
        (116, 29, 53, round(118 * max(0, 1 - ((x - 79.5) / 80) ** 2 - ((y - 79.5) / 80) ** 2) ** 3))
        for y in range(160)
        for x in range(160)
    ])
    return small.resize((size, size), Image.Resampling.LANCZOS)


def matte(width, height):
    canvas = Image.new("RGBA", (width, height), INK)
    halo = glow(height)
    center(canvas, halo, -height * .11)
    draw = ImageDraw.Draw(canvas)
    for offset, color in ((0, "#2F2029"), (.038, "#1D171F")):
        draw.line((
            (width * (.16 + offset), height * .84),
            (width * (.77 + offset), height * .12),
        ), fill=color, width=max(1, height // 540))
    return canvas


def lockup(width, height):
    canvas = matte(width, height)
    symbol = mark(round(height * .31))
    center(canvas, symbol, height * .19)
    rule_width = width * .075
    y = round(height * .56)
    ImageDraw.Draw(canvas).rectangle(
        ((round((width - rule_width) / 2), y), (round((width + rule_width) / 2), y + height // 450)),
        fill=AMBER,
    )
    center(canvas, wordmark(round(width * .52), round(height * .18)), height * .6)
    return canvas.convert("RGB")


def legacy_icon(size, round_mask):
    scaled_size = size * 4
    canvas = Image.new("RGBA", (scaled_size, scaled_size), INK)
    symbol = mark(round(scaled_size * .57))
    center(canvas, symbol, (scaled_size - symbol.height) / 2)
    mask = Image.new("L", canvas.size)
    draw = ImageDraw.Draw(mask)
    bounds = (0, 0, scaled_size - 1, scaled_size - 1)
    if round_mask:
        draw.ellipse(bounds, fill=255)
    else:
        draw.rounded_rectangle(bounds, radius=round(scaled_size * .23), fill=255)
    canvas.putalpha(mask)
    return canvas.resize((size, size), Image.Resampling.LANCZOS)


def vector(monochrome):
    lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        '    android:width="108dp" android:height="108dp"',
        '    android:viewportWidth="108" android:viewportHeight="108">',
        '    <group android:translateX="31" android:translateY="31" android:scaleX="0.46" android:scaleY="0.46">',
    ]
    for color, points in FACETS:
        if monochrome and color == GARNET:
            continue
        coordinates = " L".join(f"{x},{y}" for x, y in points)
        lines.append(f'        <path android:fillColor="{WHITE if monochrome else color}" android:pathData="M{coordinates} Z" />')
    return "\n".join(lines + ["    </group>", "</vector>", ""]).encode()


def menu_background(color):
    canvas = Image.new("RGBA", (22, 22))
    draw = ImageDraw.Draw(canvas)
    draw.rounded_rectangle((1, 1, 20, 20), radius=5, fill=color)
    # Nine-patch borders define the stretchable middle and the content bounds.
    draw.line((9, 0, 12, 0), fill="#000000")
    draw.line((0, 9, 0, 12), fill="#000000")
    draw.line((6, 21, 15, 21), fill="#000000")
    draw.line((21, 6, 21, 15), fill="#000000")
    return canvas


def sound():
    rate = 22050
    frames = bytearray()
    voices = (
        (146.83, 0, .66, .22),
        (220.0, .14, .64, .14),
        (329.63, .335, .66, .09),
    )
    for frame in range(rate):
        time = frame / rate
        sample = 0.0
        for frequency, start, duration, amplitude in voices:
            elapsed = time - start
            if 0 <= elapsed < duration:
                envelope = min(1, elapsed / .05) * (1 - elapsed / duration) ** 2
                phase = math.tau * frequency * elapsed
                sample += amplitude * envelope * (math.sin(phase) + .14 * math.sin(phase * 2))
        frames.extend(struct.pack("<h", round(sample * 32767)))
    stream = BytesIO()
    with wave.open(stream, "wb") as audio:
        audio.setparams((1, 2, rate, 0, "NONE", "not compressed"))
        audio.writeframes(frames)
    return stream.getvalue()


def generate():
    for density, size in (("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)):
        png(ANDROID / f"mipmap-{density}/ic_launcher.png", legacy_icon(size, False))
        png(ANDROID / f"mipmap-{density}/ic_launcher_round.png", legacy_icon(size, True))
    ASSETS[ANDROID / "drawable/ic_launcher_fg.xml"] = vector(False)
    ASSETS[ANDROID / "drawable/ic_launcher_mono.xml"] = vector(True)
    png(ANDROID / "drawable-xxhdpi/logo_mark.png", mark(288))
    png(ANDROID / "drawable-xxhdpi/logo_mark_left.png", mark(288, FACETS[:2]))
    png(ANDROID / "drawable-xxhdpi/logo_mark_right.png", mark(288, FACETS[2:]))
    png(ANDROID / "drawable-xxhdpi/logo_wordmark.png", wordmark(611, 100))
    png(ANDROID / "drawable-xhdpi/banner.png", lockup(320, 180))
    png(ANDROID / "drawable-xxhdpi/banner.png", lockup(640, 360))
    for name, size in (("icon_hd", (290, 218)), ("icon_fhd", (540, 405))):
        canvas = matte(*size)
        symbol = mark(round(canvas.height * .56))
        center(canvas, symbol, (canvas.height - symbol.height) / 2)
        png(ROKU / f"{name}.png", canvas.convert("RGB"))
    png(ROKU / "splash_hd.png", lockup(1280, 720))
    png(ROKU / "splash_fhd.png", lockup(1920, 1080))
    png(ROKU / "intro_logo.png", mark(400))
    png(ROKU / "intro_logo_left.png", mark(400, FACETS[:2]))
    png(ROKU / "intro_logo_right.png", mark(400, FACETS[2:]))
    png(ROKU / "intro_glow.png", glow(700))
    png(ROKU / "home_menu_focus.9.png", menu_background(AMBER))
    png(ROKU / "home_menu_footprint.9.png", menu_background("#2A2225"))
    png(ROKU / "wordmark.png", wordmark(888, 170))
    ASSETS[ROKU.parent / "sounds/intro.wav"] = sound()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="verify checked-in artwork")
    args = parser.parse_args()
    generate()
    changed = []
    for path, contents in ASSETS.items():
        if args.check:
            if not path.is_file() or path.read_bytes() != contents:
                changed.append(str(path.relative_to(ROOT)))
        else:
            path.write_bytes(contents)
    if changed:
        parser.exit(1, "Different assets:\n" + "\n".join(changed) + "\n")
    print(f"{'Verified' if args.check else 'Rendered'} {len(ASSETS)} brand assets")


if __name__ == "__main__":
    main()
