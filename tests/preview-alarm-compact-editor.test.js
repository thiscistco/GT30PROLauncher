const fs=require('fs'),assert=require('assert');
const html=fs.readFileSync('preview/index.html','utf8');
const java=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockActivity.java','utf8');
const wheel=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/AlarmTimeWheel.java','utf8');
for(const id of ['previewCitiesClose','previewAlarmClose','previewSoundButton','previewCancelAlarm','previewSaveAlarm']) assert(html.includes('#'+id),id);
for(const name of ['alarmCloseButton','close','soundButton','vibration','cancelAlarm','saveAlarm']) assert(java.includes(`compactFeatureButton(${name})`),name);
assert(java.includes('android.R.attr.state_selected') && java.includes('bg(ui.control,true,true)'));
assert(java.includes('soundButton.setSelected(!editingSound.isEmpty())') && java.includes('vibration.setSelected(vibrate[0])'));
assert(html.includes('#previewSoundButton[data-sound-active="true"]') && html.includes('.alarm-vibrate:has(input:checked)'));
assert(html.includes('box-shadow:var(--clock-inset)') && html.includes('box-shadow:var(--clock-raised)'));
for(const id of ['alarmHourWheel','alarmMinuteWheel']) {
 const markup=html.match(new RegExp(`<div class="alarm-wheel" id="${id}"[^>]*>(.*?)</div>`))[1];
 assert(markup.includes('wheel-value') && !markup.includes('wheel-prev') && !markup.includes('wheel-next'));
}
assert(html.includes('@keyframes alarm-enter-up') && html.includes('@keyframes alarm-enter-down') && html.includes('prefers-reduced-motion'));
assert(wheel.includes('ValueAnimator.ofFloat(0,1)') && wheel.includes('ACTION_SCROLL_FORWARD') && wheel.includes('ACTION_SCROLL_BACKWARD') && wheel.includes('KEYCODE_DPAD_UP'));
assert(!java.includes('daysScroll') && java.includes('dayRow.addView(chip,params)'));
assert(java.includes('compactSurface(chip)') && java.includes('chip.setTextColor(ui.ink)'));
assert(!java.includes('soft(chip,selected ? ui.selected'));
assert(html.includes('#clockPage .alarm-days input:checked + span, #clockPage .alarm-days label:active span { box-shadow:var(--clock-inset); }'));
assert(html.includes('::before { background:var(--app-control); box-shadow:var(--clock-inset); }'));
assert(!html.includes('#clockPage .alarm-days input:checked + span { background:var(--app-selected)'));
assert(html.includes('gap:.32mm; overflow:hidden') && html.includes('flex:1 1 0; min-width:0; height:7.62mm'));
console.log('Compact alarm controls, single-value animated swipe wheels, responsive day row OK');
