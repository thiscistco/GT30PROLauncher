#!/usr/bin/env python3
"""App palette contrast, Android/preview parity and icon-only navigation controls."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
html=(root/'preview/index.html').read_text(); ui=(root/'app/src/main/java/com/gt30pro/launcher/AppUi.java').read_text()
settings=(root/'app/src/main/java/com/gt30pro/launcher/LauncherSettingsActivity.java').read_text()
tokens=(root/'app/src/main/java/com/gt30pro/launcher/SharedThemeTokens.java').read_text();css_tokens=(root/'preview/theme-tokens.css').read_text()
light={'bg':'e5e5e5','card':'e9eaec','text':'20242b','muted':'484d55','control':'e9eaec','accent':'9f3d12','red':'a92a1d'}
dark={'bg':'292d32','card':'30353c','text':'f5f6f8','muted':'d4d7dd','control':'30353c','accent':'ffb000','red':'ff776f'}
def lum(c):
 v=[int(c[i:i+2],16)/255 for i in (0,2,4)]; v=[x/12.92 if x<=.04045 else ((x+.055)/1.055)**2.4 for x in v];return sum(a*b for a,b in zip(v,(.2126,.7152,.0722)))
def contrast(a,b):
 x,y=sorted((lum(a),lum(b)));return (y+.05)/(x+.05)
# Check the active rules, not the historical fallback tokens earlier in the CSS.
shared=html[html.index('/* Shared refined neumorphism'):html.index('/* ===== Punch-hole')]
for palette in (light,dark):
 for name in ('bg','card','text','muted','control'):
  color=palette[name]; assert f'#{color}' in css_tokens and ('0xFF'+color.upper()) in tokens, name
 for foreground in ('text','muted','red','accent'):
  for background in ('bg','card','control'): assert contrast(palette[foreground],palette[background])>=4.5,(foreground,background)
for name in ('ClockActivity','CalendarActivity','WeatherActivity','SuperAppActivity','AppDrawerActivity','TimeTableActivity','NotesActivity','LauncherSettingsActivity'):
 src=(root/'app/src/main/java/com/gt30pro/launcher'/f'{name}.java').read_text()
 assert 'new AppUi(this' in src, name
assert 'context instanceof MainActivity || context instanceof FarmEditorActivity' in ui
for key in ('card','control','day','event'):
 assert f'--cal-{key}:var(--theme-light-card)' in shared and f'--cal-{key}:var(--theme-dark-card)' in shared
assert '--cal-bg:var(--theme-dark-canvas)' in shared and '--cal-bg:var(--theme-light-canvas)' in shared
assert 'dayColor = palette.control' in (root/'app/src/main/java/com/gt30pro/launcher/CalendarActivity.java').read_text()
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
print('Shared refined palette contrast, accessible icon settings, home icon and Android parity: OK')
