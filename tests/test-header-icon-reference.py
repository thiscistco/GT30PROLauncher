#!/usr/bin/env python3
from pathlib import Path
import json
import sys
from icon_assertions import assert_normalized
r=Path(__file__).resolve().parents[1];sys.path.insert(0,str(r/'tools'));j=r/'app/src/main/java/com/gt30pro/launcher'
ui=(j/'AppUi.java').read_text();clock=(j/'ClockActivity.java').read_text();cal=(j/'CalendarActivity.java').read_text()
assert 'setScaleType(ImageView.ScaleType.FIT_CENTER); button.setPadding(dp(a,12),dp(a,12),dp(a,12),dp(a,12))' in ui
assert 'ImageButton back = icon(a,R.drawable.ic_calendar_back' in ui
# Super App and App Drawer are shared-WebView shells; their header controls are
# the inline line icons of the shared page, and the native drawer list sorts A-Z.
html=(r/'preview/super-app.html').read_text()
assert 'aria-sort' not in html  # list is always A-Z; no sort toggle button remains
assert 'action.setScaleType(ImageView.ScaleType.FIT_CENTER); action.setPadding(dp(12),dp(12),dp(12),dp(12))' in cal
assert 'calendarInfoButton=actionIcon(' in cal
assert 'compactFeatureButton(choose)' in clock and 'headerActionSlot.addView(choose,new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.CENTER))' in clock
assert 'compactFeatureButton(add); alarmAddButton=add' in clock
mapping=json.loads((r/'tools/line-icons.json').read_text())
assert mapping['ic_sort_alpha']=='arrow-down-a-z'
from line_icon_compat import outputs
for path,expected in outputs('ic_sort_alpha','ic_sort_favorite'):
    assert_normalized(path,expected)
alpha=(r/'preview/assets/sort-alpha.svg').read_text()
# Lucide's arrow-down-a-z keeps an explicit A and descending direction.
assert 'M20 8h-5' in alpha and 'M15 10V6.5a2.5 2.5 0 0 1 5 0V10' in alpha
assert 'M15 14h5l-5 6h5' in alpha and 'm3 16 4 4 4-4' in alpha
print('Native header buttons use centered line icons; alphabet control retains a real A')
