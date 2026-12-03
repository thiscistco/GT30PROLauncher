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
assert '.drawer-preview-notice {display:none !important;}' in css
assert '<script' not in html and 'form-action \'none\'' in html
print('Both active shared pages bind native launcher catalog, search, launch, refresh and cleanup; browser notice and WebView isolation OK')
