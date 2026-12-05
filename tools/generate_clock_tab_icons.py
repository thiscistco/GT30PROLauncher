#!/usr/bin/env python3
"""Compatibility entry point for the shared rounded-line clock-tab icons.

Run from any directory with: python3 tools/generate_clock_tab_icons.py
"""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ICONS = {
    # Clear, distinct symbols, drawn on the same 13 by 13 dot grid as Calendar.
    'alarm': [
        '......#......', '.....###.....', '....#...#....', '...#.....#...',
        '...#.....#...', '...#.....#...', '...#.....#...', '..#.......#..',
        '.#.........#.', '.###########.', '.....#.#.....', '......#......',
        '.............',
    ],
    'world': [
        '....#####....', '..##..#..##..', '.#...#.#...#.', '.#...#.#...#.',
        '#...#...#...#', '#...#...#...#', '#############', '#...#...#...#',
        '#...#...#...#', '.#...#.#...#.', '.#...#.#...#.', '..##..#..##..',
        '....#####....',
    ],
    'timer': [
        '..#########..', '...#.....#...', '...#..#..#...', '....#.#.#....',
        '.....###.....', '......#......', '......#......', '.....#.#.....',
        '....#...#....', '...#..#..#...', '...#..#..#...', '..#########..',
        '.............',
    ],
    'stopwatch': [
        '.....###.....', '......#...##.', '....#####..#.', '..##.....##..',
        '..#.......#..', '.#....#....#.', '.#....#....#.', '.#....##...#.',
        '.#......#..#.', '..#.......#..', '..##.....##..', '....#####....',
        '.............',
    ],
}


def generate():
    import sys
    sys.path.insert(0, str(Path(__file__).resolve().parent))
    from line_icon_compat import outputs
    yield from outputs(*(f"ic_clock_{name}" for name in ICONS))


if __name__ == '__main__':
    import sys
    sys.path.insert(0, str(Path(__file__).resolve().parent))
    from line_icon_compat import write
    write(generate())
