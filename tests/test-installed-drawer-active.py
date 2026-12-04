from pathlib import Path
r=Path(__file__).resolve().parents[1]
j=r/'app/src/main/java/com/gt30pro/launcher'
surface=(j/'InstalledDrawerSurface.java').read_text()
for name in ('AppDrawerActivity','SuperAppActivity'):
 s=(j/(name+'.java')).read_text()
 active=s[s.index('@Override protected void onCreate'):s.index('private void createPreviousList()')]
 assert 'new InstalledDrawerSurface(this)' in active and 'installedDrawer.setVisible(drawerMode)' in active, name
 assert 'installedDrawer.setVisible(drawerMode)' in s[s.index('void setPage('):]
 assert 'installedDrawer.onResume()' in s and 'installedDrawer.onPause()' in s and 'installedDrawer.destroy()' in s
 assert 'setJavaScriptEnabled(false)' in s and 'setAllowFileAccess(false)' in s
for required in ('InstalledApps.load(activity.getApplicationContext())','InstalledApps.launch(activity,app.component)',
                 'grid.setAdapter(adapter)','search.addTextChangedListener','adapter.setQuery(s)',
                 'Intent.ACTION_PACKAGE_ADDED','Intent.ACTION_PACKAGE_REMOVED','Intent.ACTION_PACKAGE_REPLACED',
                 'token!=generation','!resumed','!visible','activity.isDestroyed()',
                 'activity.unregisterReceiver(packages)','activity.isFinishing()', 'setOnItemLongClickListener'):
 assert required in surface,required
manifest=(r/'app/src/main/AndroidManifest.xml').read_text()
assert 'android.intent.category.LAUNCHER' in manifest and '<queries>' in manifest
assert 'launcher_app_usage' in (j/'InstalledApps.java').read_text()
html=(r/'preview/super-app.html').read_text();css=(r/'preview/super-app-android.css').read_text()
assert 'Preview browser tidak dapat membaca aplikasi perangkat' in html
assert '.drawer-preview-notice, .drawer-preview-area, .drawer-preview-pagination {display:none !important;}' in css
assert 'drawer-preview.js' not in html and 'drawer-preview.js' not in (r/'tools/prepare_super_assets.py').read_text()
assert '<script' not in html and 'form-action \'none\'' in html
assert '#superSearchInput { visibility:hidden; }' in css
assert 'new SharedSearchGeometry(w,density,scale)' in surface
assert 'new AppGridAdapter(activity,true)' in surface and 'DrawerGridGeometry.columns' in surface
assert 'new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT)' in surface
assert 'ic_notes_search' not in surface and 'ui.soft(search' not in surface
adapter=(j/'AppGridAdapter.java').read_text()
assert 'shared?"fonts/Nunito.ttf":"fonts/Doto.ttf"' in adapter and 'SharedAppearance.iconScale(context)' in adapter
assert 'setImageDrawable(info.icon)' in adapter and 'setQuery(CharSequence value)' in adapter
print('Both active shared pages bind native launcher catalog, search, launch, refresh and cleanup; browser notice and WebView isolation OK')
