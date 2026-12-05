#!/usr/bin/env python3
"""Compatibility wrapper for the rounded-line sort icons."""
import sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parent))
from line_icon_compat import outputs, write
import sys

names = [n for n in ('alpha', 'favorite') if len(sys.argv) == 1 or n in sys.argv[1:]]
if __name__ == '__main__':
    write(outputs(*(f"ic_sort_{name}" for name in names)))
