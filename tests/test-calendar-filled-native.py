from pathlib import Path
r=Path(__file__).resolve().parents[1];s=(r/'app/src/main/java/com/gt30pro/launcher/CalendarActivity.java').read_text();ui=(r/'app/src/main/java/com/gt30pro/launcher/AppUi.java').read_text();h=(r/'preview/index.html').read_text()
for t in ('CalendarDates.monthGridStart(monthValue).plusDays(row*7+col)','CalendarDates.monthRows(monthValue)','boolean outsideMonth=!YearMonth.from(day).equals(monthValue)','if(outsideMonth) item.setAlpha(.58f)','item.setEnabled(inRange)','fill,dark,chosen || pressed,false','todayColor = dark ? 0xFF10100E : 0xFFD4D4D4','observance = dark ? 0xFFFFD335 : 0xFF735700','isHoliday ? weekend : isObservance ? observance : col >= 5 ? weekend : ink','if (event) marks[count++]','"Hari Ini" : "Tanggal Dipilih"','collapseWeekRows(currentGrid,generation)'):
 assert t in s,t
assert 'marks[count++] = weekend' not in s and 'marks[count++] = observance' not in s
assert 'weekend = dark ? 0xFFFF625A : 0xFFA92A1D' in s and 'red = dark ? 0xFFFF625A : 0xFFA92A1D' in ui
assert s.index('page.addView(agendaTitle)')<s.index('root.addView(calendarCardLayer)')
assert h.index('id="calendarDayLabel"')<h.index('<div class="calendar-card">')
assert '--cal-observe-date:#735700' in h and '--cal-observe-date:#ffd335' in h and '--cal-weekend:#a92a1d' in h and '--cal-weekend:#ff625a' in h
print('Calendar native/preview full dates, selection, today, yellow warning and Super App red parity wired')
