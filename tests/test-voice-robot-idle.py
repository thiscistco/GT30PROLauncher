from pathlib import Path
r=Path(__file__).resolve().parents[1]
v=(r/'app/src/main/java/com/gt30pro/launcher/VoiceRobotView.java').read_text()
c=(r/'app/src/main/java/com/gt30pro/launcher/VoiceController.java').read_text()
for key in ('ValueAnimator.areAnimatorsEnabled()', 'setRotationY(', 'setRotationX(', 'setTranslationY(', 'R.drawable.voice_robot_thinking', 'setImageResource(expression)', 'void stopMotion()', 'shadow.setShadowLayer('):
    assert key in v,key
for key in ('new VoiceRobotView(', '((VoiceRobotView)robot).syncMotion()', '((VoiceRobotView)robot).stopMotion()', '((VoiceRobotView)robot).setExpression(resource)'):
    assert key in c,key
print('Android robot perspective idle, blink, disabled animations, expression restore and cleanup wired')
