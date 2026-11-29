// Deterministic clock and controls test, no browser or real delays required.
const fs=require('fs'),vm=require('vm'),assert=require('assert');
const html=fs.readFileSync('preview/index.html','utf8');
const java=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockActivity.java','utf8');
const alarms=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockAlarms.java','utf8');
const receiver=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockAlertReceiver.java','utf8');
const hud=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockHudView.java','utf8');
const ui=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/AppUi.java','utf8');
let time=100000, map={};
function element(id){return map[id] ||= {value:'0', textContent:'',title:'',attrs:{}, icon:{className:''},setAttribute(k,v){this.attrs[k]=v},querySelector(){return this.icon},addEventListener(event,fn){this.click=fn}}}
const slice=html.match(/var timerEnd = 0, timerPaused = 0, timerDone = false;[\s\S]*?(?=    var elapsed =)/)[0];
const tick=html.match(/var remaining = timerEnd \? Math\.max\(0, timerEnd-Date\.now\(\)\) : timerPaused;[\s\S]*?(?=      byId\('previewStopwatchDisplay'\))/)[0];
const ctx={byId:element,Date:{now:()=>time},Math,Number,String};vm.createContext(ctx);vm.runInContext(slice+'\nfunction tickTimer(){'+tick+'}',ctx);
const start=element('previewTimerStart'),cancel=element('previewTimerCancel'),display=element('previewTimerDisplay');
start.click();assert.match(element('previewTimerMessage').textContent,/valid/);
element('timerSeconds').value='10'; start.click();assert.equal(start.attrs['aria-label'],'Jeda timer');assert.match(start.icon.className,/pause/);time+=3100;ctx.tickTimer();assert.equal(display.textContent,'00:00:07');
start.click();assert.equal(start.attrs['aria-label'],'Lanjutkan timer');assert.match(start.icon.className,/play/);time+=60000;ctx.tickTimer();assert.equal(display.textContent,'00:00:07');
element('timerSeconds').value='0';start.click();assert.equal(start.attrs['aria-label'],'Jeda timer');time+=6899;ctx.tickTimer();assert.equal(display.textContent,'00:00:01');time+=1;ctx.tickTimer();assert.equal(display.textContent,'00:00:00');assert.equal(start.attrs['aria-label'],'Mulai timer');assert.match(element('previewTimerMessage').textContent,/selesai/);
element('timerSeconds').value='10';start.click();time+=2000;start.click();cancel.click();ctx.tickTimer();assert.equal(display.textContent,'00:00:00');assert.equal(start.attrs['aria-label'],'Mulai timer');
assert.match(java,/if\(end>now\) \{ ClockAlarms\.pauseTimer\(this,now\); updateLive\(\); return; \}/);assert.match(java,/getLong\("timer_paused_ms",0\)/);assert.match(java,/p\.edit\(\)\.putLong\("timer_end",newEnd\)\.remove\("timer_paused_ms"\)\.apply\(\)/);assert.match(java,/putLong\("timer_paused_ms",remaining\)/);
assert.match(alarms,/remove\("timer_end"\)\.putLong\("timer_paused_ms",end-now\)/);assert.match(alarms,/remove\("timer_end"\)\.remove\("timer_paused_ms"\)/);assert.match(receiver,/if \(end == 0 \|\| end > System\.currentTimeMillis\(\) \+ 1000\) return/);
assert.match(java,/soft\(button,ui\.control,false,true\); timeIcon\(button\); button\.setPadding\(dp\(8\),dp\(8\),dp\(8\),dp\(8\)\);[\s\S]*?row\.addView/);assert.match(html,/#clockPage \.clock-time-row \.clock-control \{[^}]*background:var\(--app-control\); border:1px solid var\(--app-border\); box-shadow:var\(--clock-raised\)/);
assert.match(java,/new ClockSurfaceDrawable\(getResources\(\)\.getDisplayMetrics\(\)\.density,color,ui\.dark,recessed,outline\)/);assert.match(hud,/border=ui\.dark \? Color\.WHITE : ui\.border/);assert.match(html,/#clockPage\[data-theme="dark"\] \{ --app-border:#fff; \}/);assert(!java.includes('iconGlass('));assert(!ui.includes('iconGlass('));assert(!html.includes('backdrop-filter:blur'));
console.log('Clock timer: start, pause, frozen time, resume, completion and cancel; raised controls and theme: OK');
