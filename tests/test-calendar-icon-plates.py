#!/usr/bin/env python3
from pathlib import Path
s=Path('app/src/main/java/com/gt30pro/launcher/CalendarActivity.java').read_text()
for v in ['calendarInfoButton=actionIcon(R.drawable.ic_calendar_info','ImageButton expand = dateStyleIcon(R.drawable.ic_calendar_expand','new android.graphics.drawable.InsetDrawable(states,dp(5))','new LinearLayout.LayoutParams(dp(48),dp(48))','dayBackground(dayColor,false,false,false,false,false,false)','fill,dark,isToday || pressed,false','new SoftFocusDrawable(ink,dp(2),density)']:
 assert v in s,v
print('Android calendar info matches back and month toggle uses date style and retain full 48dp touch targets')
