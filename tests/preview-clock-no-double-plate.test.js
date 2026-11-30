// A generic raised background must not be applied underneath a compact plate.
const fs=require('fs'),assert=require('assert');
const html=fs.readFileSync('preview/index.html','utf8');
const java=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockActivity.java','utf8');
const generic='#clockPage :is(.app-back,.clock-action,.alarm-option):not(.clock-compact)';
assert(html.includes(generic+' { background:var(--app-control)'));
assert(html.includes(generic+':active { box-shadow:var(--clock-inset)'));
const compact='#clockPage :is(#previewCitiesButton,.clock-alarm-add,.clock-time-row .clock-control,.timer-preset .clock-control)';
assert(html.includes(compact+' { position:relative; box-sizing:border-box; background:transparent; border:0; box-shadow:none; padding:0; }'));
assert(html.includes(compact+'::before { content:"";'));
assert(html.includes(compact+':focus-visible::before { outline:2px solid var(--app-text)'));
assert(!html.includes('#clockPage .clock-time-row .clock-control { background:'));
assert(!html.includes('#clockPage #previewCitiesButton::before {'));
for(const id of ['previewCitiesButton','previewAddAlarm','previewTimerStart','previewTimerCancel','previewStopwatchStart','previewLap','previewReset','previewCitiesClose','previewAlarmClose','previewSoundButton','previewCancelAlarm','previewSaveAlarm']) {
 const markup=html.match(new RegExp(`<button class="([^"]+)" id="${id}"`)); assert(markup && markup[1].split(' ').includes('clock-compact'),id);
}
assert(html.includes('class="alarm-option alarm-vibrate clock-compact"'));
assert(html.includes(':not(.clock-compact):active { box-shadow:var(--clock-inset)'));
const helper=java.match(/private void compactSurface\(View button,int inset\) \{([\s\S]*?)\n    \}/)[1];
assert(helper.includes('button.setForeground(null)'));
assert(helper.includes('button.setStateListAnimator(null)') && helper.includes('button.setElevation(0f)') && helper.includes('button.setTranslationZ(0f)'));
assert(helper.includes('button.setBackgroundTintList(null)'));
assert(helper.includes('bg(ui.control,true,false)') && !helper.includes('bg(ui.selected'));
assert(helper.includes('focused && !v.isInTouchMode()'));
assert(helper.includes('setOnFocusChangeListener'));
assert(helper.includes('new android.graphics.drawable.InsetDrawable(focus,inset+dp(4))'));
assert(java.includes('compactFeatureButton(add)') && java.includes('compactFeatureButton(choose)') && java.includes('compactFeatureButton(button); timeIcon(button)'));
console.log('Compact clock buttons: one visible plate, plate-aligned focus and unchanged touch targets OK');
