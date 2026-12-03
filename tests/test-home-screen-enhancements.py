from pathlib import Path
import xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]; java=root/'app/src/main/java/com/gt30pro/launcher'
main=(java/'MainActivity.java').read_text(); sup=(java/'SuperAppActivity.java').read_text(); settings=(java/'LauncherSettingsActivity.java').read_text(); download=(java/'ModelDownload.java').read_text(); html=(root/'preview/index.html').read_text()
a='{http://schemas.android.com/apk/res/android}'
manifest=ET.parse(root/'app/src/main/AndroidManifest.xml').getroot(); receiver=manifest.find("application/receiver[@%sname='.ScreenLockAdmin']" % a)
assert receiver is not None and receiver.get(a+'permission')=='android.permission.BIND_DEVICE_ADMIN'
policy=ET.parse(root/'app/src/main/res/xml/screen_lock_admin.xml').getroot(); assert policy.find('uses-policies/force-lock') is not None
for text in ('public boolean onDoubleTap(MotionEvent e)', 'lockHomeScreen();', 'policy.isAdminActive(admin)', 'ACTION_ADD_DEVICE_ADMIN', 'policy.lockNow()'): assert text in main
assert 'HomeGesture.twoFingerUp' in main and 'MotionEvent.ACTION_POINTER_UP' in main and 'AppDrawerActivity.class' in main
assert 'home_swipe_time' not in main and 'doubleSwipeWindow' not in sup
for text in ('sortModules(container)', 'sortModules(moduleGrid)', 'Collator.getInstance', 'params.height=cellHeight'): assert text in sup
assert '#superGrid > * { aspect-ratio:1; height:auto; }' in html and 'super-reorder.js?v=6' in html
for text in ('new Switch(this)', 'setOnCheckedChangeListener', 'themeChoices()', 'ModelDownload.start(this,index)', 'ModelDownload.cancel()', 'ModelDownload.delete(this,index)', 'runtime chatbot belum tersedia'): assert text in settings
for text in ('639446688L', '2497280256L', '7485fe6f11af29433bc51cab58009521f205840f5b4ae3a32fa7f92e8534fdf5', 'bc640142c66e1fdd12af0bd68f40445458f3869b', '9465e63a22add5354d9bb4b99e90117043c7124007664907259bd16d043bb031', 'setInstanceFollowRedirects(false)', '"https"', 'MessageDigest.getInstance("SHA-256")', 'ModelIntegrity.matches(m.bytes,received,m.sha,digest.digest())', 'temp.renameTo(model(app,index))', 'if(temp.exists())temp.delete()', 'setReadTimeout'): assert text in download
for f in ('backup_rules.xml','data_extraction_rules.xml'): assert 'domain="file" path="ai/"' in (root/'app/src/main/res/xml'/f).read_text()
print('Screen lock consent, two-finger swipe, alphabetical grid, actionable settings and pinned verified model download wiring OK')
