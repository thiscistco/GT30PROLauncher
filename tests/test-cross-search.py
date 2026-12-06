#!/usr/bin/env python3
"""Static wiring checks for cross-page search (Python 3 stdlib only).

Behavior is covered by device/preview testing; these checks pin the wiring.
"""
from pathlib import Path
root=Path(__file__).resolve().parents[1]; java=root/'app/src/main/java/com/gt30pro/launcher'
sup=(java/'SuperAppActivity.java').read_text(); appdrw=(java/'AppDrawerActivity.java').read_text()
search=(java/'SuperSearchSurface.java').read_text(); panel=(java/'SearchSuggestions.java').read_text(); mods=(java/'SuperModules.java').read_text()
query=(java/'SearchQuery.java').read_text(); drawer_surface=(java/'InstalledDrawerSurface.java').read_text(); grid=(java/'ModuleGridSurface.java').read_text()
android_css=(root/'preview/super-app-android.css').read_text(); shell=(root/'preview/super-app.html').read_text(); fixture=(root/'preview/drawer-preview.js').read_text(); css=(root/'preview/super-app.css').read_text()

# Pure matching helper + module catalog are shared by grid and search.
assert 'static boolean matches(String label, String query)' in query and 'clean(' in query
assert 'class SearchSuggestions' in panel and 'MAX_ROWS' in panel and 'SETTINGS_LABEL' in panel
assert 'InstalledApps.launch(' in panel and 'SuperModules.open(' in panel
for literal in ('"Jam Dunia"','"Kalender"','"Cuaca"','"Jadwal Mengajar"','"Catatan"','"Game"'):
    assert literal in mods, literal
assert 'SuperModules.ALL' in grid and 'module_cells_v1' in grid

# Super page overlay: native transparent input on both activities, toggled per page.
for name, src in (('SuperAppActivity', sup), ('AppDrawerActivity', appdrw)):
    assert 'new SuperSearchSurface(this, this::openCurrentSettings)' in src, name
    assert 'searchSurface.setVisible(!drawerMode)' in src, name
    assert 'searchSurface.onResume()' in src and 'searchSurface.destroy()' in src, name
assert 'setJavaScriptEnabled(false)' in sup and 'setJavaScriptEnabled(false)' in appdrw

# Drawer page: grid live-filter retained, suggestions fed by the displayed catalog.
assert 'new SearchSuggestions(activity, this::openDeviceSettings)' in drawer_surface
assert 'adapter.setQuery(s)' in drawer_surface and 'suggestions.update(s)' in drawer_surface
assert 'suggestions.setApps(' in drawer_surface
assert 'openDeviceSettings' in drawer_surface and 'Settings.ACTION_SETTINGS' in drawer_surface

# Search field hidden on the super targets as well as drawer targets.
assert '#dark-super' in android_css and '#superSearchInput' in android_css

# Shell hosts the suggestion container (populated by the browser fixture).
assert 'id="superSuggestions"' in shell

# Browser fixture: Super App module grid (super mode only) + cross-page suggestions.
assert 'super-modules-area' in fixture and 'Jam Dunia' in fixture and 'Jadwal Mengajar' in fixture
assert 'openHostTarget' in fixture and 'renderSuggestions' in fixture
assert "'setelan'" in fixture and 'super-suggestions' in css
print('Cross-page search wiring OK')
