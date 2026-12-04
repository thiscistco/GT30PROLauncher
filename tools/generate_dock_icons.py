#!/usr/bin/env python3
"""Normalize the three existing dot glyphs for equal, centered dock bounds."""
from pathlib import Path
import xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
for name,source in [('star','notes-star'),('grid','notes-grid'),('settings','module-settings')]:
    svg=ET.parse(root/'preview/assets'/f'{source}.svg').getroot()
    circles=[(float(c.get('cx')),float(c.get('cy')),float(c.get('r'))) for c in svg if c.tag.endswith('circle')]
    minx=min(x-r for x,y,r in circles); maxx=max(x+r for x,y,r in circles)
    miny=min(y-r for x,y,r in circles); maxy=max(y+r for x,y,r in circles)
    scale=10/max(maxx-minx,maxy-miny); cx=(minx+maxx)/2; cy=(miny+maxy)/2
    dots=[(6.5+(x-cx)*scale,6.5+(y-cy)*scale,r*scale) for x,y,r in circles]
    content='<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 13 13" fill="white">\n'+''.join(f'  <circle cx="{x:.4f}" cy="{y:.4f}" r="{r:.4f}" />\n' for x,y,r in dots)+'</svg>\n'
    (root/'preview/assets'/f'dock-{name}.svg').write_text(content)
    paths=' '.join(f'M{x-r:.4f},{y:.4f} a{r:.4f},{r:.4f} 0,1 0,{2*r:.4f},0 a{r:.4f},{r:.4f} 0,1 0,{-2*r:.4f},0' for x,y,r in dots)
    content=f'<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="26dp" android:height="26dp" android:viewportWidth="13" android:viewportHeight="13">\n    <path android:fillColor="#FFFFFFFF" android:pathData="{paths}" />\n</vector>\n'
    (root/'app/src/main/res/drawable'/f'ic_dock_{name}.xml').write_text(content)
