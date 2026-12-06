#!/usr/bin/env python3
"""Neumorphic surfaces are confined to owned pages, preserving behavior and colors."""
from pathlib import Path
root=Path(__file__).resolve().parents[1]
j=root/'app/src/main/java/com/gt30pro/launcher'
ui=(j/'AppUi.java').read_text(); html=(root/'preview/index.html').read_text()
assert 'new ClockSurfaceDrawable(density,color,dark,true,outline,cornerDp,gradient)' in ui
assert 'View.LAYER_TYPE_NONE : View.LAYER_TYPE_SOFTWARE' in ui
for file, values in {
    'SuperAppActivity': ['new ModuleGridSurface(this, this::cancelPendingSwipe)','setJavaScriptEnabled(false)','shared_page_surface','moduleGrid.setVisible(!drawerMode)'],
    'AppGridAdapter': ['ui.appIconPlate(plate)', 'ui.soft(plate,ui.control,false)', 'setImageDrawable(info.icon)', 'favorites.contains(info.packageName)'],
    'AppDrawerActivity': ['setJavaScriptEnabled(false)','shared_page_surface','installedDrawer=new InstalledDrawerSurface(this)'],
    'LauncherSettingsActivity': ['styleSwitch(glow)','SettingsButtonStyle.apply(choice,ui)','SettingsButtonStyle.apply(b,ui)', 'numberChoices("Kolom grid"','numberChoices("Baris grid"'],
    'NotesActivity': ['ui.soft(card,color,false)','ui.soft(e,ui.card,true)'],
    'TimeTableActivity': ['ui.soft(entry,color,false)','ui.soft(f,ui.card,true)','swatches[i].setText((i==0'],
    'WeatherActivity': ['ui.soft(top,ui.card,false)'],
    'CalendarActivity': ['new ClockSurfaceDrawable(getResources().getDisplayMetrics().density,fill,dark,chosen || pressed,false,12f,null,true,false)', 'ring.setStroke(dp(2), marks[i])'],
}.items():
    text=(j/(file+'.java')).read_text()
    for value in values: assert value in text,(file,value)
assert '--soft-raised:' in html and '--soft-inset:' in html
assert ':is(#superPage,#drawerPage,#weatherPage,#timetablePage,#notesPage,#calendarPage)' in html
assert '#superPage :is(.super-icon-button,.super-weather):active' in html
assert ':is(#superPage,#drawerPage,#notesPage,#timetablePage) :is(input' in html
assert '#calendarPage :is(.calendar-day.selected,.clock-action:active)' in html
assert 'ui.soft(' not in (j/'MainActivity.java').read_text()
print('Super App soft surfaces: themes, search, installed icons, controls and unchanged homescreen OK')
