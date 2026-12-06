from pathlib import Path
import xml.etree.ElementTree as ET
r=Path(__file__).resolve().parents[1]; j=r/'app/src/main/java/com/gt30pro/launcher'
s=(j/'InstalledDrawerSurface.java').read_text(); a=(j/'DrawerAppearanceStore.java').read_text(); adapter=(j/'AppGridAdapter.java').read_text()
for token in ('grid.setOnItemLongClickListener','showActions(app)','setHiddenFolder','isHiddenFolder(app)','ic_hidden_folder','Ganti ikon','Ikon asli','Ganti nama','Tambah favorit','Hapus favorit','Sembunyikan','Uninstall','Intent.ACTION_DELETE','Uri.fromParts("package"','Intent.ACTION_OPEN_DOCUMENT','onActivityResult','ACTION_SCROLL_FORWARD','ACTION_SCROLL_BACKWARD','showHidden()', 'appearance.hide(app.component,false)', 'appearance.display(InstalledApps.load(activity.getApplicationContext()),false)'):
 assert token in (s+(j/'AppDrawerActivity.java').read_text()+(j/'SuperAppActivity.java').read_text()),token
assert 'VoiceToggleDrawable.drawTrack' not in s, 'switch frame around the drawer grid must be removed'
assert 'getItem(position)' in adapter and 'adapter.setPlateSize(' in s and 'ui.appIconPlate(plate)' in adapter
assert 'appButtonPixels' not in (j/'SharedSearchGeometry.java').read_text() and 'APP_BUTTON_MM' not in (j/'SharedSearchGeometry.java').read_text()
assert 'COMPLEX_UNIT_MM' in (j/'SharedSearchGeometry.java').read_text()
# Final-page horizontal paging continues to Super App instead of wrapping.
assert 'direction>0 && adapter.pageIndex()>=adapter.pageCount()-1' in s
assert '((AppDrawerActivity)activity).openSuper()' in s
assert '((SuperAppActivity)activity).setPage(false,true)' in s
assert 'boolean movePage(int direction){return setPage(direction>0?page+1:page-1);}' in adapter
# Compact app-actions dialog: borderless panel, short labels and icon-only top-right close.
for token in ('app_actions_dialog','Ganti ikon','Ikon asli','Hapus favorit','Tambah favorit','Sembunyikan','ic_dialog_cancel','setContentDescription("Tutup")','ui.soft(close,ui.control,false)'):
 assert token in s,token
assert '8*1024*1024' in a and '"content".equals(uri.getScheme())' in a and 'encoded.renameTo(dest)' in a and 'raw.delete()' in a
assert 'REQUEST_DELETE_PACKAGES' in (r/'app/src/main/AndroidManifest.xml').read_text()
for path in ('backup_rules.xml','data_extraction_rules.xml'):
 root=ET.parse(r/'app/src/main/res/xml'/path).getroot();exclusions={(e.get('domain'),e.get('path')) for e in root.iter('exclude')}
 assert ('file','drawer-icons/') in exclusions and ('sharedpref','drawer_customization.xml') in exclusions
preview=(r/'preview/drawer-preview.js').read_text()
assert 'drawer-preview-pagination' not in preview
assert "addItem('Folder tersembunyi','folder',samples.length,true)" in preview
assert "matched.push(folder)" in preview, 'hidden folder stays the final item after filtered apps'
assert 'entry.folder' in preview and 'drawer-preview-folder' in preview
css=(r/'preview/super-app.css').read_text()
assert '.drawer-preview-icon,.module-preview-icon {color:var(--ink);}' in css  # every drawer icon shares the settings-icon ink
assert 'drawer-hidden-folder' not in preview and 'drawer-hidden-folder' not in (r/'preview/super-app.css').read_text()
assert (r/'app/src/main/res/drawable/ic_hidden_folder.xml').exists()
print('Drawer actions, final folder app icon, system-confirmed uninstall, private bounded image import, backup, frameless dialog/grid and accessible paging wired')
