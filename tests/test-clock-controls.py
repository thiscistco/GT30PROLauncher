#!/usr/bin/env python3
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
assert 'setMultiChoiceItems(CITIES' not in java and 'toggle.setOnCheckedChangeListener((v,on) -> {' in java
assert 'MAX_WORLD_CITIES = 4' in java and 'WorldCities.limit(selected,CITY_ORDER,MAX_WORLD_CITIES)' in java
assert 'WorldCities.count(chosen)>=MAX_WORLD_CITIES' in java and 'v.setChecked(false)' in java
assert 'R.drawable.ic_module_settings' not in java and 'alarmOption(R.drawable.ic_clock_world,"Pilih kota untuk jam dunia",this::chooseWorldCities)' in java
assert 'id="previewCitiesButton" type="button" aria-label="Pilih kota untuk jam dunia"' in html and '<span class="super-settings-icon"' not in html.split('id="clockPage"',1)[1].split('</section>',1)[0]
assert "cityBox.querySelectorAll('input:checked').length>4" in html
assert 'world-city-time { flex:1 1 0; min-width:0; text-align:right' in html
assert '.clock-stage:has([data-clock-panel="world"]:not([hidden]))' in html
assert 'hud.setEditorOpen(true)' in java
# Insets leave room for recessed borders/shadows; both columns shrink without collision.
assert 'row.setPadding(dp(20),dp(10),dp(20),dp(10)); row.setMinimumHeight(dp(64))' in java
assert 'row.addView(right,new LinearLayout.LayoutParams(0,-2,1))' in java
assert 'worldList.addView(row,new LinearLayout.LayoutParams(-1,-2))' in java
assert 'time.setEllipsize(TextUtils.TruncateAt.END)' in java and 'date.setEllipsize(TextUtils.TruncateAt.END)' in java
assert 'min-height:10.16mm; margin-top:1.27mm; padding:1.59mm 3.175mm' in html
assert '.world-city-time > div { overflow:hidden; text-overflow:ellipsis; white-space:nowrap; }' in html
assert 'name.title=city[0]' in html
assert 'TextView city=text(CITIES[i],14,AMBER)' in java and '.world-city-name { flex:1; min-width:0; font-size:2.22mm;' in html
assert 'choose.setScaleType(ImageView.ScaleType.CENTER_INSIDE)' in java
# The chooser is below the world header, inside the HUD; time precedes each switch.
assert 'ClockLayout.chooserInset(stage.getWidth(),stage.getHeight()' in java
assert 'scrollParams.topMargin=dp(64)' in java and 'overlay.addView(close,closeParams)' in java
assert 'well.setBackground(ui.surface(this,ui.card))' in java and 'well.addView(vertical,listParams)' in java
assert 'new CityScrollIndicator(this,vertical,ui)' in java and 'well.addView(indicator,indicatorParams)' in java
assert 'vertical.setVerticalScrollBarEnabled(false)' in java and 'horizontal.addOnLayoutChangeListener' in java
indicator=(root/'app/src/main/java/com/gt30pro/launcher/CityScrollIndicator.java').read_text()
for part in ('setOnScrollChangeListener', 'CityScrollGeometry.scrollForOffset', 'MotionEvent.ACTION_MOVE', 'requestDisallowInterceptTouchEvent(true)', 'IMPORTANT_FOR_ACCESSIBILITY_NO', 'canvas.drawRoundRect(track', 'ui.dark,false,density'):
 assert part in indicator
assert 'Maksimal 4 kota' in java and 'Maksimal 4 kota' in html
assert 'row.setPadding(dp(20),dp(8),dp(20),dp(8)); soft(row,ui.card,true,true)' in java
assert 'styleSwitch(toggle); toggle.setBackgroundColor(Color.TRANSPARENT)' in java
assert '#clockPage #previewCities .alarm-switch-track { box-shadow:none; }' in html
assert 'background:var(--city-scroll-track); box-shadow:none;' in html
assert 'background:var(--app-card); box-shadow:none;' in html.split('.city-chooser-scroll {',1)[1].split('}',1)[0]
assert 'drawPlate(canvas,track' not in indicator
assert 'Gravity.TOP|Gravity.END' in java and 'list.setMinimumWidth(dp(280))' in java
assert java.index('row.addView(time,timeParams)') < java.index('row.addView(toggle,new LinearLayout.LayoutParams(-2,dp(48)))')
assert 'format.setTimeZone(TimeZone.getTimeZone(ZONES[index]))' in java and 'updateCityChooserTimes()' in java
assert 'closeCityChooser(true)' in java and 'putString("cities",b.toString()).apply()' in java
assert '.city-chooser-header { position:absolute; z-index:2;' in html
assert '.city-chooser-scroll { position:absolute; inset:10.16mm 1.27mm 1.27mm; overflow:auto;' in html
assert '#previewCities:not([hidden]) { position:absolute; z-index:6; inset:min(calc(9.45mm + var(--clock-dial-size)), 100cqh) max(1.2mm, calc(50cqw - var(--clock-content-half))) 2.54mm;' in html
assert 'overlayParams.setMargins(margin,chooserTop,margin,bottom)' in java
assert 'chooserParams.setMargins(margin,panelTop,margin,bottom)' in java
assert "time.className='clock-city-time'" in html and "timeZone:city[1]" in html
assert html.index("row.appendChild(time);", html.index("var cityBox =")) < html.index("row.appendChild(label);", html.index("var cityBox ="))
# World content remains scrollable below its pinned heading, with navigation outside the stage.
assert 'stage.addView(featureHeader,headerParams)' in java
assert 'headerTop+dp(48)' in java
assert 'featureHeader.setVisibility(View.VISIBLE)' in java
assert 'page.addView(tabsScroll,barParams)' in java
assert 'setFeatureTitle("JAM")' in java and 'setFeatureTitle("TIMER")' in java and 'setFeatureTitle("STOPWATCH")' in java
assert 'for(int i=0;i<laps.length();i++)' in java and "byId('previewLaps').appendChild(row)" in html
for name in ('world','alarm','timer','stopwatch'):
 assert f'data-clock-header="{name}"' in html
assert 'clock-feature-header { display:none; position:absolute;' in html
assert 'time.setGravity(Gravity.END)' in java and 'date.setGravity(Gravity.END)' in java
assert 'lap.addView(lapLine("Total",formatElapsed(total)))' in java
assert 'duration.setGravity(Gravity.END)' in java
assert "['Total',format(value,true)]" in html and 'stopwatch-lap-time { flex:none; text-align:right' in html
assert 'row.setGravity(Gravity.CENTER_VERTICAL)' in java and 'new LinearLayout.LayoutParams(0,-2,1)' in java
assert 'input.setAttribute(\'role\',\'switch\')' in html and 'clock-city-name { flex:1; min-width:0' in html
for value in ('timerHours=alarmWheel(999','timerMinutes=alarmWheel(59','timerSeconds=alarmWheel(59','String.valueOf(timerHours.getValue())','ClockAlarms.scheduleAt(this,ClockAlarms.TIMER_FIRE','ClockAlarms.cancelTimer(this)'):
 assert value in java
for value in ('timerHourWheel','timerMinuteWheel','timerSecondWheel','aria-label="Mulai timer"','aria-label="Batalkan timer"','aria-label="Catat lap"','aria-label="Reset stopwatch"'):
 assert value in html
for name in ('play','pause','stop','lap','reset'):
 assert 'R.drawable.ic_clock_action_'+name in java
spec=importlib.util.spec_from_file_location('clock_actions',root/'tools/generate_clock_action_icons.py')
module=importlib.util.module_from_spec(spec); spec.loader.exec_module(module)
for path,content in module.generate(): assert path.read_text()==content, f'stale icon: {path}'
print('Clock controls: accessible icons, 24h/999h wheels, ordered city switches and saved indices: OK')
