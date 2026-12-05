from pathlib import Path
s=Path('app/src/main/java/com/gt30pro/launcher/VoiceController.java').read_text()
for key in ('new android.widget.FrameLayout(a)', 'child.setTranslationX(', 'child.setTranslationY(', 'text.setPivotY(text.getHeight())', 'text.animate().scaleY(1f)', 'text.animate().scaleY(0f)', 'animator.setStartDelay(220)', 'ValueAnimator.areAnimatorsEnabled()', 'text.animate().cancel()', 'IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS', 'if(restoreFocus)anchor.requestFocus()', 'yes.setEnabled(false);yes.setClickable(false)', 'yes.setEnabled(true);yes.setClickable(true)', 'VoiceReviewLayout.calculate', 'reviewTexts.put(panel,new WeakReference<>(text))'):
    assert key in s,key
for forbidden in ('new VoiceRobotView(', 'installRobot(', 'updateRobotExpression(', 'transcriptRobots'):
    assert forbidden not in s,forbidden
preview=Path('preview/index.html').read_text()
js=Path('preview/voice-preview.js').read_text()
assert 'voiceRobot' not in preview and 'voiceRobot' not in js
print('Android anchored controls, bottom-pivot text, cancellation, focus and no mascot wired')

# Left-to-right order is cancel, approve; cancel wins overlapping hits.
assert s.index('panel.addView(no,new android.widget.FrameLayout.LayoutParams(size,size))') < s.index('panel.addView(yes,new android.widget.FrameLayout.LayoutParams(size,size))')
assert 'voice_review_wave' not in s
assert 'if(no!=null)no.setTranslationZ(2f)' in s
assert preview.index('id="voiceCancel" type="button"') < preview.index('id="voiceApprove" type="button"')
assert 'voice-review-wave' not in preview
assert '#voiceCancel { position:relative; z-index:2; }' in preview

# Text opens in place while the green control stays on the voice button; spoken text replaces an empty label.
assert 'moveReviewWithText(text,true,animate)' in s
assert 'moveReviewWithText(text,false,animate)' in s
assert 'panel.animate().translationY(target)' in s
assert 'reviewLifts' not in s
assert 'setRevealAnchor' in s and 'setRevealProgress' in s
assert 't.setText(output?outputText:transcript)' in s and 'Berikan Perintah' not in s
assert 'attachTranscript(a,slot,button)' in s and 'adjustDialogVoiceSlot(text)' in s
assert "box.placeholder=''" in js and 'Berikan Perintah' not in js

track=Path('app/src/main/java/com/gt30pro/launcher/VoiceReviewTrackView.java').read_text()
assert 'VoiceReviewTrackGeometry.calculate' in track and 'VoiceToggleDrawable.drawTrack' in track
assert 'setClickable(false)' in track and 'IMPORTANT_FOR_ACCESSIBILITY_NO' in track
assert 'root.addView(track,new FrameLayout.LayoutParams(-1,-1))' in s
assert 'setUpdateListener(animation -> invalidateReviewTrack(panel))' in s
assert 'id="voiceReviewFrame"' in preview and 'frame.animate([frameFrom,frameTo],opt)' in js

assert 'panel.setTranslationY(0f)' in s
assert 'child.setTranslationY((ay-(child.getTop()+child.getHeight()/2f))*(1f-progress))' in s
assert "stageY=0;" in js
