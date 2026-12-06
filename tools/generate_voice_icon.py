#!/usr/bin/env python3
"""Generate the gear-styled voice waveform for Android and preview.

Five symmetric bars keep the waveform silhouette; the rounded-line stroke
(viewport 24, 1.8 unit stroke, round caps) matches the settings gear icon.
"""
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
BARS=(4,8,12,16,20)
HALF=(1.96,5.88,8.5,5.88,1.96)

def path():
    return ' '.join(f'M{x},{12-half:.2f}v{2*half:.2f}' for x,half in zip(BARS,HALF))

def generate():
    vector=('<vector xmlns:android="http://schemas.android.com/apk/res/android"\n    android:width="24dp" android:height="24dp"\n    android:viewportWidth="24" android:viewportHeight="24">\n'
            f'    <path android:fillColor="#00000000" android:strokeColor="#FFFFFFFF" android:strokeWidth="1.8" android:strokeLineCap="round" android:strokeLineJoin="round" android:pathData="{path()}" />\n</vector>\n')
    return ROOT/'app/src/main/res/drawable/ic_voice_rounded.xml',vector

def generate_svg():
    svg=('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="#ffffff" '
         'stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">\n'
         f'  <path d="{path()}"/>\n</svg>\n')
    return ROOT/'preview/assets/voice-wave.svg',svg

def generate_mic():
    rows=['.............','....#####....','...#.....#...','...#.....#...','...#.....#...','...#.....#...','...#.....#...','....#####....','.#.........#.','..#.......#..','...#######...','......#......','....#####....']
    assert len(rows)==13 and all(len(row)==13 for row in rows)
    pts=[(x+.5,y+.5) for y,row in enumerate(rows) for x,c in enumerate(row) if c=='#']
    RADIUS=.36
    path=' '.join(f'M{x-RADIUS:g},{y:g} a.36,.36 0 1,0 .72,0 a.36,.36 0 1,0 -.72,0 z' for x,y in pts)
    vector=('<vector xmlns:android="http://schemas.android.com/apk/res/android"\n    android:width="24dp" android:height="24dp"\n    android:viewportWidth="13" android:viewportHeight="13">\n'
            f'    <path android:fillColor="#FFFFFF" android:pathData="{path}" />\n</vector>\n')
    return ROOT/'app/src/main/res/drawable/ic_voice_mic.xml',vector

if __name__=='__main__':
    for path,content in (generate(),generate_svg(),generate_mic()): path.write_text(content,encoding='utf8')
