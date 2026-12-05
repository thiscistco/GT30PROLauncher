#!/usr/bin/env python3
from icon_assertions import assert_normalized
"""Ensure generated white module icons are up to date and share one line style."""
import importlib.util
from pathlib import Path

spec = importlib.util.spec_from_file_location('module_icons', Path('tools/generate_module_icons.py'))
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)
assert list(module.ICONS) == ['farm', 'clock', 'timetable', 'settings', 'notes', 'calendar']
assert module.ICONS['clock'] != module.ICONS['calendar']
for path, expected in module.generate():
    assert_normalized(path,expected)
print('Generated Super App rounded-line icons are reproducible: OK')
