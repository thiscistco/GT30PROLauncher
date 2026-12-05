#!/usr/bin/env python3
"""Check icon conventions including the explicit round voice-eye exception."""
from pathlib import Path
import xml.etree.ElementTree as ET
import importlib.util
import json
from PIL import Image, ImageChops
root=Path(__file__).resolve().parents[1]
ns='{http://schemas.android.com/apk/res/android}'
mapping=json.loads((root/'tools/line-icons.json').read_text())
# Launcher-owned glyphs are rounded 24×24 lines, not the retired dot matrix.
for resource in mapping:
    stem=resource.removeprefix('ic_').replace('_','-')
    vector=ET.parse(root/'app/src/main/res/drawable'/f'{resource}.xml').getroot()
    svg=ET.parse(root/'preview/assets'/f'{stem}.svg').getroot()
    assert vector.get(ns+'viewportWidth')=='24' and vector.get(ns+'viewportHeight')=='24',resource
    assert vector.get(ns+'width')=='24dp' and vector.get(ns+'height')=='24dp',resource
    assert svg.get('viewBox')=='0 0 24 24',resource
    assert svg.get('stroke-linecap')=='round' and svg.get('stroke-linejoin')=='round',resource
    vector_paths=[p.get(ns+'pathData') for p in vector.findall('path')]
    svg_paths=[p.get('d') for p in list(svg)]
    assert vector_paths==svg_paths and vector_paths,resource
    assert all(p.get(ns+'strokeLineCap')=='round' and p.get(ns+'strokeLineJoin')=='round' for p in vector.findall('path')),resource
    assert all(p.get(ns+'strokeWidth')=='1.8' for p in vector.findall('path')),resource
# Functional robot-eye artwork is the deliberate exception.
for icon in (root/'app/src/main/res/drawable').glob('ic_voice_eye_*.xml'):
    vector=ET.parse(icon).getroot()
    assert vector.get(ns+'viewportWidth')=='24' and vector.get(ns+'viewportHeight')=='24',icon
    assert (root/'preview/assets'/(icon.stem[3:].replace('_','-')+'.svg')).exists()
eye=ET.parse(root/'app/src/main/res/drawable/ic_voice_review_eye.xml').getroot()
assert eye.get(ns+'viewportWidth')=='24' and eye.find('path').get(ns+'pathData')=='M3.5,12 a8.5,8.5 0 1,0 17,0 a8.5,8.5 0 1,0 -17,0 z'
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
print('Rounded-line icons on Android/preview, robot-eye exception, notification icons and launcher identity: OK')
