const fs=require('fs'),assert=require('assert');
const java=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockActivity.java','utf8');
const hud=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockHudView.java','utf8');
const alarms=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockAlarms.java','utf8');
const show=java.split('private void showTimer()')[1].split('private JSONArray readTimerPresets()')[0];
let i=-1;for(const token of ['ic_calendar_add,"Tambah timer"','headerActionSlot.addView(add','setupClockEditor("timer")','timerRow.setGravity(Gravity.CENTER)','addTimeAction(timerRow,timerPlay)','ic_clock_action_stop','content.addView(timerRow','content.addView(timerPresets)']) {let n=show.indexOf(token);assert(n>i,token);i=n;}
assert(!show.includes('wheelScroll') && !show.includes('timerDisplay'));assert(java.includes('getString("timer_presets","[]")'));assert(java.includes('putString("timer_presets",saved.toString())'));
const editor=java.split('private void editTimer()')[1].split('private long selectedTimerDuration()')[0];assert(!editor.includes('scheduleAt')&&!editor.includes('toggleTimer'));assert(editor.includes('seconds<=0') && editor.includes('new EditText(this)') && editor.includes('alarmEditor.addView(wheelScroll)'));assert(java.includes('timer_paused_ms",0)>0'));assert(java.includes('clockDialog().setMessage("Hapus timer "'));assert(java.includes('FrameLayout box=new FrameLayout(this); box.setMinimumHeight(dp(64)); soft(box,ui.card,true,true)'));
assert(java.includes('tab==2 && (running || paused>0 || p.getBoolean("timer_hud",false))'));assert(alarms.includes('.remove("timer_hud")'));assert(hud.includes('void setTimer(long remainingMs, boolean paused)'));
assert(java.includes('typeof')===false);assert(java.includes('raw.optLong(i)>0') && java.includes('UUID.randomUUID()')); // legacy numeric presets migrate
console.log('Native timer editor, named persisted presets, and HUD lifecycle OK');
