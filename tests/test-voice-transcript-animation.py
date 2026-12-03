from pathlib import Path
s=Path('app/src/main/java/com/gt30pro/launcher/VoiceController.java').read_text()
for key in ('animateTranscript(t,show)', 'text.setPivotX(text.getWidth())','text.animate().scaleX(1f).alpha(1f)', 'text.animate().scaleX(0f).alpha(0f)', 'ValueAnimator.areAnimatorsEnabled()', 'Boolean.TRUE.equals(transcripts.get(text))', 'text.animate().cancel()', 'wasVisible ? currentScale : 0f'):
 assert key in s,key
print('Android: right-anchored transcript transitions, interruption and disabled-animation paths wired')

for key in ('reviewPanelStates.put(panel,show)', 'panel.animate().scaleY(1f).alpha(1f)', 'panel.animate().scaleY(.2f).alpha(0f)', 'wasVisible?scale:.2f', 'IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS', 'if(restoreFocus) anchor.requestFocus()', 'panel.isAttachedToWindow()'):
 assert key in s,key
print('Android: review panel reverse transition, interruptions, focus and reduced-motion paths wired')

for key in ('revealSharedTranscript(text)', 'text.setScaleX(waitForPanel?0f:1f)', 'text.animate().scaleX(1f).setStartDelay(0).setDuration(320)', 'p.height=layout.textHeight', 'text.setBackground(joinedSurface', 'textParams.rightMargin=-(size+2*pad)', 'setStartDelay("voice_dialog_transcript"'):
 assert key in s,key
print('Android: joined full-height surfaces and sequential transcript reveal wired')

shape=Path('app/src/main/java/com/gt30pro/launcher/VoiceInsetSurfaceDrawable.java').read_text()
for key in ('VoiceInsetSurfaceDrawable(', 'textOnRight,radius,true)', 'text.setLayerType(View.LAYER_TYPE_SOFTWARE,null)', 'joinedSurface(a,false,textOnRight', 'joinedSurface(a,false,false'):
 assert key in s,key
for key in ('if(textOnRight)shapeBounds.left-=extension;else shapeBounds.right+=extension', 'canvas.clipRect(bounds)', 'canvas.clipPath(shape)', 'RefinedSurfaceStyle.insetShadow(dark)', 'RefinedSurfaceStyle.insetLight(dark)', 'paint.setShadowLayer(blur,offset,offset', 'paint.setShadowLayer(blur,-offset,-offset'):
 assert key in shape,key
print('Android: enclosed recessed surface and theme-aware shadows wired')

for key in ('animator.setStartDelay(220)', 'text.animate().scaleX(0f).setStartDelay(0).setDuration(220)', 'panel.setBackgroundColor(android.graphics.Color.TRANSPARENT)'):
 assert key in s,key
print('Android: text retracts before controls collapse; voice controls sit within the field')
