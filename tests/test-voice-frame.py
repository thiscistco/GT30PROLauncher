#!/usr/bin/env python3
from pathlib import Path
r=Path(__file__).resolve().parents[1]; j=r/'app/src/main/java/com/gt30pro/launcher'
voice=(j/'VoiceController.java').read_text(); overlay=(j/'VoiceOverlayService.java').read_text(); css=(r/'preview/index.html').read_text()
assert 'voice_underlay' not in voice and 'VoiceReviewPanel' not in voice
assert 'underlay' not in overlay and 'windows.addView(button,buttonParams)' in overlay
assert 'soft(b,shared.control,false,SHARED_VOICE_SIZE_DP' in voice and 'ui.soft(no,ui.control,false,corner)' in voice
assert 'soft(button,ui.control,false,38f*SharedAppearance.iconScale(this))' in overlay
assert 'panel.addView(yes,new LinearLayout.LayoutParams(size,size))' in voice
assert 'LinearLayout.LayoutParams bottom=new LinearLayout.LayoutParams(size,size)' in voice
assert '.screen :is(#appVoiceFab,#voiceCancel)::before { content:none; }' in css
print('Raised voice and cross without recessed underlay in launcher and overlay')
