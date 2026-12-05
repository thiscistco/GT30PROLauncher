#!/usr/bin/env python3
from pathlib import Path
r=Path(__file__).resolve().parents[1]; j=r/'app/src/main/java/com/gt30pro/launcher'
voice=(j/'VoiceController.java').read_text(); overlay=(j/'VoiceOverlayService.java').read_text(); css=(r/'preview/index.html').read_text()
assert 'voice_underlay' not in voice and 'VoiceReviewPanel' not in voice
assert 'underlay' not in overlay and 'windows.addView(button,buttonParams)' in overlay
assert 'VoiceButtonStyle.applyVoice(b,ui)' in voice and 'VoiceButtonStyle.apply(no,ui)' in voice and 'VoiceButtonStyle.apply(yes,ui)' in voice
assert 'VoiceButtonStyle.applyVoice(button,ui)' in overlay
assert 'panel.addView(no,new android.widget.FrameLayout.LayoutParams(size,size))' in voice
assert 'panel.addView(yes,new android.widget.FrameLayout.LayoutParams(size,size))' in voice
assert '.screen #appVoiceFab::before' in css
assert (j/'VoiceToggleDrawable.java').is_file()
print('Toggle-style voice track and raised cross in launcher and overlay')
