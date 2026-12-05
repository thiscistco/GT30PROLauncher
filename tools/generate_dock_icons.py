#!/usr/bin/env python3
"""Compatibility wrapper for the rounded-line dock icons."""
import sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parent))
from line_icon_compat import outputs, write

if __name__ == '__main__':
    write(outputs("ic_dock_star", "ic_dock_grid", "ic_dock_settings"))
