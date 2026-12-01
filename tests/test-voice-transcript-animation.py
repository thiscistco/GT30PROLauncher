from pathlib import Path
s=Path('app/src/main/java/com/gt30pro/launcher/VoiceController.java').read_text()
for key in ('animateTranscript(t,show)', 'text.setPivotX(text.getWidth())','text.animate().scaleX(1f).alpha(1f)', 'text.animate().scaleX(0f).alpha(0f)', 'ValueAnimator.areAnimatorsEnabled()', 'Boolean.TRUE.equals(transcripts.get(text))', 'text.animate().cancel()', 'wasVisible ? currentScale : 0f'):
 assert key in s,key
print('Android: right-anchored transcript transitions, interruption and disabled-animation paths wired')
