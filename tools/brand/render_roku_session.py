"""Generate original Sessão da Noite surfaces and an OFL display font subset."""
from math import exp
from pathlib import Path

from PIL import Image
from fontTools import subset
from fontTools.ttLib import TTFont

ROOT = Path(__file__).resolve().parents[2]
IMAGES = ROOT / "roku" / "images"

def make_surfaces():
    w, h = 480, 270
    base = Image.new("RGB", (w, h))
    veil = Image.new("RGBA", (w, h))
    card = Image.new("RGBA", (4, 64))
    for y in range(h):
        for x in range(w):
            u, v = x / (w - 1), y / (h - 1)
            light = exp(-((u - .80) / .49)**2 - ((v - .23) / .49)**2)
            pr = exp(-((u - .97) / .28)**2 - ((v - .02) / .52)**2)
            base.putpixel((x, y), (10+int(9*light+19*pr), 17+int(27*light+5*pr), 17+int(26*light)))
            left = .97 / (1 + exp((u - .49) * 14))
            bottom = min(.99,max(0,(v - .47)/.52)**1.65)
            top = .34 * max(0,1-v*5)**1.25
            alpha = 1-(1-left)*(1-bottom)*(1-top)
            veil.putpixel((x, y), (10,17,17,round(255*alpha)))
    for y in range(64):
        for x in range(4):
            card.putpixel((x,y),(8,14,14,round(245*(y/63)**1.65)))
    base.save(IMAGES/"session_base.jpg", quality=91, optimize=True, progressive=False)
    veil.save(IMAGES/"session_veil.png", optimize=True)
    card.save(IMAGES/"session_card_shade.png", optimize=True)

def make_font(path):
    font = TTFont(path, recalcTimestamp=False)
    o = subset.Options()
    o.recalc_timestamp = False
    s = subset.Subsetter(options=o)
    s.populate(unicodes=list(range(0x20,0x0180))+list(range(0x2000,0x2070)))
    s.subset(font)
    names = {1:"HF Session Serif",2:"Regular",3:"HF Session Serif Regular 1",4:"HF Session Serif Regular",6:"HFSessionSerif-Regular",16:"HF Session Serif",17:"Regular"}
    for record in font["name"].names:
        if record.nameID in names:
            record.string = names[record.nameID].encode(record.getEncoding())
    font.save(ROOT/"roku"/"fonts"/"HFSessionSerif-Regular.ttf")

if __name__ == "__main__":
    import sys
    make_surfaces()
    if len(sys.argv) == 2:
        make_font(Path(sys.argv[1]))
