#!/usr/bin/env python3
"""Generate matching rounded-line weather refresh controls for Android and preview."""
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
ROWS = [
    '....######...', '..##.....##..', '.##.......##.', '.#.........##',
    '#........####', '#............', '#............', '#...........#',
    '####........#', '##.........#.', '.##.......##.', '..##.....##..',
    '...######....',
]
def generate():
    import sys
    sys.path.insert(0, str(Path(__file__).resolve().parent))
    from line_icon_compat import outputs
    yield from outputs("ic_weather_refresh")
if __name__=='__main__':
    import sys
    sys.path.insert(0, str(Path(__file__).resolve().parent))
    from line_icon_compat import write
    write(generate())
