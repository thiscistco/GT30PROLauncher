const fs=require('fs'),assert=require('assert');
const java=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockActivity.java','utf8');
const html=fs.readFileSync('preview/index.html','utf8');
assert(java.includes('panelScroll = new ScrollView(this)'));
assert(java.includes('content.setPadding(0, dp(8), 0, dp(20)); panelScroll.addView(content)'));
assert(java.includes('content.addView(worldList)') && java.includes('worldList.addView(row,new LinearLayout.LayoutParams(-1,-2))'));
assert(java.includes('row.setMinimumHeight(dp(64)); soft(row,ui.card,true,true)'));
const timeRow=java.split('private LinearLayout timeRow(')[1].split('private void addTimeAction(')[0];
for(const v of ['soft(display,ui.card,true,true)','row.addView(display,new LinearLayout.LayoutParams(0,dp(48),1))','scroll.addView(row); content.addView(scroll)']) assert(timeRow.includes(v),v);
assert(java.includes('timeRow(stopwatchDisplay,280,32)'));
assert(java.includes('wheelScroll.addView(frame); alarmEditor.addView(wheelScroll)')); // picker is in the timer editor
assert(html.includes('.clock-time-scroll { padding:1mm 0; margin-top:-1mm; }'));
assert(html.includes('gap:.635mm; box-sizing:border-box; width:max-content; padding:0 1.1mm 1.1mm 0;'));
assert(html.includes('height:7.62mm; margin:0; padding:.64mm;'));
assert(html.includes('#clockPage #previewStopwatchDisplay { min-width:max-content; }'));
console.log('World, timer and stopwatch share a content origin with shadow clearance');
