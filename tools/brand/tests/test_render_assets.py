import sys
import tempfile
import unittest
from io import BytesIO
from pathlib import Path
from xml.etree import ElementTree

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import render_assets as brand


class BrandAssetsTest(unittest.TestCase):
    def test_palette_and_nine_patch_markers(self):
        for source, target in brand.COLOR_PAIRS:
            self.assertEqual(brand.cinema_rgb(source), bytes(target))
        nine_patch = brand.cinema_raster(brand.menu_background(brand.AMBER))
        self.assertEqual(nine_patch.getpixel((10, 0)), (0, 0, 0, 255))
        self.assertEqual(nine_patch.getpixel((0, 10)), (0, 0, 0, 255))
        self.assertEqual(nine_patch.getpixel((10, 10)), (255, 193, 107, 255))
        self.assertEqual(nine_patch.getpixel((0, 0))[3], 0)

    def test_glass_nine_patch_preserves_clear_center_and_focus_contrast(self):
        outline = brand.home_glass_tile((0, 0, 0, 0), (233, 245, 255, 255), (12, 15, 20, 255))
        self.assertEqual(outline.size, (42, 42))
        self.assertEqual(outline.getpixel((20, 20))[3], 0)
        self.assertEqual(outline.getpixel((20, 0)), (0, 0, 0, 255))
        self.assertEqual(outline.getpixel((0, 20)), (0, 0, 0, 255))
        self.assertEqual(outline.getpixel((1, 1)), (12, 15, 20, 255))
        focus = brand.home_glass_tile((55, 77, 100, 235), (220, 239, 255, 205))
        self.assertEqual(focus.getpixel((20, 20)), (55, 77, 100, 235))

    def test_alpha_and_transparent_rgb_preserved(self):
        original = Image.new("RGBA", (3, 1))
        original.putdata([(255, 77, 105, 0), (255, 77, 105, 128), (255, 197, 90, 255)])
        result = brand.cinema_raster(original)
        self.assertEqual(result.getpixel((0, 0)), (255, 77, 105, 0))
        self.assertEqual(result.getpixel((1, 0)), (223, 83, 86, 128))
        self.assertEqual(result.getpixel((2, 0)), (255, 193, 107, 255))
        self.assertEqual(original.getpixel((1, 0)), (255, 77, 105, 128))

    def test_equivalence_rejects_damage_but_not_compression_changes(self):
        image = Image.new("RGBA", (8, 8), (255, 193, 107, 80))
        expected = BytesIO()
        image.save(expected, format="PNG", optimize=True)
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "asset.png"
            image.save(path, compress_level=0)
            self.assertTrue(brand.equivalent(path, expected.getvalue()))
            image.putpixel((0, 0), (255, 193, 107, 81))
            image.save(path)
            self.assertFalse(brand.equivalent(path, expected.getvalue()))
            path.write_bytes(b"invalid")
            self.assertFalse(brand.equivalent(path, expected.getvalue()))

    def test_android_palette_and_vectors(self):
        root = ElementTree.parse(brand.ANDROID / "values/brand_palette.xml").getroot()
        colors = {node.attrib["name"]: node.text for node in root}
        for key, reference in (("hf_brand_ink", brand.INK), ("cinema_night", brand.INK),
                               ("hf_brand_amber", brand.AMBER), ("cinema_amber", brand.AMBER),
                               ("cinema_coral", brand.CORAL), ("cinema_text", brand.BONE)):
            self.assertEqual(colors[key], brand.CINEMA_HEX[reference])
        self.assertIn(b'#DF5356', brand.vector(False))
        self.assertIn(b'#FFC16B', brand.vector(False))
        self.assertNotIn(b'#FF4D69', brand.vector(False))
        self.assertNotIn(b'#DF5356', brand.vector(True))


if __name__ == "__main__":
    unittest.main()
