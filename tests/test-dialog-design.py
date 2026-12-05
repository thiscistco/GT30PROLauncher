#!/usr/bin/env python3
"""Audit launcher-owned dialogs: one shared Nunito/soft-UI helper, no Doto."""
from pathlib import Path
import re
root=Path(__file__).resolve().parents[1]
java=root/'app/src/main/java/com/gt30pro/launcher'
ui=(java/'AppUi.java').read_text()
assert 'static Typeface nunito(Context context)' in ui
assert 'AlertDialog.Builder dialog(Activity a)' in ui
assert 'void picker(AlertDialog dialog)' in ui
assert 'new ClockSurfaceDrawable' in ui and 'styleDialogTree' in ui
assert 'dialogIconFor' in ui and 'setCompoundDrawablesRelative' in ui
for source in java.glob('*.java'):
    text=source.read_text()
    if source.name!='AppUi.java':
        assert 'new AlertDialog.Builder' not in text, source.name
    if re.search(r'new (?:android\.app\.)?(?:DatePickerDialog|TimePickerDialog)',text):
        assert '.picker(' in text, source.name+' must route pickers through AppUi.picker'
    assert 'Doto' not in text and 'doto' not in text, source.name
# The browser surfaces also use Nunito and rounded-line assets, never the old font.
for path in [root/'preview/index.html',root/'preview/super-app.html',root/'preview/super-app.css',
             *sorted((root/'preview').glob('*.js'))]:
    text=path.read_text()
    assert 'Doto' not in text and 'doto' not in text, path.name
for name in ('add','edit','delete','favorite','restore','show','color','play','stop','calendar',
             'cancel','confirm','settings','notification','open','neutral','info','warning','weather'):
    icon=root/'app/src/main/res/drawable'/f'ic_dialog_{name}.xml'
    assert icon.exists(), icon.name
    text=icon.read_text()
    assert '<vector' in text and 'android:strokeLineCap="round"' in text, icon.name
print('Dialog audit: shared Nunito helper, picker helper, line icons, convex actions, concave frames and no Doto: OK')
