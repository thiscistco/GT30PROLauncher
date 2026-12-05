#!/usr/bin/env python3
"""Verify matching rounded-line icons and accessibility controls in both clients."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[1]
html = (root/'preview/index.html').read_text()
activity = (root/'app/src/main/java/com/gt30pro/launcher/NotesActivity.java').read_text()
ns = '{http://schemas.android.com/apk/res/android}'
for name in ('notes','archive','trash','list','grid','staggered','tag','checklist','done','backup','pin','unpin','restore','color'):
    svg = ET.parse(root/f'preview/assets/notes-{name}.svg').getroot()
    vector = ET.parse(root/f'app/src/main/res/drawable/ic_notes_{name}.xml').getroot()
    svg_paths = [node.get('d') for node in svg]
    vector_paths = [node.get(ns+'pathData') for node in vector.findall('path')]
    assert svg_paths == vector_paths and svg_paths, name
    assert svg.get('viewBox') == '0 0 24 24'
    assert svg.get('stroke-linecap') == 'round' and svg.get('stroke-linejoin') == 'round'
    assert f'.notes-icon-{name}' in html
for name in ('notesSection','notesLayout','notesAdd','notesTag','notesAddChecklist'):
    assert re.search(r'<(?:button|select)\b[^>]*id="'+name+r'"[^>]*aria-label=',html), name
assert 'aria-label="Selesai"' in html and 'setTooltipText(description)' in activity
assert 'iconGlass(' not in activity
print('Notes icons: matching rounded-line Android/preview paths and accessible names OK')
