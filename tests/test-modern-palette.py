#!/usr/bin/env python3
"""App palette contrast, Android/preview parity and icon-only navigation controls."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
html=(root/'preview/index.html').read_text(); ui=(root/'app/src/main/java/com/gt30pro/launcher/AppUi.java').read_text()
settings=(root/'app/src/main/java/com/gt30pro/launcher/LauncherSettingsActivity.java').read_text()
light={'bg':'e5e5e5','card':'e5e5e5','text':'242424','muted':'555555','control':'e5e5e5','selected':'9f3d12','selected-text':'ffffff','event':'e5e5e5','accent':'9f3d12','red':'a92a1d'}
dark={'bg':'000000','card':'10100e','text':'f7f3e8','muted':'c6beb0','control':'1e1b16','selected':'ffb000','selected-text':'1c1200','event':'181510','accent':'ffb000','red':'ff625a'}
def lum(c):
 v=[int(c[i:i+2],16)/255 for i in (0,2,4)]; v=[x/12.92 if x<=.04045 else ((x+.055)/1.055)**2.4 for x in v];return sum(a*b for a,b in zip(v,(.2126,.7152,.0722)))
def contrast(a,b):
 x,y=sorted((lum(a),lum(b)));return (y+.05)/(x+.05)
for palette in (light,dark):
 for name,color in palette.items():
  if name=='selected-text' and color=='ffffff': assert '--app-selected-text:#fff;' in html and 'Color.WHITE' in ui
  else: assert f'--app-{name}:#{color}' in html and ('0xFF'+color.upper()) in ui, name
 for foreground in ('text','muted'):
  for background in ('bg','card','control','event'): assert contrast(palette[foreground],palette[background])>=4.5,(foreground,background)
 assert contrast(palette['selected-text'],palette['selected'])>=4.5
 for foreground in ('red','accent'): assert contrast(palette[foreground],palette['card'])>=4.5
# All launcher-owned app pages share the neutral light palette; calendar has its own CSS tokens.
for name in ('ClockActivity','CalendarActivity','WeatherActivity','SuperAppActivity','AppDrawerActivity','TimeTableActivity','NotesActivity','LauncherSettingsActivity'):
 src=(root/'app/src/main/java/com/gt30pro/launcher'/f'{name}.java').read_text()
 assert 'new AppUi(this)' in src, name
for key in ('bg','card','control','day','event'):
 assert f'--cal-{key}:#e5e5e5' in html
assert '--cal-text:#242424' in html and '--cal-muted:#555555' in html and '--cal-border:#b8b8b8' in html
assert 'dayColor = palette.control' in (root/'app/src/main/java/com/gt30pro/launcher/CalendarActivity.java').read_text()
assert '--cal-bg:#000000' in html and '--app-bg:#000000' in html
assert dark['bg']=='000000'
assert re.search(r'<button id="tabHome"[^>]*aria-label="Homescreen"[^>]*><span class="nav-home" aria-hidden="true"></span></button>',html)
assert 'assets/notes-home.svg' in html
svg=ET.parse(root/'preview/assets/notes-home.svg').getroot(); vec=ET.parse(root/'app/src/main/res/drawable/ic_notes_home.xml').getroot(); path=list(vec)[0].get('{http://schemas.android.com/apk/res/android}pathData'); coords=re.findall(r'M([0-9.]+),([0-9.]+) a([0-9.]+),[0-9.]+',path)
assert len(coords)==len(svg)>5
for node,(x,y,r) in zip(svg,coords): assert abs(float(node.get('cx'))-float(x)-float(r))<1e-5 and abs(float(node.get('cy'))-float(y))<1e-5
for choice,icon in [('System','system'),('Light','light'),('Dark','dark')]:
 button=re.search(r'<button[^>]*id="settingsTheme'+choice+r'"([^>]*)>(.*?)</button>',html)
 assert button and 'aria-label=' in button[1] and 'title=' in button[1] and 'aria-pressed=' in button[1] and 'calendar-theme-'+icon in button[2]
 assert 'ic_calendar_theme_'+icon in settings
assert 'choice.setContentDescription' in settings and 'choice.setSelected(active)' in settings and 'dp(48)' in settings
assert 'putString("theme",value)' in settings
print('E-paper / AMOLED palette contrast, accessible icon settings, home icon and Android parity: OK')
