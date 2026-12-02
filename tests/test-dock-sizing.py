#!/usr/bin/env python3
from pathlib import Path
r=Path(__file__).resolve().parents[1]
css=(r/'preview/super-app.css').read_text();outer=(r/'preview/index.html').read_text();voice=(r/'app/src/main/java/com/gt30pro/launcher/VoiceController.java').read_text();preview=(r/'preview/voice-preview.js').read_text()
assert 'left:calc(124px + 1mm)' in css
assert '--screen-corner-ratio:0.1188626' in css
assert 'height:var(--control-size); padding:0; border-radius:var(--control-radius)' in css
assert 'width:var(--control-size); height:var(--control-size)' in css
assert 'border-radius:var(--control-radius)' in css
assert 'width:76px; height:76px; border-radius:calc(76px * 0.1188626)' in outer and 'width:40px; height:40px' in outer
assert 'c instanceof SuperAppActivity || c instanceof AppDrawerActivity' in voice
assert 'SHARED_SCREEN_CORNER_RATIO=8.4f/70.66972f' in voice
assert '(largePage?SHARED_VOICE_SIZE_DP:56f)' in voice and '(largePage?18f:12f)' in voice
assert 's.width/screen.offsetWidth' in preview and '(s.right-f.right+f.width/2)/scale' in preview
print('Scoped native voice sizing, matched setting corners, 1 mm shift and zoom-aware preview layout wired')
