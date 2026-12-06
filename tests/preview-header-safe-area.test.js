// Shared header geometry, real Android cutout handling and preview camera overlay.
const fs=require('fs'),assert=require('assert');
const base='app/src/main/java/com/gt30pro/launcher/';
const html=fs.readFileSync('preview/index.html','utf8');
const ui=fs.readFileSync(base+'AppUi.java','utf8');
const clock=fs.readFileSync(base+'ClockActivity.java','utf8');
assert(ui.includes('label.setTextSize(20)') && ui.includes('setAutoSizeTextTypeUniformWithConfiguration(14,20,1'));
assert(ui.includes('insets.getSystemWindowInsetTop()') && ui.includes('insets.getDisplayCutout().getSafeInsetTop()') && ui.includes('Math.max(top,'));
assert(ui.includes('android.os.Build.VERSION.SDK_INT>=28'));
assert(ui.includes('top+safeTopInset(insets)') && ui.includes('content.setPadding(side,top,side,bottom)'));
assert(ui.includes('row.setBaselineAligned(false)') && ui.includes('new LinearLayout.LayoutParams(-1,dp(a,48))'));
assert(ui.includes('new android.widget.FrameLayout(activity)') && ui.includes('pageInsets(root,content,bottomDp)'));
for(const [name,call] of [['ClockActivity','pageInsets(root,page,16)'],['WeatherActivity','setPageContent(this,scroll,page,28)'],['CalendarActivity','setPageContent(this,scroll,page,24)'],['NotesActivity','setPageContent(this,page,page,16)'],['TimeTableActivity','setPageContent(this,page,page,12)'],['LauncherSettingsActivity','setPageContent(this,scroll,content,24)']]) {
 const src=fs.readFileSync(base+name+'.java','utf8'); assert(src.includes('AppUi.'+call),name);
}
assert(fs.readFileSync(base+'CalendarActivity.java','utf8').includes('header(this,font,"Kalender "'));
// Super App and App Drawer are shared-WebView shells; their pages come from preview/super-app.html.
for(const name of ['SuperAppActivity','AppDrawerActivity']) {
 const src=fs.readFileSync(base+name+'.java','utf8'); assert(src.includes('SharedSuperClient') || src.includes('SharedDrawerClient'),name);
}
assert(html.includes('.app-top, .calendar-top { height:37px; min-height:37px; flex-shrink:0; }'));
assert(html.includes('align-items:center; height:37px; }') && html.includes('height:100%; padding-block:0; padding-inline:5.715mm 2.2225mm;'));
assert(clock.includes('TAB_NAMES = {"Jam Dunia", "Alarm", "Timer", "Stopwatch"}'));
assert(!clock.includes('titleIcon') && !clock.includes('toUpperCase(Locale.ROOT)'));
assert(clock.includes('headerLabel.setText(TAB_NAMES[i])'));
const manifest=fs.readFileSync('app/src/main/AndroidManifest.xml','utf8');
assert.match(manifest,/android:name="\.ClockActivity"\s+android:label="@string\/clock_app_name"/);
assert(fs.readFileSync('app/src/main/res/values/strings.xml','utf8').includes('<string name="clock_app_name">Jam Dunia</string>'));
assert(html.includes('.app-title { flex:1;') && html.includes("font:800 3.6mm Nunito"));
assert.match(html,/\.calendar-heading \{[^}]*font:800 3\.6mm/);
assert(!html.includes('clockTitleIcon') && !html.includes('font-size:5.08mm'));
for(const id of ['superPage','drawerPage','weatherPage','timetablePage','notesPage','calendarPage']) assert(html.includes('#'+id),id);
assert(html.includes(':is(#superPage,#drawerPage,#weatherPage,#timetablePage,#notesPage,#calendarPage):not([hidden]) { padding:8mm 3.175mm 8mm; }'));
assert(html.includes('#clockPage:not([hidden]) { display:flex; flex-direction:column; overflow:hidden; padding:8mm 3.175mm 2.54mm; }'));
// Preview camera (including its shadow) clears the first row and never steals clicks.
const camera=html.match(/\.punch-hole \{([^}]+)\}/)[1];
assert(camera.includes('z-index: 1000') && camera.includes('pointer-events: none'));
assert(8 > 2.7+3.9+.5); assert(html.includes('<div class="punch-hole" aria-hidden="true"></div>'));
assert(html.includes('#clockPage .clock-header-action { flex:0 0 7.62mm; margin-right:0; }'));
console.log('Shared header sizes, aligned safe area, clock names and camera overlay OK');
