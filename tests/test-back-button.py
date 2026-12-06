#!/usr/bin/env python3
"""Every launcher page shares Calendar's back arrow, size and placement."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET
root = Path(__file__).resolve().parents[1]
html=(root/'preview/index.html').read_text()
for name, button_class in [('calendar','calendar-icon-button'),('clock','app-back'),('weather','app-back'),('super','app-back'),('drawer','app-back'),('timetable','app-back'),('notes','app-back')]:
    match=re.search(r'<button class="'+button_class+r'" id="'+name+r'Back"([^>]*)>(.*?)</button>',html)
    assert match, name
    assert 'aria-label="Kembali"' in match[1] and 'title="Kembali"' in match[1]
    assert match[2] == '<span class="calendar-action-icon calendar-back-icon" aria-hidden="true"></span>'
assert "mask-image:url('assets/calendar-back.svg?v=1')" in html
for selector in ('.calendar-page .calendar-icon-button', '.app-back, .app-theme-button, .app-theme-option'):
    rule=html.split(selector+' {',1)[1].split('}',1)[0]
    for item in ('width:7.62mm','height:7.62mm','padding:0','border:0','background:transparent','place-items:center'):
        assert item in rule, (selector,item)
assert '.app-back { min-height:7.62mm; border-radius:2mm; }' in html
icon=html.split('.calendar-action-icon {',1)[1].split('}',1)[0]
assert 'width:3.81mm' in icon and 'height:3.81mm' in icon
assert 'padding:5mm 4mm 8mm' in html and '.calendar-page { background: #f4f7fa; color: #304355; padding: 5mm 4mm 8mm;' in html
ui=(root/'app/src/main/java/com/gt30pro/launcher/AppUi.java').read_text()
assert 'ImageButton back=backButton(a)' in ui and 'icon(a,R.drawable.ic_calendar_back,"Kembali")' in ui
assert 'back.setOnClickListener(v -> a.finish())' in ui
assert 'new LinearLayout.LayoutParams(dp(a,48),dp(a,48))' in ui
assert 'button.setPadding(dp(a,12),dp(a,12),dp(a,12),dp(a,12))' in ui
calendar=(root/'app/src/main/java/com/gt30pro/launcher/CalendarActivity.java').read_text()
assert 'new AppUi(this).header(this,font,"Kalender " + selected.getYear())' in calendar
ns='{http://schemas.android.com/apk/res/android}'
vector=ET.parse(root/'app/src/main/res/drawable/ic_calendar_back.xml').getroot()
assert vector.get(ns+'width')=='24dp' and vector.get(ns+'height')=='24dp'
# Super App and App Drawer are hosted by the shared script-free WebView shell; the
# native surfaces drawn on top are the module grid and the installed-app catalog.
for name in ('SuperAppActivity','AppDrawerActivity'):
    src=(root/f'app/src/main/java/com/gt30pro/launcher/{name}.java').read_text()
    assert 'setJavaScriptEnabled(false)' in src and 'shared_page_surface' in src
for name in ('CalendarActivity','ClockActivity','WeatherActivity'):
    src=(root/f'app/src/main/java/com/gt30pro/launcher/{name}.java').read_text()
    assert ('AppUi.setPageContent(this,scroll,page,' in src or 'AppUi.pageInsets(root,page,16)' in src), name
print('Back arrow design, target, placement and accessible navigation parity: OK')
