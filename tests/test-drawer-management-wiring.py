from pathlib import Path
import xml.etree.ElementTree as ET
r=Path(__file__).resolve().parents[1]; j=r/'app/src/main/java/com/gt30pro/launcher'
s=(j/'InstalledDrawerSurface.java').read_text(); a=(j/'DrawerAppearanceStore.java').read_text(); adapter=(j/'AppGridAdapter.java').read_text()
for token in ('grid.setOnItemLongClickListener','showActions(app)','setHiddenFolder','isHiddenFolder(app)','ic_hidden_folder','Ganti ikon dari gambar','Kembalikan ikon asli','Ganti nama','Tambahkan ke favorit','Sembunyikan ke folder tersembunyi','Uninstall aplikasi','Intent.ACTION_DELETE','Uri.fromParts("package"','Intent.ACTION_OPEN_DOCUMENT','onActivityResult','ACTION_SCROLL_FORWARD','ACTION_SCROLL_BACKWARD','showHidden()', 'appearance.hide(app.component,false)', 'appearance.display(InstalledApps.load(activity.getApplicationContext()),false)'):
 assert token in (s+(j/'AppDrawerActivity.java').read_text()+(j/'SuperAppActivity.java').read_text()),token
assert 'VoiceToggleDrawable.drawTrack' not in s, 'switch frame around the drawer grid must be removed'
assert 'getItem(position)' in adapter and '10f*SharedSearchGeometry.CSS_MM*scale' in adapter and 'ui.soft(plate,ui.canvas,false)' in adapter
assert '8*1024*1024' in a and '"content".equals(uri.getScheme())' in a and 'encoded.renameTo(dest)' in a and 'raw.delete()' in a
assert 'REQUEST_DELETE_PACKAGES' in (r/'app/src/main/AndroidManifest.xml').read_text()
for path in ('backup_rules.xml','data_extraction_rules.xml'):
 root=ET.parse(r/'app/src/main/res/xml'/path).getroot();exclusions={(e.get('domain'),e.get('path')) for e in root.iter('exclude')}
 assert ('file','drawer-icons/') in exclusions and ('sharedpref','drawer_customization.xml') in exclusions
preview=(r/'preview/drawer-preview.js').read_text()
assert 'drawer-preview-pagination' not in preview
assert "addItem('Folder tersembunyi','folder',samples.length,true)" in preview
assert "matched.push(folder)" in preview, 'hidden folder stays the final item after filtered apps'
assert 'entry.folder' in preview and 'drawer-preview-folder' in (r/'preview/super-app.css').read_text()
assert 'drawer-hidden-folder' not in preview and 'drawer-hidden-folder' not in (r/'preview/super-app.css').read_text()
assert (r/'app/src/main/res/drawable/ic_hidden_folder.xml').exists()
print('Drawer actions, final folder app icon, system-confirmed uninstall, private bounded image import, backup, frameless grid and accessible paging wired')
