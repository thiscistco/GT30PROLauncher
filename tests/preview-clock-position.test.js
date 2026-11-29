// Run with: node tests/preview-clock-position.test.js
const fs=require('fs'),assert=require('assert');
const html=fs.readFileSync('preview/index.html','utf8');
const java=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockActivity.java','utf8');
assert(!java.includes('R.drawable.ic_module_settings'));assert.match(java,/alarmOption\(R\.drawable\.ic_clock_world,"Pilih kota untuk jam dunia",this::chooseWorldCities\)/);
const header=html.match(/<div class="app-top"><button class="app-back" id="clockBack"[\s\S]*?<\/div>/)[0];assert(header.includes('previewCitiesButton') && header.includes('previewAddAlarm'));assert(!header.includes('settings-icon'));
assert.match(html,/#clockPage \.clock-header-action \{ flex:0 0 7\.62mm; margin-right:1\.2mm/);
assert.match(html,/#clockPage :is\(#previewCitiesButton,\.clock-alarm-add,\.clock-time-row \.clock-control,\.timer-preset \.clock-control\)::before \{[^}]*inset:0/);
assert.match(java,/headerActionSlot\.addView\(choose/);
assert.match(html,/\.app-title \{[^}]*font:800 3\.6mm/);
assert(!html.includes('clockTitleIcon'));
assert.match(html,/#clockPage #previewCitiesButton \{ display:grid; place-items:center; flex:0 0 7\.62mm;[^}]*padding:0/);
assert(!java.includes("titleIcon"));
assert.match(java,/choose\.setScaleType\(ImageView\.ScaleType\.CENTER_INSIDE\)/);
assert.match(java,/nav\.leftMargin=navLeft; nav\.rightMargin=navRight/);assert.match(java,/ClockLayout\.navigationRightMargin\(stage\.getWidth\(\),navLeft,stagePos\[0\]\+stage\.getWidth\(\),fabPos\[0\],dp\(16\)\)/);assert.match(java,/ClockLayout\.alignedTranslation/);assert.match(java,/ClockLayout\.frameMargin/);assert.match(java,/ClockLayout\.fabRightMargin/);
assert.match(java,/fabParams\.rightMargin=rightMargin; fab\.setLayoutParams\(fabParams\)/);assert.match(java,/findViewWithTag\("voice_fab"\)/);assert.match(java,/fab\.addOnLayoutChangeListener/);
assert.match(java,/panelParams\.leftMargin=inset; panelParams\.rightMargin=inset/);assert.match(java,/ClockLayout\.headerActionMargin/);assert.match(java,/ClockLayout\.contentInset\(stage\.getWidth\(\),ClockHudView\.dialSize/);
assert.match(html,/\.clock-stage \{[^}]*margin-bottom:calc\(2mm \+ 10px\)/);assert.match(html,/\.clock-panel-scroll \{ position:absolute; left:max\(1\.2mm, calc\(50cqw - var\(--clock-content-half\)\)\); right:max\(1\.2mm, calc\(50cqw - var\(--clock-content-half\)\)\)/);assert.match(html,/--clock-content-half:max\(10\.16mm, min\(calc\(43cqw - 1\.032mm\), calc\(43cqh - 26\.961mm\)\)\)/);
assert.match(html,/#clockPage \.clock-tabs \{[^}]*margin:0 13\.74mm 0 \.7mm;[^}]*padding:0 \.5mm;[^}]*transform:translateY\(calc\(-1\.38mm - 10px\)\)/);
assert.match(html,/\.screen:has\(#clockPage:not\(\[hidden\]\)\) \.app-voice-fab \{ right:4\.375mm; border-radius:32%; border-color:#b8b8b8; background:linear-gradient\(135deg,#f4f4f4,#d4d4d4\); box-shadow:/);assert.match(html,/\.screen:has\(#clockPage\[data-theme="dark"\]:not\(\[hidden\]\)\) \.app-voice-fab \{ border-color:#fff; background:linear-gradient/);
// Screen right edge to HUD and FAB edges coincide. Navigation clears the FAB.
assert.equal(3.175+1.2,4.375); assert(3.175+13.74 >= 4.375+10+2.54-1e-8);
assert(Math.abs((2.54+10.16/2+1.38)-(4+10/2))<1e-9);
assert((2.54+10.16+2+1.2)-(4+10)>=1.9-1e-9);
const row=html.match(/<div class="clock-time-row stopwatch-time-row">([\s\S]*?)<\/div><\/div>/);
assert(row);let previous=-1;for(const id of ['previewStopwatchDisplay','previewStopwatchStart','previewLap','previewReset']) {const at=row[1].indexOf('id="'+id+'"');assert(at>previous,id);previous=at;}
const timer=html.match(/<div class="clock-section" data-clock-panel="timer" hidden>([\s\S]*?)<p class="clock-muted" id="previewTimerMessage">/)[1];
assert(!timer.includes('previewTimerDisplay') && !timer.includes('timerHourWheel') && !timer.includes('previewTimerAdd')); assert(timer.indexOf('id="previewTimerStart"')<timer.indexOf('id="previewTimerCancel"')); assert(header.includes('previewTimerAdd')); assert(html.includes('id="previewTimerForm"') && html.includes('id="timerHourWheel"'));
assert.match(java,/timeRow\(stopwatchDisplay,280,32\)/);assert.match(java,/timerRow.setGravity\(Gravity.CENTER\)/);
assert.match(java,/timerPlay=alarmOption\(R\.drawable\.ic_clock_action_play/);assert.match(java,/addTimeAction\(timerRow,timerPlay\)/);assert.match(java,/addTimeAction\(stopwatchRow,alarmOption\(R\.drawable\.ic_clock_action_lap/);
assert.match(java,/setAutoSizeTextTypeUniformWithConfiguration/);assert.match(html,/\.clock-time-scroll, \.clock-wheel-scroll \{ overflow-x:auto/);assert.match(html,/#clockPage #previewStopwatchDisplay \{ min-width:max-content/);
assert.match(java,/int navLeft=Math\.max\(0,Math\.round\(frameGap\)-dp\(4\)\)/);assert.match(java,/button\.setPadding\(dp\(12\),dp\(12\),dp\(12\),dp\(12\)\)/); assert.match(java,/new LinearLayout\.LayoutParams\(dp\(48\),dp\(48\)\)/);
assert.match(html,/#previewStopwatchDisplay \{ font-size:3\.1mm/);
// CSS face-radius formula must agree with the native .43 dial-size radius.
for(const [width,height] of [[70,110],[70,165],[35,90],[100,40]]) {
 const size=Math.max(0,Math.min(width-2.4,height-62.7));
 const inset=Math.max(1.2,width/2-Math.max(10.16,Math.min(.43*width-1.032,.43*height-26.961)));
 const expected=Math.max(1.2,(width-Math.max(20.32,.86*size))/2);
 assert(Math.abs(inset-expected)<1e-8);
}
assert.match(java,/actionScroll\.setFillViewport\(true\)/); assert.match(java,/row\.setMinimumWidth\(dp\(200\)\)/);assert.match(java,/wheelScroll\.setFillViewport\(true\)/);
const voice=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/VoiceController.java','utf8');assert.match(voice,/boolean clock=b\.getContext\(\) instanceof ClockActivity/);assert.match(voice,/ui\.softGradient\(b,colors,18\)/);assert.match(voice,/ui\.soft\(b,ui\.control,false,36\)/);assert.match(voice,/bg\.setCornerRadius\(12\*/);
assert.match(html,/class="calendar-action-icon clock-cities-icon" aria-hidden="true"/);assert.match(html,/src="clock-nav-layout\.js\?v=2"/);
console.log('Clock placement: aligned navigation, circle panels, raised FAB and accessible time controls OK');
