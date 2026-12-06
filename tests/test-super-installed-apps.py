#!/usr/bin/env python3
"""Static wiring checks; launcher catalog/UI behavior still needs Android device testing."""
from pathlib import Path
root=Path(__file__).resolve().parents[1]; java=root/'app/src/main/java/com/gt30pro/launcher'
superapp=(java/'SuperAppActivity.java').read_text(); drawer=(java/'AppDrawerActivity.java').read_text(); catalog=(java/'InstalledApps.java').read_text(); adapter=(java/'AppGridAdapter.java').read_text(); html=(root/'preview/index.html').read_text(); surface=(java/'ModuleGridSurface.java').read_text(); modules_src=(java/'SuperModules.java').read_text(); cells=(java/'ModuleCells.java').read_text(); drawer_surface=(java/'InstalledDrawerSurface.java').read_text()
assert 'InstalledApps.load(' in drawer_surface
assert 'info.loadIcon(pm)' in catalog and 'setImageDrawable(info.icon)' in adapter
assert 'Intent.ACTION_MAIN' in catalog and 'Intent.CATEGORY_LAUNCHER' in catalog and 'flattenToShortString()' in catalog
assert 'InstalledApps.launch(activity,app.component)' in drawer_surface
assert 'setComponent(component)' in catalog and 'ActivityNotFoundException | SecurityException' in catalog
# The Super App page hosts the native module grid over the shared shell.
assert 'new ModuleGridSurface(this, this::cancelPendingSwipe)' in superapp and 'moduleGrid.setVisible(!drawerMode)' in superapp
assert 'moduleGrid.destroy()' in superapp and 'moduleGrid.onResume()' in superapp
assert 'ACTION_DELETE' not in superapp and 'DELETE_PACKAGES' not in superapp
for module in ('"clock",R.drawable.ic_module_clock,"Jam Dunia",ClockActivity.class','"calendar",R.drawable.ic_module_calendar,"Kalender",CalendarActivity.class','"weather",R.drawable.ic_weather_sun,"Cuaca",WeatherActivity.class','"timetable",R.drawable.ic_module_timetable,"Jadwal Mengajar",TimeTableActivity.class','"notes",R.drawable.ic_module_notes,"Catatan",NotesActivity.class','"farm",R.drawable.ic_module_farm,"Game",FarmEditorActivity.class'):
    assert module in modules_src, module
assert 'module_cells_v1' in surface and 'ModuleCells.serialize(cells, moduleIds())' in surface and 'handle.postDelayed' not in surface
assert 'ModuleCells.move(cells,' in surface and 'ModuleCells.resolve(' in surface
assert 'ViewConfiguration.getLongPressTimeout()' in surface and 'setTranslationZ' in surface and 'performClick()' in surface
assert 'GridGeometry.area(activity,' in surface and 'SharedAppearance.gridColumns(activity)' in surface and 'SharedAppearance.gridRows(activity)' in surface
assert 'serialize' in cells and 'resolve' in cells and 'move' in cells
assert 'id="superAddApp"' not in html and 'Preview tidak dapat membaca aplikasi perangkat' in html and 'id="superManageDialog"' in html
print('Native module grid wiring, cell persistence, launcher catalog and preview notice OK')
# User's frequency option counts successful launcher-initiated openings, not global usage.
assert 'context.startActivity(intent)' in catalog and 'launcher_app_usage' in catalog
assert catalog.index('context.startActivity(intent)') < catalog.index('usage.edit().putLong')
assert 'PACKAGE_USAGE_STATS' not in (root/'app/src/main/AndroidManifest.xml').read_text()
for file in ('backup_rules.xml','data_extraction_rules.xml'):
 assert 'path="launcher_app_usage.xml"' in (root/'app/src/main/res/xml'/file).read_text()
print('Launcher-initiated open counting and privacy wiring OK')
assert 'setOnItemLongClickListener' in drawer_surface and 'launcher_favorites' in drawer_surface
assert 'Collator.getInstance' in catalog
assert 'favorite_badge' in adapter and 'Tekan lama' in adapter
for file in ('backup_rules.xml','data_extraction_rules.xml'):
 assert 'path="launcher_favorites.xml"' in (root/'app/src/main/res/xml'/file).read_text()
print('Search and local favorites wiring OK')

# Filtering is synchronous and retained when the list is re-sorted, avoiding stale asynchronous results.
assert 'adapter.setQuery(s)' in drawer_surface and 'applyQuery();' in adapter and 'query=value' in adapter

assert 'id="superSearch" type="search" placeholder="Cari..."' in html and 'class="super-search-icon" aria-hidden="true"' in html
assert 'pointer-events:none' in html and 'assets/notes-search.svg' in html
