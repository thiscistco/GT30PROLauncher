from pathlib import Path
r=Path(__file__).resolve().parents[1];j=r/'app/src/main/java/com/gt30pro/launcher'
s=(j/'SuperAppActivity.java').read_text();u=(j/'BottomSwipeActivity.java').read_text();d=(j/'AppDrawerActivity.java').read_text();html=(r/'preview/index.html').read_text();surface=(j/'ModuleGridSurface.java').read_text();modules_src=(j/'SuperModules.java').read_text();cells=(j/'ModuleCells.java').read_text();settings=(j/'LauncherSettingsActivity.java').read_text();reorder=(r/'preview/super-reorder.js').read_text()
# Live Super App surface: native module grid over the shared shell, drag to rearrange.
assert 'moduleGrid=new ModuleGridSurface(this, this::cancelPendingSwipe)' in s
assert 'new android.webkit.WebResourceResponse' in s and '/open-settings' in s
assert 'TileGesture' in surface and 'beginDrag()' in surface and 'OnTouchListener' in surface
assert 'ViewConfiguration.getLongPressTimeout()' in surface and 'setPointerCapture' not in surface
assert 'module_cells_v1' in surface and 'ModuleCells.serialize' in surface
assert 'dropAt(' in surface and 'ModuleCells.move(cells, modules.indexOf(module), target)' in surface
assert 'ModuleCells.resolve(prefs().getString(CELLS_KEY,null), moduleIds(), cellCount)' in surface
for token in ('"clock"', '"calendar"', '"weather"', '"timetable"', '"notes"', '"farm"'):
    assert token in modules_src
for module in ('ClockActivity.class', 'CalendarActivity.class', 'WeatherActivity.class', 'TimeTableActivity.class', 'NotesActivity.class', 'FarmEditorActivity.class'):
    assert module in modules_src
# Settings exposes the shared grid dimensions.
assert 'numberChoices("Kolom grid",GridGeometry.COLUMNS_MIN,GridGeometry.COLUMNS_MAX,GridGeometry.COLUMNS_DEFAULT,() -> SharedAppearance.gridColumns(this),v -> SharedAppearance.setGridColumns(this,v))' in settings
assert 'numberChoices("Baris grid",GridGeometry.ROWS_MIN,GridGeometry.ROWS_MAX,GridGeometry.ROWS_DEFAULT,() -> SharedAppearance.gridRows(this),v -> SharedAppearance.setGridRows(this,v))' in settings
# The browser fixture mirrors the same hold-and-drag free-cell arrangement.
assert 'pointerdown' in reorder and 'pointermove' in reorder and 'setTimeout' in reorder and 'gt30_super_cells_v1' in reorder
assert 'gt30-shared-grid-columns' in reorder and 'gt30-shared-grid-rows' in reorder and 'Math.hypot(dx,dy)' in reorder
# Backup rules still cover the persisted state.
for f in ('backup_rules.xml','data_extraction_rules.xml'):
    text=(r/'app/src/main/res/xml'/f).read_text(); assert 'super_app' in text
assert 'ACTION_DELETE' not in s and 'DELETE_PACKAGES' not in s
print('Super module grid hold+drag, persisted cells, shared grid settings and preview parity OK')
