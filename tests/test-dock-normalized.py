from pathlib import Path
import xml.etree.ElementTree as ET
for name in ('star','grid','settings'):
 root=ET.parse('preview/assets/dock-'+name+'.svg').getroot()
 circles=[(float(x.get('cx')),float(x.get('cy')),float(x.get('r'))) for x in root]
 x0=min(x-r for x,y,r in circles);x1=max(x+r for x,y,r in circles)
 y0=min(y-r for x,y,r in circles);y1=max(y+r for x,y,r in circles)
 assert abs((x0+x1)/2-6.5)<.001 and abs((y0+y1)/2-6.5)<.001
 assert abs(max(x1-x0,y1-y0)-12.72)<.001
 xml=Path('app/src/main/res/drawable/ic_dock_'+name+'.xml').read_text()
 paths=ET.fromstring(xml)[0].get('{http://schemas.android.com/apk/res/android}pathData')
 assert paths.count(' a')==2*len(circles)
print('Dock glyph bounds centered and normalized for Android and preview')
