// The top title remains; no duplicated feature labels remain in the HUD.
const fs=require('fs'),assert=require('assert');
const html=fs.readFileSync('preview/index.html','utf8');
const java=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockActivity.java','utf8');
assert(!html.includes('clock-feature-header') && !html.includes('data-clock-header='));
assert(!java.includes('setFeatureTitle(') && !java.includes('featureLabel('));
assert(java.includes('headerLabel.setText(TAB_NAMES[i].toUpperCase(Locale.ROOT))'));
assert(html.includes("byId('clockTitle').textContent = {world:'JAM',alarm:'ALARM',timer:'TIMER',stopwatch:'STOPWATCH'}[name]"));
const header=html.match(/<div class="app-top"><button class="app-back" id="clockBack"[\s\S]*?<\/div>/)[0];
assert(header.includes('id="previewCitiesButton"') && header.includes('id="previewAddAlarm"'));
assert(html.includes("byId('previewCitiesButton').hidden = name !== 'world'"));
assert(html.includes("byId('previewAddAlarm').hidden = name !== 'alarm'"));
assert(java.includes('headerActionSlot.addView(add') && java.includes('headerActionSlot.addView(choose'));
assert(java.includes('ClockLayout.headerActionMargin('));
console.log('Header actions and title: no duplicated HUD feature labels OK');
