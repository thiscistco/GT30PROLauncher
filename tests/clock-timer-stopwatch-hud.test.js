const fs=require('fs'),assert=require('assert');
const java=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockActivity.java','utf8'),hud=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockHudView.java','utf8'),html=fs.readFileSync('preview/index.html','utf8');
assert(java.includes('hud.setTimerFinish(tab==2 && running ? end : 0)'));assert(hud.includes('float orbit=innerRadius*.955f, markerRadius=innerRadius*.025f'));
assert(.955+.025<1);assert(hud.includes('if(timerFinish>0)') && hud.includes('ClockMarkerGeometry.edge(innerRadius,radius,i)'));
assert(hud.includes('void setStopwatch(long elapsedMs, boolean paused)') && hud.includes('totalSeconds/3600,(totalSeconds/60)%60,totalSeconds%60,ms%1000'));
assert(java.includes('long stopwatchMs=elapsed()') && java.includes('hud.setStopwatch(stopwatchMs,!swRunning)') && java.includes('lastHudStopwatchMs=-1'));
assert(java.includes('stopwatchRow.setGravity(Gravity.CENTER)') && java.includes('stopwatchRow.setMinimumWidth(dp(104))'));
assert(!java.includes('stopwatchDisplay') && !html.includes('id="previewStopwatchDisplay"'));
assert(java.includes('confirmClockAction("Reset stopwatch dan hapus semua lap?"') && java.includes('swRunning=false;swAccumulated=0;swStarted=0;laps=new JSONArray();saveStopwatch();showTab(3)'));
for(const icon of ['lap','reset']) {
 const svg=fs.readFileSync(`preview/assets/clock-action-${icon}.svg`,'utf8'),xml=fs.readFileSync(`app/src/main/res/drawable/ic_clock_action_${icon}.xml`,'utf8');
 const dots=[...svg.matchAll(/cx="([\d.]+)" cy="([\d.]+)"/g)].map(m=>[+m[1],+m[2]]);
 const points=[...xml.matchAll(/M([\d.]+),([\d.]+) a([\d.]+),[\d.]+/g)].map(m=>[+m[1]+ +m[3],+m[2]]);
 assert(dots.length>20 && dots.length===points.length);for(let i=0;i<dots.length;i++) { assert(Math.abs(dots[i][0]-points[i][0])<.001 && Math.abs(dots[i][1]-points[i][1])<.001,icon+' icon parity'); }
}
console.log('Native timer marker, stopwatch HUD and redesigned icon parity OK');
