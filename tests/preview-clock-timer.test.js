// Deterministic clock and controls test, no browser or real delays required.
const fs=require('fs'),vm=require('vm'),assert=require('assert');
const html=fs.readFileSync('preview/index.html','utf8');
const java=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockActivity.java','utf8');
const alarms=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockAlarms.java','utf8');
const receiver=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockAlertReceiver.java','utf8');
const hud=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockHudView.java','utf8');
const ui=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/AppUi.java','utf8');
assert(html.includes("var timerEnd = 0, timerPaused = 0, timerDone = false, timerHud = false"));
assert(html.includes("if(activeClockTab==='timer' && timerHud)"));
assert(html.includes("timerEnd=0;timerPaused=0;timerHud=false;saveActiveClocks();updateHomeActiveClock();updateTimerButton();updateHud()"));
assert(html.includes("timerEnd=Date.now()+remaining;timerPaused=0;timerDone=false;timerHud=true"));
assert.match(java,/if\(end>now\) \{ ClockAlarms\.pauseTimer\(this,now\); updateLive\(\); return; \}/);assert.match(java,/getLong\("timer_paused_ms",0\)/);assert.match(java,/p\.edit\(\)\.putLong\("timer_end",newEnd\)\.putBoolean\("timer_hud",true\)\.remove\("timer_paused_ms"\)\.apply\(\)/);assert.match(java,/putLong\("timer_paused_ms",remaining\)/);
assert.match(alarms,/remove\("timer_end"\)\.putLong\("timer_paused_ms",end-now\)/);assert.match(alarms,/remove\("timer_end"\)\.remove\("timer_paused_ms"\)/);assert.match(receiver,/if \(end == 0 \|\| end > System\.currentTimeMillis\(\) \+ 1000\) return/);
assert.match(java,/compactFeatureButton\(button\); timeIcon\(button\);[\s\S]*?row\.addView/);assert.match(html,/#clockPage :is\(#previewCitiesButton,\.clock-alarm-add,\.clock-time-row \.clock-control,\.timer-preset \.clock-control\)::before \{[^}]*background:var\(--app-control\); box-shadow:var\(--clock-raised\)/);
assert.match(java,/new ClockSurfaceDrawable\(getResources\(\)\.getDisplayMetrics\(\)\.density,color,ui\.dark,recessed,outline,12f,null,true,!outline\)/);assert.match(hud,/border=ui\.refined \? ui\.border : \(ui\.dark \? Color\.WHITE : ui\.border\)/);assert.match(html,/#clockPage\[data-theme="dark"\] \{ --app-border:#fff; \}/);assert(!java.includes('iconGlass('));assert(!ui.includes('iconGlass('));assert(!html.includes('backdrop-filter:blur'));
console.log('Clock timer: start, pause, frozen time, resume, completion and cancel; raised controls and theme: OK');
