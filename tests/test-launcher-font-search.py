from pathlib import Path
import hashlib,xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1];java=root/'app/src/main/java/com/gt30pro/launcher';res=root/'app/src/main/res';ns='{http://schemas.android.com/apk/res/android}'
font=root/'app/src/main/assets/fonts/Nunito.ttf'; compiled=res/'font/nunito.ttf'; preview=root/'preview/assets/fonts/Nunito.ttf'
assert hashlib.sha256(font.read_bytes()).digest()==hashlib.sha256(compiled.read_bytes()).digest()==hashlib.sha256(preview.read_bytes()).digest()
assert not (root/'app/src/main/assets/fonts/Doto.ttf').exists()
assert not (root/'app/src/main/res/font/doto.ttf').exists()
assert not (root/'preview/assets/fonts/Doto.ttf').exists()
styles=ET.parse(res/'values/themes.xml').getroot();theme=next(e for e in styles.findall('style') if e.get('name')=='AppTheme');assert any(e.get('name')=='android:fontFamily' and e.text=='@font/nunito' for e in theme.findall('item'))
for dialog in ('LauncherDialogDark','LauncherDialogLight'):
 e=next(e for e in styles.findall('style') if e.get('name')==dialog);assert any(i.get('name')=='android:fontFamily' and i.text=='@font/nunito' for i in e.findall('item'))
# The shared shell draws the search field for both pages; Android supplies a transparent
# filtering input over it, so the native activities no longer build their own search view.
preview_html=(root/'preview/index.html').read_text()
assert ':is(#superSearch,#drawerSearch)' in preview_html and 'font:800 2.8mm Nunito' in preview_html
for name in ('SuperAppActivity','AppDrawerActivity'):
 s=(java/(name+'.java')).read_text();assert 'setJavaScriptEnabled(false)' in s
surface=(java/'InstalledDrawerSurface.java').read_text()
assert 'AppUi.nunito(activity,Typeface.BOLD)' in surface
print('Nunito is the only launcher font; shared search surface typography: OK')
