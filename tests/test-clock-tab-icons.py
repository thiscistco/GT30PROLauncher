#!/usr/bin/env python3
"""Android and preview clock tabs share the same rounded-line icon set."""
import importlib.util
from pathlib import Path
import xml.etree.ElementTree as ET
from icon_assertions import assert_normalized

spec = importlib.util.spec_from_file_location('clock_icons', 'tools/generate_clock_tab_icons.py')
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)
assert list(module.ICONS) == ['alarm', 'world', 'timer', 'stopwatch']
assert len(set(tuple(rows) for rows in module.ICONS.values())) == 4
for path, expected in module.generate():
    assert_normalized(path, expected)
    root = ET.parse(path).getroot()
    if path.suffix == '.svg':
        assert root.get('viewBox') == '0 0 24 24'
        assert len(list(root)) > 0
    else:
        ns = '{http://schemas.android.com/apk/res/android}'
        assert root.get(ns + 'viewportWidth') == '24'
        assert len(root.findall('path')) > 0
print('Android and preview clock icons share four rounded-line symbols: OK')
