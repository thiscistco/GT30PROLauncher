from pathlib import Path
import hashlib,xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1];java=root/'app/src/main/java/com/gt30pro/launcher';res=root/'app/src/main/res';ns='{http://schemas.android.com/apk/res/android}'
font=root/'app/src/main/assets/fonts/Doto.ttf'; compiled=res/'font/doto.ttf'; preview=root/'preview/assets/fonts/Doto.ttf'
assert hashlib.sha256(font.read_bytes()).digest()==hashlib.sha256(compiled.read_bytes()).digest()==hashlib.sha256(preview.read_bytes()).digest()
styles=ET.parse(res/'values/themes.xml').getroot();theme=next(e for e in styles.findall('style') if e.get('name')=='AppTheme');assert any(e.get('name')=='android:fontFamily' and e.text=='@font/doto' for e in theme.findall('item'))
for dialog in ('LauncherDialogDark','LauncherDialogLight'):
 e=next(e for e in styles.findall('style') if e.get('name')==dialog);assert any(i.get('name')=='android:fontFamily' and i.text=='@font/doto' for i in e.findall('item'))
for name in ('SuperAppActivity','AppDrawerActivity'):
 s=(java/(name+'.java')).read_text();assert 'setTypeface(doto)' in s and 'searchIcon.setBounds(0,0,dp(18),dp(18))' in s and 'setCompoundDrawablePadding(dp(4))' in s and 'setPaddingRelative(dp(14),0,dp(14),0)' in s and 'setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL)' in s
s=(java/'SuperAppActivity.java').read_text();d=(res/'layout/activity_app_drawer.xml').read_text();assert 'superSearch.setTextSize(14)' in s and 'android:textSize="14sp"' in d
print('Doto is launcher theme default; native search icon 18dp and search text Doto 14sp')
