from pathlib import Path
root=Path(__file__).resolve().parents[1]
j=root/'app/src/main/java/com/gt30pro/launcher'
style=(j/'VoiceButtonStyle.java').read_text(); drawable=(j/'VoiceToggleDrawable.java').read_text()
controller=(j/'VoiceController.java').read_text();overlay=(j/'VoiceOverlayService.java').read_text()
for key in ('VoiceToggleDrawable','voiceIconInset','state_pressed','state_focused'):
    assert key in style,key
for key in ('drawRoundRect(track','drawCircle(cx,cy,knob','setShadowLayer','canvas.clipPath(shape)','centered raised voice plate','float frameInset=Math.min(3f*density,side*.08f)'):
    assert key in drawable,key
assert 'applyVoice(b,ui)' in controller and 'voice_review_wave' not in controller
assert 'applyVoice(button,ui)' in overlay
assert 'voiceIconInset(side)' in controller and 'voiceIconInset(size)' in overlay
assert 'setOnClickListener(v -> launch(false))' in overlay
print('Decorative circular switch-style voice frame, overlay and action wiring OK')
