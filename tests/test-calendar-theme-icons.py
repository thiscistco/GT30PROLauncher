#!/usr/bin/env python3
"""Calendar theme icons stay reproducible and consistent across platforms."""
import importlib.util
from pathlib import Path
from icon_assertions import assert_normalized

root = Path(__file__).resolve().parents[1]
spec = importlib.util.spec_from_file_location('icons', root / 'tools/generate_calendar_theme_icons.py')
mod = importlib.util.module_from_spec(spec)
spec.loader.exec_module(mod)
for path, expected in mod.generate():
    assert_normalized(path, expected)
print('Calendar theme rounded-line icons: reproducible, Android/preview parity: OK')
