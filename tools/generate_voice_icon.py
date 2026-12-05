#!/usr/bin/env python3
"""Compatibility wrappers for the rounded-line voice icons.

The original waveform geometry constants remain available to tests and tools;
the rendered launcher icon now follows the shared rounded-line design.
"""
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
BARS = [(1,5,7),(3.5,2,10),(6,0,12),(8.5,2,10),(11,5,7)]
RADIUS = .36


def points():
    return [(x+.5,y+.5) for x,start,end in BARS for y in range(start,end+1)]


def _output(resource):
    import sys
    sys.path.insert(0, str(Path(__file__).resolve().parent))
    from line_icon_compat import paths
    return tuple((path, path.read_text(encoding='utf-8')) for path in paths(resource))


def generate():
    return _output('ic_voice_command')[0]


def generate_svg():
    return _output('ic_voice_command')[1]


def generate_mic():
    return _output('ic_voice_mic')[0]


if __name__ == '__main__':
    import sys
    sys.path.insert(0, str(Path(__file__).resolve().parent))
    from line_icon_compat import write
    write(outputs for outputs in (_output('ic_voice_command')[0],
                                  _output('ic_voice_command')[1],
                                  _output('ic_voice_mic')[0]))
