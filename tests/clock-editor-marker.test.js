const fs=require('fs'),assert=require('assert');
const java=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockActivity.java','utf8');
const hud=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockHudView.java','utf8');
const html=fs.readFileSync('preview/index.html','utf8');
const alarm=java.split('private void editAlarm(JSONObject existing)')[1].split('private void closeAlarmEditor()')[0];
const timer=java.split('private void editTimer()')[1].split('private long selectedTimerDuration()')[0];
assert(java.includes('hud.setLineMarker(selected==0 || selected==1 || selected==2)'));assert(hud.includes('if(lineMarker)') && hud.includes('ClockMarkerGeometry.edge(innerRadius,radius,i)') && hud.includes('ClockMarkerGeometry.hourDegrees(hour,minute,second)') && hud.includes('canvas.drawCircle'));
assert(!alarm.includes('timeLabel=text("Waktu"'));const row=alarm.split('LinearLayout actions=new LinearLayout(this)')[1];let last=-1;for(const x of ['actions.addView(soundButton','actions.addView(vibration','actions.addView(cancelAlarm','actions.addView(saveAlarm']) {let i=row.indexOf(x);assert(i>last,x);last=i;}
assert(alarm.includes('alarmOverlay.addView(delete,deleteLayout)'));assert(timer.includes('name.setContentDescription("Nama timer")') && !timer.includes('nameLabel=text'));
assert(java.includes('CityScrollIndicator editorIndicator=new CityScrollIndicator(this,alarmEditorScroll,ui)'));assert(java.includes('scroll.setHorizontalScrollbarTrackDrawable(track)') && java.includes('scroll.setHorizontalScrollbarThumbDrawable(new ClockSurfaceDrawable'));assert(html.includes('aria-label="Nama timer"'));
assert(html.includes('x1="120" y1="41.568" x2="120" y2="33.312"'));assert(html.includes('#clockTabs[data-selected="stopwatch"]'));
console.log('Alarm/timer marker, compact editor ordering and city-style scroll affordances OK');
