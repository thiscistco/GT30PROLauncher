#!/usr/bin/env python3
"""Generate the launcher gear icon PNGs (legacy mipmaps; v26+ uses the adaptive icon)."""
import math
from pathlib import Path
from PIL import Image, ImageDraw

ROOT=Path(__file__).resolve().parents[1]
BG=(10,12,15,255)        # #FF0A0C0F
FG=(255,255,255,255)
TEETH=12

def gear_points(cx,cy,r_out,r_in,inner_out,inner_in):
    pts=[]
    step=2*math.pi/TEETH
    half_tooth=step*0.26
    half_root=step*0.16
    for i in range(TEETH):
        a=i*step
        for angle,radius in ((a-half_tooth,r_in),(a-half_tooth*0.62,r_out),(a+half_tooth*0.62,r_out),(a+half_tooth,r_in)):
            pts.append((cx+radius*math.cos(angle-math.pi/2), cy+radius*math.sin(angle-math.pi/2)))
    return pts

def render(size, round_icon):
    scale=4
    s=size*scale
    img=Image.new('RGBA',(s,s),(0,0,0,0))
    d=ImageDraw.Draw(img)
    if round_icon:
        d.ellipse([0,0,s-1,s-1], fill=BG)
    else:
        radius=s*0.22
        d.rounded_rectangle([0,0,s-1,s-1], radius=radius, fill=BG)
    c=s/2
    r_out=s*0.335; r_in=s*0.225; hole=s*0.085
    d.polygon(gear_points(c,c,r_out,r_in,None,None), fill=FG)
    d.ellipse([c-r_in*0.98,c-r_in*0.98,c+r_in*0.98,c+r_in*0.98], fill=FG)
    d.ellipse([c-hole,c-hole,c+hole,c+hole], fill=BG)
    return img.resize((size,size), Image.LANCZOS)

def main():
    for density,size in (('xxhdpi',144),('xxxhdpi',192)):
        for suffix,round_icon in (('ic_launcher.png',False),('ic_launcher_round.png',True)):
            out=ROOT/f'app/src/main/res/mipmap-{density}/{suffix}'
            render(size, round_icon).save(out, optimize=True)
            print('wrote', out)

if __name__=='__main__':
    main()
