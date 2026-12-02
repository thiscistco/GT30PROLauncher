#!/usr/bin/env python3
from pathlib import Path
r=Path(__file__).resolve().parents[1]
css=(r/'preview/super-app.css').read_text();outer=(r/'preview/index.html').read_text();voice=(r/'app/src/main/java/com/gt30pro/launcher/VoiceController.java').read_text();preview=(r/'preview/voice-preview.js').read_text()
assert 'left:calc(116px + 1mm)' in css
assert 'height:48px; padding:4px; border-radius:14px' in css
assert 'height:48px; display:flex; align-items:center; justify-content:center; border-radius:14px' in css
assert 'width:12mm; height:12mm' in outer and 'width:6mm; height:6mm' in outer
assert 'a instanceof SuperAppActivity || a instanceof AppDrawerActivity' in voice
assert '(largePage?68f:56f)' in voice and '(largePage?14f:12f)' in voice
assert 's.width/screen.offsetWidth' in preview and '(s.right-f.right+f.width/2)/scale' in preview
print('Scoped native voice sizing, matched setting corners, 1 mm shift and zoom-aware preview layout wired')
