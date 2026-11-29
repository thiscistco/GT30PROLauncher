// Run with: node tests/preview-clock-position.test.js
const fs=require('fs'),assert=require('assert');
const html=fs.readFileSync('preview/index.html','utf8');
const java=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockActivity.java','utf8');
assert.match(java,/worldSettings\.setPadding\(dp\(16\),dp\(16\),dp\(16\),dp\(16\)\)/);
assert.match(java,/header\.addView\(worldSettings,new LinearLayout\.LayoutParams\(dp\(48\),dp\(48\)\)\)/);
assert.match(html,/#previewCitiesButton \.super-settings-icon \{ width:2\.54mm; height:2\.54mm/);
assert.match(java,/barParams\.leftMargin=dp\(8\)/);assert.match(java,/ClockLayout\.alignedTranslation/);assert.match(java,/ClockLayout\.frameMargin/);
assert.match(java,/findViewWithTag\("voice_fab"\)/);assert.match(java,/fab\.addOnLayoutChangeListener/);
assert.match(html,/\.clock-stage \{[^}]*margin-bottom:calc\(2mm \+ 10px\)/);
assert.match(html,/#clockPage \.clock-tabs \{[^}]*margin:0 calc\(11mm \+ 10px\) 0 1\.2mm;[^}]*transform:translateY\(calc\(-1\.38mm - 10px\)\)/);
// Derive bottom-center and clearance in mm: the 10px term cancels in both.
assert(Math.abs((2.54+10.16/2+1.38)-(4+10/2))<1e-9);
assert((2.54+10.16+2+1.2)-(4+10)>=1.9-1e-9);
for(const [name,ids] of [['timer',['previewTimerDisplay','previewTimerStart','previewTimerCancel']],['stopwatch',['previewStopwatchDisplay','previewStopwatchStart','previewLap','previewReset']]]) {
 const row=html.match(new RegExp('<div class="clock-time-row '+name+'-time-row">([\\s\\S]*?)</div></div>'));
 assert(row,name); let previous=-1;for(const id of ids) {const at=row[1].indexOf('id="'+id+'"');assert(at>previous,id);previous=at;}
 const header=html.match(new RegExp('<div class="clock-feature-header" data-clock-header="'+name+'">([\\s\\S]*?)</div>'));assert(header);for(const id of ids.slice(1))assert(!header[1].includes(id));
}
assert.match(java,/timeRow\(timerDisplay,216,32\)/);assert.match(java,/timeRow\(stopwatchDisplay,264,27\)/);
assert.match(java,/timerPlay=alarmOption\(R\.drawable\.ic_clock_action_play/);assert.match(java,/addTimeAction\(timerRow,timerPlay\)/);assert.match(java,/addTimeAction\(stopwatchRow,alarmOption\(R\.drawable\.ic_clock_action_lap/);
assert.match(java,/setAutoSizeTextTypeUniformWithConfiguration/);assert.match(html,/\.clock-time-scroll \{ overflow-x:auto/);
console.log('Clock placement: FAB alignment, frame clearance, smaller settings and time-row controls OK');
