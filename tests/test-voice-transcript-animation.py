from pathlib import Path
s=Path('app/src/main/java/com/gt30pro/launcher/VoiceController.java').read_text()
for key in ('panel.setOrientation(LinearLayout.HORIZONTAL)', 'child.setTranslationX(', 'child.setTranslationY(', 'text.setPivotY(text.getHeight())', 'text.animate().scaleY(1f)', 'text.animate().scaleY(0f)', 'animator.setStartDelay(220)', 'ValueAnimator.areAnimatorsEnabled()', 'text.animate().cancel()', 'IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS', 'if(restoreFocus)anchor.requestFocus()', 'yes.setEnabled(false);yes.setClickable(false)', 'yes.setEnabled(true);yes.setClickable(true)', 'VoiceReviewLayout.calculate', 'reviewTexts.put(panel,new WeakReference<>(text))'):
    assert key in s,key
for forbidden in ('new VoiceRobotView(', 'installRobot(', 'updateRobotExpression(', 'transcriptRobots'):
    assert forbidden not in s,forbidden
preview=Path('preview/index.html').read_text()
js=Path('preview/voice-preview.js').read_text()
assert 'voiceRobot' not in preview and 'voiceRobot' not in js
print('Android horizontal controls, bottom-pivot text, cancellation, focus and no mascot wired')
