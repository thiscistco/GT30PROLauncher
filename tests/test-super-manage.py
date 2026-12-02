from pathlib import Path
r=Path(__file__).resolve().parents[1];j=r/'app/src/main/java/com/gt30pro/launcher'
s=(j/'SuperAppActivity.java').read_text();u=(j/'BottomSwipeActivity.java').read_text();d=(j/'AppDrawerActivity.java').read_text();html=(r/'preview/index.html').read_text()
for token in ('toggleSort()', '"frequent_sort"','SuperAppOrder.compare(', 'moduleCount(', 'container.setOnLongClickListener', 'spacer.setOnLongClickListener', '"Tambah aplikasi", "Edit nama pintasan", "Hapus pintasan"', 'showAppPicker()', 'editShortcut(key)', 'confirmRemoveShortcut(key)', '"super_app_aliases"', 'selected.remove(key)', 'Aplikasi dan datanya tidak akan dihapus.', 'R.drawable.ic_dock_settings,"Setelan Super App"', 'LauncherSettingsActivity.class'):
 assert token in s,token
for activity in (s,d):
 assert 'if (!drawerMode)' in activity and 'LauncherSettingsActivity.class' in activity and 'android.provider.Settings.ACTION_SETTINGS' in activity
 assert 'else if("/open-settings".equals(uri.getPath())) openCurrentSettings();' in activity
assert 'getBoolean("frequent_sort",false)' in s and 'ic_sort_favorite' in s and 'private void showSort()' not in s
assert 'if(state==null) recordBuiltInOpen()' in u and 'onNewIntent(android.content.Intent intent)' in u and 'count==Long.MAX_VALUE?count:count+1' in u
assert 'addModule(container' in s and 'openModule(activity)' in s and 'usage.edit().putLong(id' not in s
assert 'ACTION_DELETE' not in s and 'DELETE_PACKAGES' not in s
assert 'android:fillViewport="true"' in (r/'app/src/main/res/layout/activity_super_app.xml').read_text()
assert 'id="superAddApp"' not in html and 'id="superSort"' in html and 'id="superManageDialog"' in html
for f in ('backup_rules.xml','data_extraction_rules.xml'):
 text=(r/'app/src/main/res/xml'/f).read_text();assert 'path="super_app_aliases.xml"' in text and 'path="launcher_app_usage.xml"' in text
print('Super sort, launcher-only counts, long-press management, aliases and settings routing OK')
