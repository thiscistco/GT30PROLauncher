from pathlib import Path
r=Path(__file__).resolve().parents[1]
v=(r/'app/src/main/java/com/gt30pro/launcher/VoiceRobotView.java').read_text()
c=(r/'app/src/main/java/com/gt30pro/launcher/VoiceController.java').read_text()
for key in ('ValueAnimator.areAnimatorsEnabled()', 'canvas.translate(', 'VoiceRobotMotion.lift(', 'R.drawable.voice_robot_thinking', 'setImageResource(expression)', 'void stopMotion()', 'shadow.setShadowLayer('):
    assert key in v,key
for key in ('new VoiceRobotView(', '((VoiceRobotView)robot).syncMotion(g.below)', '((VoiceRobotView)robot).stopMotion()', '((VoiceRobotView)robot).setExpression(resource)'):
    assert key in c,key
assert 'setRotationY(' not in v and 'setRotationX(' not in v and 'setRotation(' not in v
print('Android mascot float without sway, blink, shadow, disabled animations and cleanup wired')
