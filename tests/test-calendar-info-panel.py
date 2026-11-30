#!/usr/bin/env python3
from pathlib import Path
s=Path('app/src/main/java/com/gt30pro/launcher/CalendarActivity.java').read_text()
for value in ['top.addView(calendarInfoButton','R.drawable.ic_calendar_info','calendarCardLayer.addView(overlay','new AppUi(this).soft(box,cardColor,false)','closeCalendarInfo(true)','new ScrollView(this)','refreshHolidays(true)','if (infoOpen) showCalendarInfo()','IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS','dp(isToday ? 40 : 38)','dp(isToday ? 2 : 3)']:
 assert value in s,value
assert '() -> showInfo(monthValue)' not in s
print('Android calendar info: header action, card-bounded modal, scroll, refresh, dismissal and date sizing OK')
