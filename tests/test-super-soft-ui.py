#!/usr/bin/env python3
"""Neumorphic surfaces are confined to owned pages, preserving behavior and colors."""
from pathlib import Path
root=Path(__file__).resolve().parents[1]
j=root/'app/src/main/java/com/gt30pro/launcher'
ui=(j/'AppUi.java').read_text(); html=(root/'preview/index.html').read_text()
assert 'new ClockSurfaceDrawable(density,color,dark,true,outline,cornerDp,gradient)' in ui
assert 'View.LAYER_TYPE_NONE : View.LAYER_TYPE_SOFTWARE' in ui
for file, values in {
    'SuperAppActivity': ['ui.soft(superSearch,ui.card,true)','ui.soft(button,ui.control,false)','ui.soft(weatherView,ui.control,false)', 'ui.soft(filter,ui.card,true)','button.setImageTintList(null); button.clearColorFilter()', 'sortModules(moduleGrid)', 'InstalledApps.launch(this,key)'],
    'AppGridAdapter': ['ui.appIconPlate(plate)', 'ui.soft(plate,ui.control,false)', 'setImageDrawable(info.icon)', 'favorites.contains(info.packageName)'],
    'AppDrawerActivity': ['ui.soft(searchBox,ui.card,true)'],
    'LauncherSettingsActivity': ['styleSwitch(glow)','SettingsButtonStyle.apply(choice,ui)','SettingsButtonStyle.apply(b,ui)', 'choice.setSelected(active)', 'new SettingsSizeIcon'],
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
