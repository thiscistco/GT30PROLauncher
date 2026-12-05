#!/usr/bin/env python3
"""Check icon conventions including the explicit round voice-eye exception."""
from pathlib import Path
import xml.etree.ElementTree as ET
import re
import importlib.util
from PIL import Image, ImageChops
root=Path(__file__).resolve().parents[1]
ns='{http://schemas.android.com/apk/res/android}'
for icon in (root/'app/src/main/res/drawable').glob('ic_*.xml'):
    vector=ET.parse(icon).getroot()
    if icon.name=='ic_voice_review_eye.xml':
        assert vector.get(ns+'viewportWidth')=='24' and vector.find('path').get(ns+'pathData')=='M3.5,12 a8.5,8.5 0 1,0 17,0 a8.5,8.5 0 1,0 -17,0 z'
        continue
    if icon.name in ('ic_voice_review_save_rounded.xml','ic_voice_review_cancel_rounded.xml'):
        assert vector.get(ns+'viewportWidth')=='24' and vector.get(ns+'viewportHeight')=='24'
        assert all(p.get(ns+'strokeLineCap')=='round' for p in vector.findall('path'))
        continue
    if icon.name=='ic_hidden_folder.xml':
        assert vector.get(ns+'viewportWidth')=='24' and vector.get(ns+'viewportHeight')=='24'
        assert vector.get(ns+'width')==vector.get(ns+'height')
        paths=vector.findall('path'); assert paths and all(p.get(ns+'strokeLineCap')=='round' and p.get(ns+'strokeLineJoin')=='round' for p in paths)
        continue
    if icon.name.startswith('ic_voice_eye_') or icon.name=='ic_shared_favorite.xml':
        assert vector.get(ns+'viewportWidth')=='24' and vector.get(ns+'viewportHeight')=='24'
        continue
    assert vector.get(ns+'viewportWidth')=='13' and vector.get(ns+'viewportHeight')=='13',icon
    assert vector.get(ns+'width')==vector.get(ns+'height'),icon
    paths=vector.findall('path'); assert paths and all(re.search(r'a(?:0?\.\d+),(?:0?\.\d+)',p.get(ns+'pathData','')) for p in paths),icon
    assert all(p.get(ns+'strokeColor') is None for p in paths),icon
for icon in (root/'preview/assets').glob('*.svg'):
    svg=ET.parse(icon).getroot()
    if icon.name=='voice-review-eye.svg':
        assert svg.get('viewBox')=='0 0 24 24' and len(svg)==1 and svg[0].get('r')=='8.5'
        continue
    if icon.name in ('voice-rounded.svg','voice-review-save-rounded.svg','voice-review-cancel-rounded.svg'):
        assert svg.get('stroke-linecap')=='round' and svg.get('fill')=='none'
        continue
    if icon.name.startswith('voice-eye-'):
        assert svg.get('viewBox')=='0 0 24 24'
        continue
    assert svg.get('viewBox')=='0 0 13 13',icon
    circles=list(svg); assert len(circles)>0 and all(c.tag.endswith('circle') for c in circles),icon
assert (root/'preview/assets/module-farm.svg').read_bytes()==(root/'preview/assets/editor-game.svg').read_bytes()
for file,icon in [('NoteReminders.java','ic_module_notes'),('CalendarReminderReceiver.java','ic_module_calendar'),('ClockAlertReceiver.java','ic_clock_alarm'),('VoiceService.java','ic_voice_mic')]:
    text=(root/'app/src/main/java/com/gt30pro/launcher'/file).read_text()
    assert '.setSmallIcon(R.drawable.'+icon+')' in text,file
spec=importlib.util.spec_from_file_location('launcher_icons',root/'tools/gen_icons.py');module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
for folder,size in [('mipmap-xxxhdpi',192),('mipmap-xxhdpi',144)]:
    for name,build in [('ic_launcher',module.make_app_icon),('ic_launcher_round',module.make_round_icon)]:
        expected=build(192)
        if size!=192: expected=expected.resize((size,size),Image.Resampling.LANCZOS)
        actual=Image.open(root/'app/src/main/res'/folder/(name+'.png')).convert('RGBA')
        assert actual.size==(size,size) and not ImageChops.difference(actual,expected).getbbox(),name
print('Dot-matrix icons retained outside shared pages; shared folder icon, round voice eyes and shared icons, game shortcut, notification icons and launcher identity OK')
