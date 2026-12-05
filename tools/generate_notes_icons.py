#!/usr/bin/env python3
"""Compatibility wrapper for the rounded-line notes icons."""
import sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parent))
from line_icon_compat import outputs, write

NAMES = ('home', 'search', 'star', 'heart', 'table', 'bold', 'italic',
         'underline', 'bullet', 'numbered', 'notes', 'archive', 'trash',
         'list', 'grid', 'staggered', 'tag', 'checklist', 'done', 'backup',
         'pin', 'unpin', 'restore', 'color')

if __name__ == '__main__':
    write(outputs(*(f"ic_notes_{name}" for name in NAMES)))
