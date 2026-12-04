from pathlib import Path
import re,xml.etree.ElementTree as ET
r=Path(__file__).resolve().parents[1];assets=r/'preview/assets'; vectors=r/'app/src/main/res/drawable'; ns='{http://schemas.android.com/apk/res/android}'
ref=ET.parse(assets/'module-timetable.svg').getroot()
def dots(svg): return [(float(e.get('cx')),float(e.get('cy')),float(e.get('r'))) for e in svg]
def bounds(d):return min(x-z for x,y,z in d),max(x+z for x,y,z in d),min(y-z for x,y,z in d),max(y+z for x,y,z in d)
a,b,c,d=bounds(dots(ref));target=max(b-a,d-c); assert abs(target-12.72)<.001
for vector in vectors.glob('ic_*.xml'):
 name=vector.stem[3:].replace('_','-');svg=assets/(name+'.svg')
 if name.startswith('voice-') or not svg.exists():continue
 pts=dots(ET.parse(svg).getroot());a,b,c,d=bounds(pts)
 assert abs((a+b)/2-6.5)<.001 and abs((c+d)/2-6.5)<.001 and abs(max(b-a,d-c)-target)<.001, name
 data=ET.parse(vector).getroot()[0].get(ns+'pathData')
 matches=re.findall(r'M([\d.]+),([\d.]+) a([\d.]+),[\d.]+',data);assert len(matches)==len(pts), name
 for (x,y,z),(left,cy,radius) in zip(pts,matches):
  assert abs(x-float(left)-float(radius))<.00001 and abs(y-float(cy))<.00001 and abs(z-float(radius))<.00001,name
print('Timetable-reference bounds and native/preview parity for all owned button glyphs OK')
