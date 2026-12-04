#!/usr/bin/env python3
"""Android uses separate date plates without shrinking the date tap cells."""
from pathlib import Path
java=Path('app/src/main/java/com/gt30pro/launcher/CalendarActivity.java').read_text()
assert 'new LinearLayout.LayoutParams(0, dp(46), 1)' in java
assert 'new FrameLayout.LayoutParams(-1, dp(38), Gravity.CENTER)' in java
assert 'plate.leftMargin=dp(3); plate.rightMargin=dp(3)' in java
assert 'fill,dark,chosen || pressed,false' in java
assert 'item.setOnClickListener' in java and 'item.setContentDescription' in java
assert 'isHoliday' in java and 'isObservance' in java and 'event' in java
print('Calendar Android date plates retain spaced touch targets and markers')
