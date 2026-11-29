const fs=require('fs'),assert=require('assert');
const java=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockActivity.java','utf8');
const wheel=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/AlarmTimeWheel.java','utf8');
const html=fs.readFileSync('preview/index.html','utf8');
assert(java.includes('private AlarmTimeWheel timerHours, timerMinutes, timerSeconds;'));
assert(java.includes('wheelFrame.addView(selectionBand,new FrameLayout.LayoutParams(-1,dp(88),Gravity.CENTER))'));
assert(java.includes('frame.addView(band,new FrameLayout.LayoutParams(-1,dp(88),Gravity.CENTER))'));
assert(html.includes('#previewAlarmForm .alarm-wheels::before { box-sizing:border-box; height:13.97mm; }'));
assert(html.includes('#clockPage .clock-wheel-scroll .alarm-wheels::before { box-sizing:border-box; height:13.97mm; }'));
for(const part of ['new AlarmTimeWheel(this,999,draftValue(timerDraft[0],999),"Jam timer"','new AlarmTimeWheel(this,59,draftValue(timerDraft[1],59),"Menit timer"','new AlarmTimeWheel(this,59,draftValue(timerDraft[2],59),"Detik timer"','String.valueOf(timerHours.getValue())','timerHours.getValue()*3600L+timerMinutes.getValue()*60L+timerSeconds.getValue()','ClockAlarms.pauseTimer','ClockAlarms.scheduleAt','ClockAlarms.cancelTimer']) assert(java.includes(part),part);
for(const id of ['timerHours','timerMinutes','timerSeconds']) assert(java.includes('wheels.addView('+id+',new LinearLayout.LayoutParams(0,dp(80),1))'),id);
for(const part of ['AlarmWheelMotion.distanceSteps','AlarmWheelMotion.flingSteps','AlarmWheelMotion.wrap','ACTION_SCROLL_FORWARD','ACTION_SCROLL_BACKWARD']) assert(wheel.includes(part),part);
for(const id of ['timerHourWheel','timerMinuteWheel','timerSecondWheel']) {const markup=html.match(new RegExp(`<div class="alarm-wheel" id="${id}"[^>]*>(.*?)</div>`))[1];assert(markup.includes('wheel-before') && markup.includes('wheel-value') && markup.includes('wheel-after'));assert(!markup.includes('wheel-prev') && !markup.includes('wheel-next'));}
assert(html.includes('function bindClockWheel(wheel,move)') && html.includes('bindClockWheel(wheel,move)') && html.includes('bindClockWheel(byId(entry[0])'));
assert(html.includes('scale=(wheel.clientHeight || 80)/80') && html.includes('move(-applied)'));
assert(html.includes("Number(wheel.getAttribute('aria-valuemax'))+1"));
assert(html.includes('#clockPage .clock-wheel-scroll .alarm-wheel :is(.wheel-value,.wheel-neighbor,.wheel-old)'));
console.log('Timer and alarm share native wheels, gesture handling, clipping, wrapping and timer scheduling');
