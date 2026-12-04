const fs=require('fs'),assert=require('assert');const root='app/src/main/java/com/gt30pro/launcher/';
const main=fs.readFileSync(root+'MainActivity.java','utf8'),clock=fs.readFileSync(root+'ClockActivity.java','utf8'),hud=fs.readFileSync(root+'ClockHudView.java','utf8');
assert(main.includes('HomeActiveClock.choose(end>now,sw,p.getString("home_latest_clock",""))'));
assert(main.includes('p.getInt("sw_boot",-1)==boot') && main.includes('SystemClock.elapsedRealtime()-p.getLong("sw_start",0)'));
assert(main.includes('activeClockHud.setVisibility(activeClockMode.isEmpty() ? View.GONE : View.VISIBLE)'));
assert(main.includes('new Intent(this,ClockActivity.class).putExtra("voice_action",activeClockMode)'));
assert(main.includes('clockHandler.removeCallbacks(activeClockTick)') && main.includes('if (!homeResumed || activeClockHud==null) return'));
assert(clock.includes('if(ClockAlarms.scheduleAt(this,ClockAlarms.TIMER_FIRE,0,newEnd)) { markHomeClockStarted("timer")'));
assert.equal((clock.match(/markHomeClockStarted\("stopwatch"\)/g)||[]).length,2); // button and voice
assert(hud.includes('if(compact) ClockSurfaceDrawable.drawPlate(canvas,frame,0f,card,dark,true,density,true,null,refined)') && hud.includes('float size=compact ? Math.min(getWidth(),getHeight())'));
assert(main.includes('Math.min(112.5f*getResources().getDisplayMetrics().density,Math.min(root.getWidth()*.3f,root.getHeight()*.18f))'));
assert(hud.includes('else ClockSurfaceDrawable.drawProportionalPlate(canvas,frame,card,dark,true,density,true,null,refined)'));
console.log('Native active home HUD: running state, reboot guard, direct navigation and lifecycle OK');
