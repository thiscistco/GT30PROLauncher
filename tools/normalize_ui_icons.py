#!/usr/bin/env python3
"""Normalize owned glyph bounds to the Super App timetable reference, preserving dot shapes.
Run after regenerating icon sources. Speech icons and review buttons are excluded.
"""
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]; assets=root/'preview/assets'; drawable=root/'app/src/main/res/drawable'
ref=ET.parse(assets/'module-timetable.svg').getroot(); refdots=[(float(e.get('cx')),float(e.get('cy')),float(e.get('r'))) for e in ref]
target=max(max(x+r for x,y,r in refdots)-min(x-r for x,y,r in refdots),max(y+r for x,y,r in refdots)-min(y-r for x,y,r in refdots))
for vector in sorted(drawable.glob('ic_*.xml')):
 name=vector.stem[3:].replace('_','-'); svg=assets/(name+'.svg')
 if name.startswith('voice-') or not svg.exists() or (len(sys.argv)>1 and name not in sys.argv[1:]):continue
 source=ET.parse(svg).getroot(); dots=[(float(c.get('cx')),float(c.get('cy')),float(c.get('r'))) for c in source if c.tag.endswith('circle')]
 if not dots:raise ValueError(svg)
 x0=min(x-r for x,y,r in dots);x1=max(x+r for x,y,r in dots);y0=min(y-r for x,y,r in dots);y1=max(y+r for x,y,r in dots)
 scale=target/max(x1-x0,y1-y0);cx=(x0+x1)/2;cy=(y0+y1)/2
 norm=[(6.5+(x-cx)*scale,6.5+(y-cy)*scale,r*scale) for x,y,r in dots]
 fmt=lambda x: f'{x:.6f}'.rstrip('0').rstrip('.')
 svg.write_text('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 13 13" fill="#ffffff">\n'+''.join(f'  <circle cx="{fmt(x)}" cy="{fmt(y)}" r="{fmt(r)}" />\n' for x,y,r in norm)+'</svg>\n')
 previous=vector.read_text(); width=re.search(r'android:width="([^"]+)"',previous).group(1);height=re.search(r'android:height="([^"]+)"',previous).group(1)
 path=' '.join(f'M{fmt(x-r)},{fmt(y)} a{fmt(r)},{fmt(r)} 0 1,0 {fmt(2*r)},0 a{fmt(r)},{fmt(r)} 0 1,0 {fmt(-2*r)},0 z' for x,y,r in norm)
 vector.write_text(f'<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="{width}" android:height="{height}" android:viewportWidth="13" android:viewportHeight="13">\n    <path android:fillColor="#FFFFFF" android:pathData="{path}" />\n</vector>\n')
if len(sys.argv)==1 or 'module-farm' in sys.argv[1:]:
 (assets/'editor-game.svg').write_bytes((assets/'module-farm.svg').read_bytes())
