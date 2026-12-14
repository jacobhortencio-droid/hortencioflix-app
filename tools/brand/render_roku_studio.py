"""Generate the original optical-iris artwork used by Roku Settings."""
from pathlib import Path
from math import exp, hypot, sin
from PIL import Image, ImageDraw, ImageFilter

def render() -> Image.Image:
    w,h=960,540
    im=Image.new("RGB",(w,h))
    pixels=im.load()
    for y in range(h):
        for x in range(w):
            p=exp(-((x-790)/360)**2-((y-61)/151)**2)
            q=exp(-((x-10)/310)**2-((y-420)/320)**2)
            beam=exp(-((y-(153-0.12*x))/37)**2)*max(0,(x-225)/735)
            wave=sin(hypot(x-829,(y-65)*1.78)/17)*p
            pixels[x,y]=(int(19+43*p+20*q+24*beam+2*wave), int(13+15*p+5*q+9*beam), int(24+30*p+9*q+14*beam+3*wave))
    rings=Image.new("RGBA",im.size)
    d=ImageDraw.Draw(rings)
    for n,r in enumerate((64,91,128,181,251,325,404)):
        cx,cy=829,51
        d.arc((cx-r,cy-r*.66,cx+r,cy+r*.66),12,191,fill=(250,168,143,84-n*8),width=1+(n%2))
        d.arc((cx-r-3,cy-r*.66-2,cx+r+3,cy+r*.66+2),194,331,fill=(212,100,149,40-n*4),width=1)
    return Image.alpha_composite(im.convert("RGBA"),rings.filter(ImageFilter.GaussianBlur(.42))).convert("RGB")

if __name__=="__main__":
    render().save(Path(__file__).resolve().parents[2]/"roku/images/settings_studio.jpg",quality=92,optimize=True,progressive=False)
