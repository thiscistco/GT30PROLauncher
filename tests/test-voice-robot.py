from pathlib import Path
r=Path(__file__).resolve().parents[1]
controller=(r/'app/src/main/java/com/gt30pro/launcher/VoiceController.java').read_text()
layout=(r/'app/src/main/java/com/gt30pro/launcher/VoiceRobotLayout.java').read_text()
preview=(r/'preview/voice-preview.js').read_text()
assert 'installRobot(text)' in controller and 'root.getOverlay().add(robot)' in controller
assert 'setRobotVisible(text,VoiceService.mode==VoiceCommands.COMBINED)' in controller
assert 'setRobotVisible(text,false)' in controller and 'VoiceRobotLayout.calculate(' in controller
assert 'belowSpace>above' in layout and 'targetWidth' in layout and 'root.getOverlay().remove(robot)' in controller
assert 'robotWrap.hidden=false' in preview and 'robotWrap.hidden=true' in preview
assert (r/'preview/assets/voice-robot.png').read_bytes()==(r/'app/src/main/res/drawable-nodpi/voice_robot.png').read_bytes()
print('Robot visibility, overlay geometry and cleanup, and matching preview/native assets wired')
