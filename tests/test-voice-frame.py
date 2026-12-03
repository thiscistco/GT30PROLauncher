#!/usr/bin/env python3
from pathlib import Path
r=Path(__file__).resolve().parents[1]; j=r/'app/src/main/java/com/gt30pro/launcher'
voice=(j/'VoiceController.java').read_text(); overlay=(j/'VoiceOverlayService.java').read_text(); css=(r/'preview/index.html').read_text()
assert 'voice_underlay' not in voice and 'VoiceReviewPanel' not in voice
assert 'underlay' not in overlay and 'windows.addView(button,buttonParams)' in overlay
assert 'VoiceButtonStyle.apply(b,ui)' in voice and 'VoiceButtonStyle.apply(no,ui)' in voice and 'VoiceButtonStyle.apply(yes,ui)' in voice
assert 'VoiceButtonStyle.apply(button,ui)' in overlay
assert 'panel.addView(yes,new LinearLayout.LayoutParams(size,size))' in voice
assert 'LinearLayout.LayoutParams bottom=new LinearLayout.LayoutParams(size,size)' in voice
assert '.screen :is(#appVoiceFab,#voiceCancel)::before { content:none; }' in css
print('Raised voice and cross without recessed underlay in launcher and overlay')
