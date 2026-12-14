import unittest
from pathlib import Path
from xml.etree import ElementTree as ET

ROOT = Path(__file__).resolve().parents[3]
MAIN = ROOT / 'app/src/main'
RES = MAIN / 'res'
ANDROID = '{http://schemas.android.com/apk/res/android}'


def luminance(value):
    rgb = (v / 255 for v in bytes.fromhex(value.lstrip('#')))
    linear = (v / 12.92 if v <= 0.04045 else ((v + 0.055) / 1.055) ** 2.4 for v in rgb)
    return sum(w * v for w, v in zip((0.2126, 0.7152, 0.0722), linear))


class CinemaContract(unittest.TestCase):
    def test_launcher_and_adaptive_layers(self):
        app = ET.parse(MAIN / 'AndroidManifest.xml').find('application')
        self.assertEqual(app.get(ANDROID + 'banner'), '@drawable/banner')
        for key, name in [('icon', 'ic_launcher'), ('roundIcon', 'ic_launcher_round')]:
            self.assertEqual(app.get(ANDROID + key), '@mipmap/' + name)
            icon = ET.parse(RES / f'mipmap-anydpi-v26/{name}.xml')
            for part, resource in [('background', '@color/hf_brand_ink'),
                                   ('foreground', '@drawable/ic_launcher_fg'),
                                   ('monochrome', '@drawable/ic_launcher_mono')]:
                self.assertEqual(icon.find(part).get(ANDROID + 'drawable'), resource)
            for density in ('mdpi', 'hdpi', 'xhdpi', 'xxhdpi', 'xxxhdpi'):
                self.assertTrue((RES / f'mipmap-{density}/{name}.png').is_file())

    def test_roku_launch_and_motion_assets(self):
        roku = ROOT / 'roku'
        manifest = dict(line.split('=', 1) for line in (roku / 'manifest').read_text().splitlines() if '=' in line)
        self.assertEqual(manifest['splash_color'], '#0B1019')
        for size in ('hd', 'fhd'):
            for key, name in [('mm_icon_focus', 'icon'), ('splash_screen', 'splash')]:
                self.assertEqual(manifest[f'{key}_{size}'], f'pkg:/images/{name}_{size}.png')
        intro = ET.parse(roku / 'components/widgets/IntroScreen.xml')
        for node in intro.findall('.//Poster') + intro.findall('.//SoundEffect'):
            self.assertTrue((roku / node.get('uri').removeprefix('pkg:/')).is_file())
        self.assertEqual(intro.find('.//Timer').get('duration'), intro.find('.//Animation').get('duration'))

    def test_cinema_text_and_focus_contrast(self):
        colors = {c.get('name'): luminance(c.text) for c in ET.parse(RES / 'values/brand_palette.xml').getroot()}
        for bg in ('cinema_night', 'cinema_surface', 'cinema_raised'):
            for fg in ('cinema_text', 'cinema_muted', 'cinema_amber'):
                with self.subTest(bg=bg, fg=fg):
                    self.assertGreaterEqual((colors[fg] + .05) / (colors[bg] + .05), 4.5)
        self.assertGreaterEqual((luminance('#FF9650') + .05) / (luminance('#201016') + .05), 4.5)
