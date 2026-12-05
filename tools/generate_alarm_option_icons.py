#!/usr/bin/env python3
"""Generate matching rounded-line alarm sound, vibration and trash icons."""
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
ICONS = {
    'sound': [
        '.............', '.......#.....', '......##..#..', '.....#.#...#.',
        '.#####.#.#..#', '.#.....#..#.#', '.#.....#..#.#', '.#.....#..#.#',
        '.#####.#.#..#', '.....#.#...#.', '......##..#..', '.......#.....',
        '.............',
    ],
    'delete': [
        '.....###.....', '....#...#....', '..#########..', '.............',
        '...#.....#...', '...#.#.#.#...', '...#.#.#.#...', '...#.#.#.#...',
        '...#.#.#.#...', '...#.....#...', '...#.....#...', '....#####....',
        '.............',
    ],
    'vibrate': [
        '.............', '....#####....', '....#...#....', '..#.#...#.#..',
        '.#..#...#..#.', '.#..#...#..#.', '.#..#...#..#.', '.#..#...#..#.',
        '.#..#...#..#.', '..#.#...#.#..', '....#...#....', '....#####....',
        '.............',
    ],
}
def generate():
    import sys
    sys.path.insert(0, str(Path(__file__).resolve().parent))
    from line_icon_compat import outputs
    yield from outputs("ic_alarm_sound", "ic_alarm_delete", "ic_alarm_vibrate")


if __name__=='__main__':
    import sys
    sys.path.insert(0, str(Path(__file__).resolve().parent))
    from line_icon_compat import write
    write(generate())
