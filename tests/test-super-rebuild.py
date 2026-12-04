#!/usr/bin/env python3
from pathlib import Path
import subprocess, sys, tempfile
r=Path(__file__).resolve().parents[1]; java=(r/'app/src/main/java/com/gt30pro/launcher/SuperAppActivity.java').read_text();html=(r/'preview/super-app.html').read_text();css=(r/'preview/super-app.css').read_text();outer=(r/'preview/index.html').read_text()
active=java[java.index('@Override protected void onCreate'):java.index('private void createPreviousList()')]
assert 'sharedSuper.loadUrl(SHARED_SUPER_URL+switchHash(false))' in active and 'setContentView(sharedSuper)' in active
assert 'createPreviousList()' not in active and 'supportsVoice() { return true; }' in java
for x in ('setJavaScriptEnabled(false)','setDomStorageEnabled(false)','setAllowFileAccess(false)','setAllowContentAccess(false)','setAllowUniversalAccessFromFileURLs(false)','MIXED_CONTENT_NEVER_ALLOW','shouldOverrideUrlLoading','super.gt30.local','/super-app.html','/super-app.css','/theme-tokens.css','/assets/fonts/Doto.ttf','403,"Forbidden"'):
 assert x in java,x
assert 'SharedSuperClient' in java and 'onDestroy()' in java and 'sharedSuper.destroy()' in java
assert "default-src 'none'" in html and '<main class="super-app-surface"' in html and '<script' not in html
assert 'drawer-preview-grid' not in html and 'drawer-preview.js' not in html
assert 'drawer-preview-grid' in css and 'configureDrawerPreview' in outer
assert 'var(--theme-light-canvas)' in css and 'var(--theme-dark-canvas)' in css and ':target' in css
assert 'src="super-app.html"' in outer and 'setSharedMode' in outer
# Shared pages use a rounded search glyph and Nunito; the legacy drawer remains unchanged.
import re
search=html[html.index('<svg class="search-icon"'):html.index('</svg>')]
assert '<circle' in search and '<path' in search and 'stroke-linecap:round' in css
assert 'assets/fonts/Nunito.ttf' in css and 'Nunito' in css
assert '/assets/fonts/Nunito.ttf' in java
assert 'id="openAppDrawer"' in html and 'aria-current="page"' in html and '/open-drawer' in java
assert '<header class="super-header">' in html
drawer=(r/'app/src/main/java/com/gt30pro/launcher/AppDrawerActivity.java').read_text()
drawer_html=(r/'preview/drawer.html').read_text()
drawer_active=drawer[drawer.index('@Override protected void onCreate'):drawer.index('private void createPreviousList()')]
assert 'setContentView(sharedDrawer)' in drawer_active and 'createPreviousList()' not in drawer_active
for x in ('supportsVoice() { return true; }','setJavaScriptEnabled(false)','setAllowFileAccess(false)','/super-app.html','/open-super','request.isForMainFrame()','403,"Forbidden"','sharedDrawer.destroy()'):
 assert x in drawer,x
assert 'id="drawerSearchInput"' in drawer_html
for name in ('rounded-grid','rounded-star','rounded-settings'): assert 'data-icon="'+name+'"' in html
for icon in ('dock-star.svg','dock-grid.svg'):
 svg=(r/'preview/assets'/icon).read_text()
 assert all(circle in drawer_html for circle in re.findall(r'<circle[^>]*/>',svg)),icon
assert '/assets/fonts/Nunito.ttf' in drawer
assert '@keyframes to-super' in css and '@keyframes to-drawer' in css and 'prefers-reduced-motion:reduce' in css
assert 'installSharedSwipe' in outer and 'animatePage(' not in outer
assert '/open-settings' in java and '/open-settings' in drawer
assert 'sharedSuper.loadUrl(SHARED_SUPER_URL+switchHash(animate))' in java
assert 'sharedDrawer.loadUrl(SHARED_DRAWER_URL+switchHash(animate))' in drawer
assert 'SharedDockStyles.open(SuperAppActivity.this,path)' in java and 'SharedDockStyles.open(AppDrawerActivity.this,path)' in drawer
style=(r/'app/src/main/java/com/gt30pro/launcher/SharedDockStyles.java').read_text()
assert 'SequenceInputStream' in style and 'super-app/super-app-android.css' in style and '"/super-app.css".equals(path)' in style
assert 'shared_page_surface' in (r/'app/src/main/java/com/gt30pro/launcher/PageSwipeActivity.java').read_text()
assert 'id="openSuperApp"' in drawer_html and 'aria-current="page"' in drawer_html and '<script' not in drawer_html
assert 'src="drawer.html"' not in outer
assert 'id="superSearchInput"' in html and 'role="search"' in html and 'font-src \'self\'' in html
assert '#superPage > :not(#superSharedFrame) { display:none !important; }' in outer
for activity in ('ClockActivity','CalendarActivity','WeatherActivity','TimeTableActivity','NotesActivity','AppDrawerActivity'):
 assert (r/'app/src/main/java/com/gt30pro/launcher'/f'{activity}.java').exists()
with tempfile.TemporaryDirectory() as d:
 subprocess.run([sys.executable,str(r/'tools/prepare_super_assets.py'),d],check=True)
 for name in ('super-app.html','drawer.html','super-app.css','super-app-android.css','theme-tokens.css','assets/fonts/Doto.ttf','assets/fonts/Nunito.ttf'):
  assert (Path(d)/'super-app'/name).read_bytes()==(r/'preview'/name).read_bytes(),name
 assert not (Path(d)/'super-app/drawer-preview.js').exists()
 assert 'drawer-preview-grid' not in (Path(d)/'super-app/super-app.html').read_text()
print('Identical shared Super App assets, offline allowlist, lifecycle and non-destructive rebuild wired')
