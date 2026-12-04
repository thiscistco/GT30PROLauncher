#!/usr/bin/env python3
"""Generate shared Android and preview color tokens; --check detects stale outputs."""
import argparse
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
THEME = ROOT / 'design/theme.json'
JAVA = ROOT / 'app/src/main/java/com/gt30pro/launcher/SharedThemeTokens.java'
CSS = ROOT / 'preview/theme-tokens.css'
KEYS = ('canvas', 'card', 'ink', 'muted', 'border', 'gradient_start', 'gradient_end',
        'raised_light', 'raised_shadow', 'inset_shadow', 'inset_light')

def outputs():
    data = json.loads(THEME.read_text(encoding='utf-8'))
    if set(data) != {'light', 'dark'}:
        raise ValueError('Theme must contain exactly light and dark')
    java = ['package com.gt30pro.launcher;', '', '/** Generated from design/theme.json; do not edit directly. */', 'final class SharedThemeTokens {', '    private SharedThemeTokens() {}']
    css = ['/* Generated from design/theme.json; do not edit directly. */', ':root {']
    for mode in ('light', 'dark'):
        if set(data[mode]) != set(KEYS):
            raise ValueError(f'{mode} must contain exactly {KEYS}')
        for key in KEYS:
            value = data[mode][key]
            if not isinstance(value, str) or not re.fullmatch(r'#[0-9A-Fa-f]{6}(?:[0-9A-Fa-f]{2})?', value):
                raise ValueError(f'Invalid ARGB color {mode}.{key}: {value!r}')
            raw = value[1:].upper()
            argb = 'FF' + raw if len(raw) == 6 else raw
            rgba = raw[2:] + raw[:2] if len(raw) == 8 else raw
            java.append(f'    static final int {mode.upper()}_{key.upper()}=0x{argb};')
            css.append(f'    --theme-{mode}-{key.replace("_", "-")}:#{rgba.lower()};')
    return {JAVA: '\n'.join(java + ['}', '']), CSS: '\n'.join(css + ['}', ''])}

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true')
    args = parser.parse_args()
    try:
        files = outputs()
        if args.check:
            stale = [str(path.relative_to(ROOT)) for path, value in files.items() if not path.exists() or path.read_text(encoding='utf-8') != value]
            if stale:
                print('Theme outputs stale: ' + ', '.join(stale) + '; run python3 tools/generate_theme.py', file=sys.stderr)
                return 1
        else:
            for path, value in files.items():
                path.parent.mkdir(parents=True, exist_ok=True)
                if not path.exists() or path.read_text(encoding='utf-8') != value:
                    path.write_text(value, encoding='utf-8')
    except (OSError, ValueError, json.JSONDecodeError) as error:
        print(f'Invalid shared theme: {error}', file=sys.stderr)
        return 1
    return 0

if __name__ == '__main__':
    sys.exit(main())
