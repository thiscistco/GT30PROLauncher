from pathlib import Path
root=Path('app/src/main/java/com/gt30pro/launcher')
ctl=(root/'VoiceController.java').read_text();store=(root/'VoicePositionStore.java').read_text()
home=(root/'MainActivity.java').read_text();bottom=(root/'BottomSwipeActivity.java').read_text();back=(root/'SwipeBackActivity.java').read_text()
for token in ('installMoveGesture(a,content,button)', 'VoiceMoveGesture gesture=', 'VoiceEdgePosition.nearest(', 'VoicePositionStore.write(a,current[0])', 'button.postDelayed(tick,doubleMs+1)', 'gesture.cancel()', 'getDoubleTapTimeout()', 'HOLD_START', 'DRAG_START', 'ACTION_POINTER_DOWN', 'AccessibilityAction', 'positionAtEdge(a,content,existing,saved)', 'VoiceReviewLayout.calculate', 'animateFloatingReview'):
    assert token in ctl,token
assert 'putString(EDGE,position.edge.name()).putFloat(FRACTION,position.fraction)' in store
assert '!hitsVoiceControl(event)' in home and '!hitsVoiceControl(event)' in bottom and '!hitsVoiceControl(event)' in back
assert 'onViewDetachedFromWindow(View v) { cancelMove.run(); }' in ctl
print('Native movement wiring, persisted edges, navigation exclusion and accessibility actions present')
