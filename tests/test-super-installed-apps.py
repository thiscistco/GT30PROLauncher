#!/usr/bin/env python3
"""Static wiring checks; launcher catalog/UI behavior still needs Android device testing."""
from pathlib import Path
root=Path(__file__).resolve().parents[1]; java=root/'app/src/main/java/com/gt30pro/launcher'
superapp=(java/'SuperAppActivity.java').read_text(); drawer=(java/'AppDrawerActivity.java').read_text(); catalog=(java/'InstalledApps.java').read_text(); adapter=(java/'AppGridAdapter.java').read_text(); html=(root/'preview/index.html').read_text()
assert 'InstalledApps.load(' in superapp and 'InstalledApps.load(' in drawer
assert 'info.loadIcon(pm)' in catalog and 'setImageDrawable(info.icon)' in adapter
assert 'button.setImageDrawable(app==null?getPackageManager().getDefaultActivityIcon():app.icon)' in superapp
assert 'button.setImageTintList(null); button.clearColorFilter()' in superapp
assert 'Intent.ACTION_MAIN' in catalog and 'Intent.CATEGORY_LAUNCHER' in catalog and 'flattenToShortString()' in catalog
assert 'InstalledApps.launch(this,key)' in superapp and 'InstalledApps.launch(this,info.component)' in drawer
assert 'setComponent(component)' in catalog and 'ActivityNotFoundException | SecurityException' in catalog
assert 'selected_apps' in superapp and 'putStringSet' in superapp and 'isDestroyed()' in superapp
assert 'Tidak tersedia:' in superapp and 'getDefaultActivityIcon()' in superapp
assert 'Cari aplikasi' in superapp and 'setChecked(chosen.contains(key))' in superapp and 'removeViewAt(i)' in superapp
assert 'sortModules(moduleGrid)' in superapp and 'Collator.getInstance' in superapp
assert 'ACTION_DELETE' not in superapp and 'DELETE_PACKAGES' not in superapp
assert 'id="superAddApp"' not in html and 'Preview tidak dapat membaca aplikasi perangkat' in html and 'id="superManageDialog"' in html
print('Installed app shortcuts: shared icon source, selection, removal, alphabetical sorting, unavailable handling and preview notice wired OK')
# User's frequency option counts successful launcher-initiated openings, not global usage.
assert 'context.startActivity(intent)' in catalog and 'launcher_app_usage' in catalog
assert catalog.index('context.startActivity(intent)') < catalog.index('usage.edit().putLong')
assert 'Sering dibuka lewat launcher ini' in drawer and 'Reset hitungan' in drawer and 'AppSort.compare' in drawer
assert 'PACKAGE_USAGE_STATS' not in (root/'app/src/main/AndroidManifest.xml').read_text()
for file in ('backup_rules.xml','data_extraction_rules.xml'):
 assert 'path="launcher_app_usage.xml"' in (root/'app/src/main/res/xml'/file).read_text()
print('Drawer sort and privacy wiring OK')
assert 'ic_notes_star' in superapp and 'renderSuggestions()' in superapp and 'target.performClick()' in superapp
assert 'moduleGrid.getChildAt(i)' in superapp and 'getContentDescription()' in superapp
assert 'setOnItemLongClickListener' in drawer and 'launcher_favorites' in drawer
assert 'AppSort.compareFavorites' in drawer and 'getBoolean("frequent",false)' in drawer
assert 'favorite_badge' in adapter and 'Tekan lama' in adapter
for file in ('backup_rules.xml','data_extraction_rules.xml'):
 assert 'path="launcher_favorites.xml"' in (root/'app/src/main/res/xml'/file).read_text()
print('Search and local favorites wiring OK')

# Filtering is synchronous and retained when the list is re-sorted, avoiding stale asynchronous results.
assert 'adapter.setQuery(s)' in drawer and 'applyQuery();' in adapter and 'query=value' in adapter

assert 'superSearch.setHint("Cari...")' in superapp and 'setCompoundDrawablesRelative(searchIcon' in superapp
assert 'id="superSearch" type="search" placeholder="Cari..."' in html and 'class="super-search-icon" aria-hidden="true"' in html
assert 'pointer-events:none' in html and 'assets/notes-search.svg' in html
