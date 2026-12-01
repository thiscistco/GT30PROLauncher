#!/usr/bin/env python3
from icon_assertions import assert_normalized
"""Clock actions, city ordering, saved-index compatibility and wheel parity."""
from pathlib import Path
import importlib.util,re
root=Path(__file__).resolve().parents[1]
java=(root/'app/src/main/java/com/gt30pro/launcher/ClockActivity.java').read_text()
html=(root/'preview/index.html').read_text()
assert 'R.drawable.ic_calendar_save,"Simpan alarm"' in java
assert 'id="previewSaveAlarm" type="button" aria-label="Simpan alarm"' in html
old=['Jakarta','Makassar','Jayapura','Singapore','Tokyo','Seoul','Dubai','London','Paris','New York','Los Angeles','Sydney']
city_array=re.search(r'private static final String\[\] CITIES = \{([^}]+)\}',java).group(1)
assert re.findall(r'"([^"]+)"',city_array)==old
order=list(map(int,re.search(r'CITY_ORDER = \{([^}]+)\}',java).group(1).split(',')))
assert sorted(order)==list(range(len(old)))
assert [old[i] for i in order]==['Jakarta','Makassar','Jayapura','Singapore','Seoul','Sydney','Tokyo','Dubai','Paris','London','Los Angeles','New York']
assert 'var cityOrder=[0,1,2,3,5,11,4,6,8,7,10,9]' in html
assert 'getString("cities", "0,3,4,7")' in java
assert 'setMultiChoiceItems(CITIES' not in java and 'toggle.setOnCheckedChangeListener((v,on) -> chosen[index]=on)'  in java
assert 'MAX_WORLD_CITIES' not in java and 'WorldCities.parse(saved,CITIES.length)' in java
assert 'WorldCities.serialize(chosen)' in java and 'WorldCities.limit(' not in java
assert 'R.drawable.ic_module_settings' not in java and 'alarmOption(R.drawable.ic_clock_world,"Pilih kota untuk jam dunia",this::chooseWorldCities)' in java
assert 'id="previewCitiesButton" type="button" aria-label="Pilih kota untuk jam dunia"' in html and '<span class="super-settings-icon"' not in html.split('id="clockPage"',1)[1].split('</section>',1)[0]
assert "cityBox.querySelectorAll('input:checked').length>4" not in html
assert 'world-city-time { grid-column:2; grid-row:1; min-width:0; text-align:right' in html
assert "byId('previewCitiesButton').hidden = name !== 'world'" in html
assert 'hud.setEditorOpen(true)' in java
# Insets leave room for recessed borders/shadows; both columns shrink without collision.
assert 'row.setPadding(dp(20),dp(10),dp(20),dp(10)); row.setMinimumHeight(dp(64))' in java
assert 'row.addView(right,new LinearLayout.LayoutParams(-2,-2))' in java
assert 'worldList.addView(row,new LinearLayout.LayoutParams(-1,-2))' in java
assert 'EEE, d MMM' in java and "weekday:'short', day:'numeric', month:'short'" in html
assert 'min-height:11mm; display:grid; grid-template-columns:minmax(0,1fr) auto; align-items:center; gap:.35mm 1.27mm; margin-top:1.27mm; padding:1.27mm 3.175mm' in html
assert '.world-city-date { grid-column:2; grid-row:2;' in html
assert 'name.title=city[0]' in html
assert 'TextView city=text(CITIES[i],17,AMBER)' in java and '.world-city-name { grid-column:1; grid-row:1 / 3; align-self:center; min-width:0; font-size:2.7mm;' in html
assert 'choose.setScaleType(ImageView.ScaleType.CENTER_INSIDE)' in java
# The chooser is below the world header, inside the HUD; time precedes each switch.
assert 'ClockLayout.overlayBottomInset(stage.getHeight()' in java
assert 'scrollParams.topMargin=dp(64)' in java and 'overlay.addView(close,closeParams)' in java
assert 'well.setBackground(ui.surface(this,ui.card))' in java and 'well.addView(vertical,listParams)' in java
assert 'new CityScrollIndicator(this,vertical,ui)' in java and 'well.addView(indicator,indicatorParams)' in java
assert 'vertical.setVerticalScrollBarEnabled(false)' in java and 'vertical.addView(list)' in java and 'list.setMinimumWidth(dp(280))' not in java
indicator=(root/'app/src/main/java/com/gt30pro/launcher/CityScrollIndicator.java').read_text()
for part in ('setOnScrollChangeListener', 'CityScrollGeometry.scrollForOffset', 'MotionEvent.ACTION_MOVE', 'requestDisallowInterceptTouchEvent(true)', 'IMPORTANT_FOR_ACCESSIBILITY_NO', 'canvas.drawRoundRect(track', 'ui.dark,false,density'):
 assert part in indicator
assert 'Maksimal 4 kota' not in java and 'Maksimal 4 kota' not in html
assert 'row.setPadding(dp(12),dp(8),dp(12),dp(8)); soft(row,ui.card,true,true)' in java
assert 'styleSwitch(toggle); toggle.setBackgroundColor(Color.TRANSPARENT)' in java
assert '#clockPage #previewCities .alarm-switch-track { box-shadow:none; }' in html
assert 'background:var(--city-scroll-track); box-shadow:none;' in html
assert 'background:var(--app-card); box-shadow:none;' in html.split('.city-chooser-scroll {',1)[1].split('}',1)[0]
assert 'drawPlate(canvas,track' not in indicator
assert 'Gravity.TOP|Gravity.END' in java and 'list.setMinimumWidth(dp(280))' not in java
assert java.index('row.addView(time,timeParams)') < java.index('row.addView(toggle,new LinearLayout.LayoutParams(-2,dp(48)))')
assert 'format.setTimeZone(TimeZone.getTimeZone(ZONES[index]))' in java and 'updateCityChooserTimes()' in java
assert 'closeCityChooser(true)' in java and 'putString("cities",WorldCities.serialize(chosen)).apply()' in java
assert '.city-chooser-header { position:absolute; z-index:2;' in html
assert '.city-chooser-scroll { position:absolute; inset:10.16mm 1.27mm 1.27mm; overflow-y:auto; overflow-x:hidden;' in html
assert '#previewCities:not([hidden]) { position:absolute; z-index:6; inset:var(--clock-settings-top) max(1.2mm, calc(50cqw - var(--clock-content-half))) var(--clock-settings-bottom);' in html
assert 'overlayParams.setMargins(margin,chooserTop,margin,bottom)' in java
assert 'chooserParams.setMargins(margin,panelTop,margin,bottom)' in java
assert "time.className='clock-city-time'" in html and "timeZone:city[1]" in html
assert html.index("row.appendChild(time);", html.index("var cityBox =")) < html.index("row.appendChild(label);", html.index("var cityBox ="))
# Feature actions are in the top header; the HUD content has no duplicate title.
assert 'header.addView(headerActionSlot' in java
assert 'int baseTop=Math.max(0,Math.min(stage.getHeight(),top))' in java
assert 'headerActionSlot.setVisibility((selected==0 || selected==1 || selected==2)' in java
assert 'page.addView(tabsScroll,barParams)' in java
assert 'setFeatureTitle(' not in java and 'clock-feature-header' not in html
assert 'for(int i=0;i<laps.length();i++)' in java and "byId('previewLaps').appendChild(row)" in html
assert 'time.setGravity(Gravity.END)' in java and 'date.setGravity(Gravity.END)' in java
assert 'lap.addView(lapLine("Total",formatElapsed(total)))' in java
assert 'duration.setGravity(Gravity.END)' in java
assert "['Total',format(value,true)]" in html and 'stopwatch-lap-time { flex:none; text-align:right' in html
assert 'row.setGravity(Gravity.CENTER_VERTICAL)' in java and 'new LinearLayout.LayoutParams(0,-2,1)' in java
assert 'input.setAttribute(\'role\',\'switch\')' in html and 'clock-city-name { flex:1; min-width:0' in html
for value in ('timerHours=new AlarmTimeWheel(this,999','timerMinutes=new AlarmTimeWheel(this,59','timerSeconds=new AlarmTimeWheel(this,59','String.valueOf(timerHours.getValue())','ClockAlarms.scheduleAt(this,ClockAlarms.TIMER_FIRE','ClockAlarms.cancelTimer(this)'):
 assert value in java
for value in ('timerHourWheel','timerMinuteWheel','timerSecondWheel','aria-label="Mulai timer"','aria-label="Batalkan timer"','aria-label="Catat lap"','aria-label="Reset stopwatch"'):
 assert value in html
for name in ('play','pause','stop','lap','reset'):
 assert 'R.drawable.ic_clock_action_'+name in java
spec=importlib.util.spec_from_file_location('clock_actions',root/'tools/generate_clock_action_icons.py')
module=importlib.util.module_from_spec(spec); spec.loader.exec_module(module)
for path,content in module.generate(): assert_normalized(path,content)
print('Clock controls: accessible icons, 24h/999h wheels, ordered city switches and saved indices: OK')
