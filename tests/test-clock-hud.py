#!/usr/bin/env python3
"""Clock world-first layout, fixed bottom navigation and HUD geometry."""
from pathlib import Path
import re
root=Path(__file__).resolve().parents[1]
clock=(root/'app/src/main/java/com/gt30pro/launcher/ClockActivity.java').read_text()
hud=(root/'app/src/main/java/com/gt30pro/launcher/ClockHudView.java').read_text()
html=(root/'preview/index.html').read_text()
assert 'private int tab = 1;' in clock and 'state.getInt("clock_tab",1)' in clock
assert 'new ClockHudView(this,ui,doto)' in clock
assert 'new LinearLayout.LayoutParams(-1,0,1)' in clock and 'page.addView(stage,stageParams)' in clock
assert 'page.addView(tabsScroll,barParams)' in clock and 'stage.addView(tabsScroll' not in clock
assert 'panelParams.bottomMargin=dp(16)' in clock and 'stage.addOnLayoutChangeListener' in clock
assert 'ClockHudView.dialSize(stage.getWidth(),stage.getHeight(),density,true)' in clock
assert 'hud.setEditorOpen(true)' in clock
assert 'panelParams.topMargin=panelTop' in clock and 'int baseTop=Math.max(0,Math.min(stage.getHeight(),top))' in clock
assert 'panelScroll.setVisibility(View.VISIBLE)' in clock and 'else if (tab != 1) showTab(1); else super.onBackPressed();' in clock
assert 'hud.setTime(Calendar.getInstance())' in clock and 'second != lastHudSecond' in clock
assert 'handler.removeCallbacks(tick)' in clock and 'lastHudSecond=-1' in clock
assert 'Calendar.HOUR_OF_DAY' in hud and 'Calendar.MINUTE' in hud and 'Calendar.SECOND' in hud
assert 'String.format(Locale.US,"%02d:%02d:%02d",h,m,s)' in hud
assert 'i<60' in hud and 'i%5==0' in hud and 'second/60' in hud
assert 'ui.ink' in hud and 'ui.card' in hud and 'ui.border' in hud
assert 'float size=compact ? Math.min(getWidth(),getHeight()) : dialSize(getWidth(),getHeight(),density,editorOpen)' in hud
assert 'height-2f*gap-(editorOpen ? 380f : 220f)*density' in hud and 'cy=compact ? getHeight()/2f : gap+size/2f' in hud
assert 'radius,card,dark,true,density,true,null,refined)' in hud and 'innerRadius,card,dark,false,density,true,null,refined)' in hud and 'setTextSize(size*.105f)' in hud
assert 'innerRadius=radius*.76f' in hud and 'paint.setColor(ink); canvas.drawText' in hud
assert 'ClockSurfaceDrawable.drawProportionalPlate(canvas,frame,card,dark,true,density,true,null,refined)' in hud and 'clock-hud-face, .clock-hud-inner { fill:var(--app-card);' in html
assert 'RectF frame=new RectF(horizontal,gap,getWidth()-horizontal,getHeight()-gap)' in hud
assert '.clock-hud { touch-action:pan-y; position:absolute; inset:1.2mm 0;' in html and 'background:var(--app-card); border:1px solid var(--app-border); border-radius:3mm' in html
assert 'container-type:size' in html and '100cqh - 62.7mm' in html
assert '#clockPage .clock-tabs { flex:none; display:flex; justify-content:flex-start' in html
assert 'clock-hud-face, .clock-hud-inner { fill:var(--app-card);' in html and "fill:var(--app-text); font:800 25.2px" in html
assert 'stopwatchRow.setGravity(Gravity.CENTER)' in clock and 'timerRow.setGravity(Gravity.CENTER)' in clock and 'hud.setStopwatch(stopwatchMs,!swRunning)' in clock
assert 'setContentDescription("Jam " + value +' in hud
assert 'ClockAlarms.schedule' in clock and 'timer_draft' in clock and 'saveStopwatch()' in clock
# The outer well is recessed, the inner disc is raised, and each theme supplies shadow colors.
assert hud.index('radius,card,dark,true,density,true,null,refined)') < hud.index('innerRadius,card,dark,false,density,true,null,refined)')
assert '<circle class="clock-hud-face"' in html and '<circle class="clock-hud-inner"' in html
assert 'filter:url(#clockHudInset)' in html and 'operator="out"' in html
assert '--clock-shadow-dark:#5e6064' in html and '--clock-shadow-dark:#000' in html
hud_markup=html.split('<div class="clock-hud"',1)[1].split('</svg>',1)[0]
assert len(re.findall(r'<line class="major"',hud_markup))==12
assert len(re.findall(r'<line class="minor"',hud_markup))==48
assert 'id="clockHudText"' in hud_markup and 'id="clockHudMarker"' in hud_markup
assert "now.getHours()" in html and "now.getMinutes()" in html and "now.getSeconds()" in html
assert "window.clockShowHud" in html and "window.clockReturnToHud" in html
assert 'data-clock-panel="alarm" hidden' in html and 'data-clock-panel="world">' in html
for name in ('timer','stopwatch'): assert f'data-clock-panel="{name}" hidden' in html
# Keep the content panel within the stage at typical and cramped viewport sizes.
for width,height in ((405,700),(320,400),(600,220),(240,120)):
 gap=min(8,min(width,height)*.05); size=max(0,min(width-2*gap,height-2*gap-380))
 head=max(0,min(round(gap+size+4),height-48)); panel=min(height,head+48)
 assert 0<=head<=height and 0<=panel<=height
 if size: assert gap+size*.93 < head
assert 'ClockTime.countdown(when,now)' in clock and 'ClockAlarms.nextTime(a,now)' in clock
assert 'R.drawable.ic_calendar_add' in clock and 'alarmOption(R.drawable.ic_calendar_add,"Tambah alarm"' in clock
print('Clock HUD: world default, scrollable content, local time, lifecycle and bottom navigation OK')
