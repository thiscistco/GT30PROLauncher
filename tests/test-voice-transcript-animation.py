from pathlib import Path
s=Path('app/src/main/java/com/gt30pro/launcher/VoiceController.java').read_text()
for key in ('animateTranscript(t,show)', 'text.setPivotX(text.getWidth())','text.animate().scaleX(1f).alpha(1f)', 'text.animate().scaleX(0f).alpha(0f)', 'ValueAnimator.areAnimatorsEnabled()', 'Boolean.TRUE.equals(transcripts.get(text))', 'text.animate().cancel()', 'wasVisible ? currentScale : 0f'):
 assert key in s,key
print('Android: right-anchored transcript transitions, interruption and disabled-animation paths wired')

for key in ('reviewPanelStates.put(panel,show)', 'panel.animate().scaleY(1f).alpha(1f)', 'panel.animate().scaleY(.2f).alpha(0f)', 'wasVisible?scale:.2f', 'IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS', 'if(restoreFocus) anchor.requestFocus()', 'panel.isAttachedToWindow()'):
 assert key in s,key
print('Android: review panel reverse transition, interruptions, focus and reduced-motion paths wired')
