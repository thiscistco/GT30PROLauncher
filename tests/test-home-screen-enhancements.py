from pathlib import Path
import xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]; java=root/'app/src/main/java/com/gt30pro/launcher'
main=(java/'MainActivity.java').read_text(); sup=(java/'SuperAppActivity.java').read_text(); settings=(java/'LauncherSettingsActivity.java').read_text(); html=(root/'preview/index.html').read_text()
a='{http://schemas.android.com/apk/res/android}'
manifest=ET.parse(root/'app/src/main/AndroidManifest.xml').getroot(); receiver=manifest.find("application/receiver[@%sname='.ScreenLockAdmin']" % a)
assert receiver is not None and receiver.get(a+'permission')=='android.permission.BIND_DEVICE_ADMIN'
policy=ET.parse(root/'app/src/main/res/xml/screen_lock_admin.xml').getroot(); assert policy.find('uses-policies/force-lock') is not None
for text in ('public boolean onDoubleTap(MotionEvent e)', 'lockHomeScreen();', 'policy.isAdminActive(admin)', 'ACTION_ADD_DEVICE_ADMIN', 'policy.lockNow()'): assert text in main
assert 'HomeGesture.twoFingerUp' in main and 'MotionEvent.ACTION_POINTER_UP' in main and 'AppDrawerActivity.class' in main
assert 'home_swipe_time' not in main and 'doubleSwipeWindow' not in sup
surface=(java/'ModuleGridSurface.java').read_text()
assert 'PREFS="super_app", CELLS_KEY="module_cells_v1"' in surface and 'ModuleCells.resolve(prefs().getString(CELLS_KEY,null), moduleIds(), cellCount)' in surface
assert 'ModuleCells.move(cells,' in (java/'ModuleGridSurface.java').read_text() and 'ViewConfiguration.getLongPressTimeout()' in (java/'ModuleGridSurface.java').read_text()
assert '#superGrid > * { position:absolute;' in html and 'super-reorder.js?v=7' in html
for text in ('new Switch(this)', 'setOnCheckedChangeListener', 'themeChoices()', 'Mulai voice command', 'tanpa kata pemicu'): assert text in settings
assert 'Buka chat lokal' not in settings and 'Model AI lokal' not in settings
for f in ('backup_rules.xml','data_extraction_rules.xml'): assert 'path="ai/"' not in (root/'app/src/main/res/xml'/f).read_text()
print('Screen lock consent, two-finger swipe, alphabetical grid and command-only settings OK')
