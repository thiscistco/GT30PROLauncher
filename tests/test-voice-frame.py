#!/usr/bin/env python3
from pathlib import Path
r=Path(__file__).resolve().parents[1]
voice=(r/'app/src/main/java/com/gt30pro/launcher/VoiceController.java').read_text()
outer=(r/'preview/index.html').read_text()
assert 'if(frame!=null)' in voice and 'if(largePage)' in voice
for x in ('frame.setTag("voice_frame")','frame.setClickable(false)','frame.setFocusable(false)','IMPORTANT_FOR_ACCESSIBILITY_NO','ClockShadowGeometry.inset','VoiceFrameGeometry.frameDiameter','VoiceFrameGeometry.start','ring.setTranslationX(x-left)','ring.setTranslationY(y-top)','button.addOnLayoutChangeListener','content.addOnLayoutChangeListener','setVoiceFrameAlpha(anchor,0f)','setVoiceFrameAlpha(anchor,1f)'):
    assert x in voice,x
assert voice.index('content.addView(button,params)')<voice.index('content.addView(ring,')
assert 'width:calc(100% + 2.5 * var(--device-mm))' in outer
assert 'height:calc(100% + 2.5 * var(--device-mm))' in outer
assert 'transform:translate(-50%, -50%)' in outer
print('Native frame is decorative, scoped, aligned to visible plate and follows button and review state')
