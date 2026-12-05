#!/usr/bin/env python3
from pathlib import Path
j=Path('app/src/main/java/com/gt30pro/launcher')
ui=(j/'AppUi.java').read_text();clock=(j/'ClockActivity.java').read_text();cal=(j/'CalendarActivity.java').read_text();tt=(j/'TimeTableActivity.java').read_text()
for v in ['preserveFarmStyle = !dialogStyle && context instanceof FarmEditorActivity','boolean outline = !buttonPlate','view instanceof android.widget.EditText','new SoftFocusDrawable','density,color,dark,true,outline,cornerDp,gradient']:
 assert v in ui,v
for v in ['soft(plate,ui.control,active,false)','soft(v,ui.control,false,false)','bg(ui.control,true,false),inset','bg(ui.control,false,false),inset','new SoftFocusDrawable']:
 assert v in clock,v
assert 'month.setClickable(true)' in cal and 'ring.setStroke(dp(2), marks[i])' in cal
assert 'swatches[i].setText((i==0' in tt and 'entry.setClickable(true)' in tt
print('Android borderless buttons: shared UI and clock, preserving farm, text fields, keyboard focus and semantic markers')
