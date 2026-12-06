#!/usr/bin/env python3
"""Shared app visual tokens and semantic, theme-aware integration."""
from pathlib import Path
import re
root=Path(__file__).resolve().parents[1]
java=root/'app/src/main/java/com/gt30pro/launcher'
ui=(java/'AppUi.java').read_text(); html=(root/'preview/index.html').read_text(); js=(root/'preview/calendar.js').read_text()
for color in ('FFE5E5E5','FF000000','FF10100E','FF242424','FFF7F3E8','FFB8B8B8','FF1E1B16','FF9F3D12','FFFFB000'):
    assert color in ui, color
assert 'calendar_appearance' in ui and '"system"' in ui
assert 'Configuration.UI_MODE_NIGHT_MASK' in ui
assert 'setContentDescription(description)' in ui and 'dp(a,48)' in ui
for activity in ('ClockActivity','WeatherActivity'):
    src=(java/(activity+'.java')).read_text()
    assert 'new AppUi(this)' in src and 'ui.header(this, font,' in src and 'ui.window(this)' in src and 'AppUi.nunito(this)' in src, activity
    assert ('extends SwipeBackActivity' in src or 'extends PageSwipeActivity' in src) and 'ui.choice.equals(current.choice)' in src, activity
# Super App and App Drawer are shared-WebView shells: they wire the same theme
# state and a recoverable WebView instead of a native header.
for activity in ('SuperAppActivity','AppDrawerActivity'):
    src=(java/(activity+'.java')).read_text()
    assert ('new AppUi(this)' in src or 'new AppUi(this,true)' in src) and 'ui.window(this)' in src, activity
    assert 'setJavaScriptEnabled(false)' in src and 'WebViewRecovery' in src and 'ui.choice.equals(current.choice)' in src, activity
    assert ('extends SwipeBackActivity' in src or 'extends PageSwipeActivity' in src), activity
assert 'AppUi palette = new AppUi(this)' in (java/'CalendarActivity.java').read_text()
clock=(java/'ClockActivity.java').read_text()
for word in ('clock_tab','timer_draft','ClockAlarms.schedule','showWorld','showTimer','showStopwatch','setColorFilter(ui.ink)'):
    assert word in clock,word
for prefix in ('clock','weather','super','drawer','timetable','notes'):
    assert f'id="{prefix}Page"' in html
    assert f'id="{prefix}Theme"' not in html
    assert f'id="{prefix}Back" type="button" aria-label="Kembali"' in html
for choice in ('System','Light','Dark'):
    assert f'id="settingsTheme{choice}"' in html
assert 'id="calendarTheme"' not in html
assert "['clock','weather','super','drawer','timetable','notes']" in js
assert "win.localStorage.setItem('gt30-calendar-theme',key)" in js
assert 'prefers-color-scheme: dark' in js
for css in ('--app-bg:#e5e5e5','--app-bg:#000000','--app-text:#242424','--app-text:#f7f3e8','--app-control:#e5e5e5','--app-control:#1e1b16','--app-accent:#ffb000','--app-red:#ff625a'):
    assert css in html, css
assert 'home-screen-glass' not in html
assert 'iconGlass(' not in ui and 'iconGlass(' not in clock
for activity in ('CalendarActivity','TimeTableActivity','WeatherActivity','NotesActivity'):
    assert 'iconGlass(' not in (java/(activity+'.java')).read_text(), activity
assert 'iconGlass(' not in (java/'SuperAppActivity.java').read_text()
assert 'new ModuleGridSurface(this, this::cancelPendingSwipe)' in (java/'SuperAppActivity.java').read_text()
assert 'soft(button,control,false)' in ui
assert 'chooseTheme(' not in ui
calendar=(java/'CalendarActivity.java').read_text()
assert 'chooseTheme(' not in calendar
assert 'soft(plate,ui.control,active,false)' in clock and '.clock-tabs button.active' in html
assert 'data-clock-tab="alarm"' in html and 'prefers-reduced-motion:reduce' in html
assert 'id="appVoiceFab"' in html and '.calendar-page:not([hidden])' in html
print('Shared app theme, header, palettes, clock state, preview and glass-free homescreen: OK')
