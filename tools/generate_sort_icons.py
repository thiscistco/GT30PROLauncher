#!/usr/bin/env python3
"""Generate the alphabet and outline (non-filled) favorite sort icons."""
from pathlib import Path
import sys
root=Path(__file__).resolve().parents[1]
patterns={
'alpha':['.............','......#......','.....#.#.....','....#...#....','...#.....#...','..#.......#..','..#.......#..','..#########..','..#.......#..','..#.......#..','..#.......#..','..#.......#..','.............'],
'favorite':['.............','..###...###..','.#...#.#...#.','#.....#.....#','#...........#','#...........#','.#.........#.','..#.......#..','...#.....#...','....#...#....','.....#.#.....','......#......','.............']}
for name,rows in patterns.items():
 if len(sys.argv)>1 and name not in sys.argv[1:]: continue
 assert len(rows)==13 and all(len(r)==13 for r in rows)
 dots=[(x+.5,y+.5,.36) for y,row in enumerate(rows) for x,c in enumerate(row) if c=='#']
 svg='<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 13 13" fill="#ffffff">\n'+''.join(f'  <circle cx="{x:g}" cy="{y:g}" r="{r:g}" />\n' for x,y,r in dots)+'</svg>\n'
 path=' '.join(f'M{x-r:g},{y:g} a{r:g},{r:g} 0 1,0 {2*r:g},0 a{r:g},{r:g} 0 1,0 {-2*r:g},0 z' for x,y,r in dots)
 xml=f'<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="13" android:viewportHeight="13">\n    <path android:fillColor="#FFFFFF" android:pathData="{path}" />\n</vector>\n'
 (root/'preview/assets'/f'sort-{name}.svg').write_text(svg);(root/'app/src/main/res/drawable'/f'ic_sort_{name}.xml').write_text(xml)
