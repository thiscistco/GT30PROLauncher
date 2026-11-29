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
assert 'startDragAndDrop' in superapp and 'ModuleOrder.parse(' in superapp
assert 'ACTION_DELETE' not in superapp and 'DELETE_PACKAGES' not in superapp
assert 'id="superAddApp"' in html and 'Preview tidak dapat membaca aplikasi perangkat' in html
print('Installed app shortcuts: shared icon source, selection, removal, reorder, unavailable handling and preview notice wired OK')
