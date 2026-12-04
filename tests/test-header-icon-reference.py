from pathlib import Path
import ast
from icon_assertions import assert_normalized
r=Path(__file__).resolve().parents[1];j=r/'app/src/main/java/com/gt30pro/launcher'
ui=(j/'AppUi.java').read_text();clock=(j/'ClockActivity.java').read_text();cal=(j/'CalendarActivity.java').read_text()
assert 'setScaleType(ImageView.ScaleType.FIT_CENTER); button.setPadding(dp(a,12),dp(a,12),dp(a,12),dp(a,12))' in ui
assert 'ImageButton back = icon(a,R.drawable.ic_calendar_back' in ui
for name in ('SuperAppActivity.java','AppDrawerActivity.java'):
 s=(j/name).read_text();assert 'ui.icon(this,R.drawable.ic_sort_alpha' in s and 'new android.widget.LinearLayout.LayoutParams(dp(48),dp(48))' in s
assert 'action.setScaleType(ImageView.ScaleType.FIT_CENTER); action.setPadding(dp(12),dp(12),dp(12),dp(12))' in cal
assert 'calendarInfoButton=actionIcon(' in cal
assert 'compactFeatureButton(choose)' in clock and 'headerActionSlot.addView(choose,new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.CENTER))' in clock
assert 'compactFeatureButton(add); alarmAddButton=add' in clock
module=ast.parse((r/'tools/generate_sort_icons.py').read_text())
patterns=next(ast.literal_eval(n.value) for n in module.body if isinstance(n,ast.Assign) and any(isinstance(t,ast.Name) and t.id=='patterns' for t in n.targets))
a=patterns['alpha']; assert all(row==row[::-1] for row in a) and a[1].count('#')==1 and a[7]=='..#########..' and all(row.count('#')==2 for row in a[8:12]); assert all(row=='.'*13 for row in (a[0],a[-1]))
svg='<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 13 13">'+''.join(f'<circle cx="{x+.5}" cy="{y+.5}" r=".36" />' for y,row in enumerate(a) for x,c in enumerate(row) if c=='#')+'</svg>'
assert_normalized(r/'preview/assets/sort-alpha.svg',svg)
print('Native header buttons use centered back-arrow sizing; alphabet glyph is one A')
