const fs=require('fs'),assert=require('assert');
const java=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockActivity.java','utf8');
const wheel=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/AlarmTimeWheel.java','utf8');
const show=java.split('private void showTimer()')[1].split('private JSONArray readTimerPresets()')[0];
let i=-1;for(const token of ['content.addView(wheelScroll)','timerRow.setGravity(Gravity.CENTER)','addTimeAction(timerRow,timerPlay)','ic_clock_action_stop','ic_calendar_add','content.addView(timerRow','content.addView(timerPresets)']) {let n=show.indexOf(token);assert(n>i,token);i=n;}
assert(!show.includes('timeRow('));assert(!show.includes('timerDisplay'));assert(java.includes('getString("timer_presets","[]")'));assert(java.includes('putString("timer_presets",saved.toString())'));
const add=java.split('private void addTimerPreset()')[1].split('private String formatTimerDuration')[0];assert(!add.includes('scheduleAt')&&!add.includes('toggleTimer'));assert(add.includes('seconds<=0'));assert(java.includes('timerHours.setValue((int)(seconds/3600))'));assert(java.includes('timer_paused_ms",0)>0'));assert(java.includes('new AlertDialog.Builder(this)'));assert(wheel.includes('public void setValue(int next)') && wheel.includes('animator.cancel()'));
console.log('Native timer controls and persisted preset selection structure OK');
