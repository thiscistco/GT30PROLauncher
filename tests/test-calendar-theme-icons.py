#!/usr/bin/env python3
from icon_assertions import assert_normalized
"""Calendar icons stay reproducible, consistent across Android and preview."""
import importlib.util
from pathlib import Path
root = Path(__file__).resolve().parents[1]
spec = importlib.util.spec_from_file_location('icons', root / 'tools/generate_calendar_theme_icons.py')
mod = importlib.util.module_from_spec(spec)
spec.loader.exec_module(mod)
for path, expected in mod.generate():
    assert_normalized(path,expected)
java = (root / 'app/src/main/java/com/gt30pro/launcher/WeatherIcons.java').read_text()
for name, symbol in [('light', 'SUN')]:
    expected = ','.join('"' + row + '"' for row in mod.ICONS[name])
    assert f'String[] {symbol} = {{{expected}}}' in java
assert sum(row.count('#') for row in mod.ICONS['dark']) >= 32
assert all(row == row[::-1] for row in mod.ICONS['dark'])
assert mod.ICONS['dark'] == mod.ICONS['dark'][::-1]
print('Calendar theme dot icons: reproducible, Android/preview parity and Doto style: OK')
