#!/usr/bin/env python3
from icon_assertions import assert_normalized
"""Alarm editor ordering, icon accessibility and native/preview asset parity."""
from pathlib import Path
import importlib.util
import re
root=Path(__file__).resolve().parents[1]
java=(root/'app/src/main/java/com/gt30pro/launcher/ClockActivity.java').read_text()
html=(root/'preview/index.html').read_text()
assert 'compactFeatureButton(add)' in java
assert 'new LinearLayout.LayoutParams(dp(48),dp(48))' in java
assert '#clockPage :is(#previewCitiesButton,.clock-alarm-add,.clock-time-row .clock-control,.timer-preset .clock-control) .calendar-action-icon { position:relative; width:3.81mm; height:3.81mm;' in html
assert 'Simulasi preview; alarm aktif di aplikasi Android.' not in html
assert 'kosong = sekali' not in java and 'kosong = sekali' not in html
assert 'final int[] order={1,2,3,4,5,6,0}' in java
assert 'days[0]^=1<<day' in java and 'daysScroll' not in java
assert 'new LinearLayout.LayoutParams(0,dp(48),1)' in java
markup=html.split('<div class="alarm-days" id="previewAlarmDays"',1)[1].split('</div>',1)[0]
assert re.findall(r'value="([0-6])"',markup)==['1','2','3','4','5','6','0']
assert re.findall(r'<span>(\w+)</span>',markup)==['Sen','Sel','Rab','Kam','Jum','Sab','Min']
assert '#clockPage .alarm-days { display:flex; flex-wrap:nowrap;' in html
assert 'R.drawable.ic_alarm_sound' in java and 'R.drawable.ic_alarm_vibrate' in java
assert 'setContentDescription("Getar "' in java and 'updateSoundDescription()' in java
assert 'aria-label="Nada alarm"' in html and 'aria-label="Getar"' in html
assert 'alarmEditor.setVisibility(View.VISIBLE)' in java and 'a.put("days",days[0])' in java
assert 'a.put("vibrate",vibrate[0])' in java and 'a.put("sound",editingSound)' in java
assert 'new TimePickerDialog' not in java
assert 'new AlarmTimeWheel(this,23,hour[0],"Jam"' in java and 'new AlarmTimeWheel(this,59,minute[0],"Menit"' in java
assert 'a.put("hour",hours.getValue())' in java and 'a.put("minute",minutes.getValue())' in java
wheel=(root/'app/src/main/java/com/gt30pro/launcher/AlarmTimeWheel.java').read_text()
assert 'AlarmWheelMotion.wrap' in wheel and 'requestDisallowInterceptTouchEvent(true)' in wheel
assert 'R.drawable.ic_alarm_delete' in java and '"Hapus alarm " + label.getText()' in java
assert 'enabled.setText("Aktif")' not in java and 'enabled.setContentDescription("Alarm "' in java
assert java.index('timeRow.addView(soundIcon') < java.index('meta.addView(countdown') < java.index('meta.addView(daysText')
assert 'Integer.bitCount(a.optInt("days") & 127)+" hari"' in java and 'showAlarmInfo(a.optInt("id"),v)' in java
assert 'if (enabled && !ensureExact()) return;' in java and 'a.put("enabled",enabled)' in java
assert 'alarmHourWheel' in html and 'alarmMinuteWheel' in html and 'role="spinbutton"' in html
assert 'alarm-card-switch' in html and 'alarm-delete-icon' in html
assert html.index('timeRow.appendChild(icon)') < html.index('meta.appendChild(countdown)') < html.index('meta.appendChild(dayText)')
assert "dayText.textContent=alarm.days.length+' hari'" in html
assert 'R.drawable.ic_calendar_cancel,"Batal"' in java and 'id="previewCancelAlarm" type="button" aria-label="Batal"' in html
assert 'if(existing!=null)' in java and '"Hapus alarm",() -> deleteAlarm(existing)' in java
assert 'id="previewEditorDelete" type="button" aria-label="Hapus alarm"' in html
assert 'hud.setEditorOpen(true); positionTabs(); alarmEditorScroll.scrollTo(0,0); alarmCloseButton.requestFocus();' in java
assert 'hud.setEditorOpen(true); positionTabs();' in java
assert 'wheels.addView(hours,new LinearLayout.LayoutParams(0,dp(80),1))' in java and '100cqh - 62.7mm' in html
# The panel is scrollable when the editor does not fit; the bottom bar is separate.
assert 'panelScroll = new ScrollView(this)' in java and 'page.addView(tabsScroll,barParams)' in java
# Day chips share the available width rather than scrolling horizontally.
assert 'flex:1 1 0; min-width:0; height:7.62mm' in html
assert 'daysScroll' not in java
spec=importlib.util.spec_from_file_location('icons',root/'tools/generate_alarm_option_icons.py')
module=importlib.util.module_from_spec(spec); spec.loader.exec_module(module)
for path, content in module.generate(): assert_normalized(path,content)
print('Alarm editor: icon controls, Monday-first single-row days, native/preview parity: OK')
