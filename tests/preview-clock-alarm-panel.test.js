// Equal HUD header positioning, equal chooser/editor geometry and matching compact controls.
const fs=require('fs'),assert=require('assert');
const html=fs.readFileSync('preview/index.html','utf8');
const java=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockActivity.java','utf8');
for(const tab of ['alarm','world','timer','stopwatch']) {
 assert(html.includes(`.clock-stage:has([data-clock-panel="${tab}"]:not([hidden])) [data-clock-header="${tab}"]`),tab);
 assert(html.includes(`.clock-stage:has([data-clock-panel="${tab}"]:not([hidden])) .clock-panel-scroll`),tab);
}
assert(java.includes('featureHeader.setVisibility(View.VISIBLE)'));
assert(java.includes('int panelTop=Math.min(stage.getHeight(),headerTop+dp(48))'));
for(const title of ['ALARM','JAM','TIMER','STOPWATCH']) assert(java.includes(`setFeatureTitle("${title}")`));
const bounds=id=>html.match(new RegExp(`#${id}:not\\(\\[hidden\\]\\) \\{([^}]+)\\}`))[1].match(/inset:([^;]+);/)[1];
assert.equal(bounds('previewCities'),bounds('previewAlarmForm'));
assert(bounds('previewCities').includes('max(1.2mm, calc(50cqw - var(--clock-content-half)))'));
assert(java.includes('ClockLayout.overlayInset(inset,density)'));
assert.match(java,/chooserParams\.setMargins\(margin,panelTop,margin,bottom\)/);
assert.match(java,/editorParams\.setMargins\(margin,panelTop,margin,bottom\)/);
assert.match(java,/editorScrollParams\.setMargins\(dp\(8\),dp\(64\),dp\(8\),dp\(8\)\)/);
assert(html.includes('class="city-chooser-scroll alarm-editor-scroll"'));
assert(html.includes('id="previewAlarmClose" type="button" aria-label="Tutup pengaturan alarm"'));
assert(java.includes('alarmCloseButton.requestFocus()') && java.includes('alarmAddButton.requestFocus()'));
assert(java.includes('stage.removeView(alarmOverlay)') && java.includes('alarmOverlay.setVisibility(View.GONE)'));
assert(java.includes('panelScroll.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS)'));
for(const text of ['compactFeatureButton(add)','compactFeatureButton(choose)','compactFeatureButton(button); timeIcon(button)']) assert(java.includes(text),text);
const compact=java.match(/private void compactFeatureButton\(ImageButton button\) \{([\s\S]*?)\n    \}/)[1];
assert(compact.includes('compactSurface(button)') && compact.includes('button.setPadding(dp(16),dp(16),dp(16),dp(16))'));
assert(java.match(/private void compactSurface\(View button\) \{([\s\S]*?)\n    \}/)[1].includes('dp(5)'));
assert(html.includes('#clockPage :is(#previewCitiesButton,.clock-alarm-add,.clock-time-row .clock-control)::before'));
assert(html.includes('#clockPage :is(#previewCitiesButton,.clock-alarm-add,.clock-time-row .clock-control) .calendar-action-icon { position:relative; width:2.54mm; height:2.54mm; }'));
assert(java.includes('new LinearLayout.LayoutParams(dp(48),dp(48))'));
console.log('Clock labels, alarm overlay and compact add/time controls: shared geometry and accessible targets OK');
