#!/usr/bin/env python3
from pathlib import Path
r=Path(__file__).resolve().parents[1]
css=(r/'preview/super-app.css').read_text();outer=(r/'preview/index.html').read_text();voice=(r/'app/src/main/java/com/gt30pro/launcher/VoiceController.java').read_text();preview=(r/'preview/voice-preview.js').read_text()
assert 'left:var(--dock-bottom); bottom:var(--dock-bottom)' in css
assert '--dock-gap:calc(8px + 1mm)' in css
assert 'gap:var(--dock-gap)' in css
assert '--switch-recessed:' in css and '5px 6px 10px' in css
assert '--screen-corner-ratio' not in css
assert '--control-size:15mm' in css
assert 'height:calc(var(--control-size) * var(--button-scale)); padding:0 6mm; border-radius:3.75mm' in css
assert 'height:var(--control-size); padding:0; border-radius:calc(var(--control-size) / 2)' in css
assert 'width:calc(var(--control-size) - 2 * var(--switch-inset-size)); height:calc(var(--control-size) - 2 * var(--switch-inset-size)); border-radius:50%' in css
assert 'background:#e4936a' in css
assert 'transform:translateX(var(--control-size))' in css
assert '@keyframes to-super { from {transform:translateX(var(--control-size))} to {transform:translateX(0)} }' in css
assert '@keyframes to-drawer { from {transform:translateX(0)} to {transform:translateX(var(--control-size))} }' in css
assert '--switch-track:' in css and '--switch-rim:' in css
assert 'width:var(--control-size); height:var(--control-size)' in css
assert 'justify-content:center; border-radius:50%' in css
assert 'width:calc(76px * var(--voice-scale,1)); height:calc(76px * var(--voice-scale,1)); border:0; border-radius:50%' in outer and 'width:calc(40px * var(--voice-scale, 1))' in outer
assert 'c instanceof BottomSwipeActivity' in voice
assert 'SHARED_SCREEN_CORNER_RATIO' not in voice
assert 'shared.soft(b,shared.control,false,SHARED_VOICE_SIZE_DP*voiceScale(b.getContext())/2f)' in voice
assert 'wave.setBackgroundColor(android.graphics.Color.TRANSPARENT)' in voice
assert 'boolean sharedFloating=sharedPage(anchor.getContext())' in voice
assert "sharedOpen?'Berikan Perintah'" in preview
assert 'float corner=sharedPage(a)?(size/density)/2f:36f;' in voice
assert 'ui.soft(t,ui.control,false,12)' in voice
assert '(largePage?SHARED_VOICE_SIZE_DP*voiceScale(a):56f)' in voice and 'SharedAppearance.iconScale(c)' in voice
assert 's.width/screen.offsetWidth' in preview and '(f.left-s.left)/scale' in preview
print('Grouped aligned dock, stronger scoped shadows and zoom-aware preview layout wired')
