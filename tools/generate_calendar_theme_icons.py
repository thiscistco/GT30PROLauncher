#!/usr/bin/env python3
"""Matching rounded-line calendar theme icons for Android and browser."""
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
ICONS = {
    'system': [
        '.............', '.###########.', '.#.........#.', '.#...###...#.',
        '.#..#...#..#.', '.#..#####..#.', '.#..#...#..#.', '.#..#...#..#.',
        '.#.........#.', '.###########.', '......#......', '...#######...', '.............',
    ],
    'light': [
        '......#......','..#...#...#..','...#.....#...','.....###.....',
        '....#...#....','...#.....#...','##.#.....#.##','...#.....#...',
        '....#...#....','.....###.....','...#.....#...','..#...#...#..','......#......',
    ],
    'dark': [
        '.....###.....','...##...##...','..#.......#..','.#.........#.',
        '.#.........#.','#...........#','#...........#','#...........#',
        '.#.........#.','.#.........#.','..#.......#..','...##...##...','.....###.....',
    ],
}
def generate():
    import sys
    sys.path.insert(0, str(Path(__file__).resolve().parent))
    from line_icon_compat import outputs
    yield from outputs(*(f"ic_calendar_theme_{name}" for name in ICONS))


if __name__ == '__main__':
    import sys
    sys.path.insert(0, str(Path(__file__).resolve().parent))
    from line_icon_compat import write
    write(generate())
