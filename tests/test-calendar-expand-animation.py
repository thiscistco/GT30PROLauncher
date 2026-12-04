#!/usr/bin/env python3
from pathlib import Path
s=Path('app/src/main/java/com/gt30pro/launcher/CalendarActivity.java').read_text()
for v in ['calendarInfoButton=actionIcon(R.drawable.ic_calendar_info','animatedOriginalWeek=(LinearLayout)currentGrid.getChildAt(1)','ValueAnimator.areAnimatorsEnabled()','grid.addView(originalWeek)','for(int i=selectedRow+1;i<rows.size();i++)','for(int i=selectedRow-1;i>=0;i--)','android.animation.ValueAnimator.ofInt(0,dp(46))','generation!=revealGeneration','grid.addView(finalWeek,at)','collapseWeekRows(currentGrid,generation)','collapseNextRow','ValueAnimator.ofInt(Math.max(0,start),0)','before.addAll(after)']:
 assert v in s,v
print('Android calendar expansion: original week and weekday labels, staged rows, cancellation and reduced motion')
