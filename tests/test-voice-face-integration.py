"""Command-only face, approval, privacy and lifecycle invariants (no Android device)."""
from pathlib import Path
r=Path(__file__).resolve().parents[1]
j=r/'app/src/main/java/com/gt30pro/launcher'
controller=(j/'VoiceController.java').read_text()
svc=(j/'VoiceService.java').read_text()
track=(j/'VoiceReviewTrackView.java').read_text()
assert not (j/'LocalChatActivity.java').exists()
assert not (j/'LocalChatRuntime.java').exists()
assert not (j/'ModelDownload.java').exists()
assert 'LocalChat' not in controller and 'LocalChat' not in svc
assert 'VoiceCommands.TYPING' not in controller and 'VoiceCommands.TYPING' not in svc
assert 'ACTION_EDIT' not in svc and 'ACTION_DISCARD_INPUT' not in svc
assert 'deliverLiteral' not in svc and 'openLocalChat' not in svc
assert 'review.approvedText()' in svc and 'VoiceController.reviewValid(this)' in svc
assert 'VoiceController.showCommandOutput' in svc and 'VoiceOutputPreferences.enabled(this)' in svc
assert 'VoiceReviewFaceGeometry.expandInput' in track and 'ValueAnimator.areAnimatorsEnabled()' in track
assert 'postDelayed(idleTick,10000)' in track and 'postDelayed(idleTick,8200)' in track
assert 'idleAnimator==null && (expression==' in track and 'blinkAfterYawn()' in track
assert 'track.setTouchActive(true)' in controller and 'track.setTouchActive(false)' in controller
assert 'VoiceController.userSpeaking(true)' in svc and 'VoiceController.noteVoiceInteraction()' in svc
assert 'track.currentMouth()' in controller and 'VoiceMouthPlacement placement=currentMouth()' in track
assert 'field.setPadding(textInset,textInset,textInset,textInset)' in controller and 'view.setClipToOutline(true)' in controller
assert 'track.setInputPreview(inputInMouth)' in controller and 'mouthPreview.setText(inputInMouth?transcript:' not in controller
assert 'preview.setText(inputInMouth?shown:' in controller
assert 'VoiceController.showReplyTranscript(answer)' in svc and 'transcriptReply=reply' in controller
assert 'VoiceFaceColors.inputText()' in controller and 'VoiceFaceColors.reply' in controller
assert 'VoiceReviewLayout.calculate(root.getWidth(),usableHeight' in controller
assert 'drawWaveTrack' in track and 'drawWaveFrame' in track and 'setInputPitch(pitch)' in controller
assert 'capturePitch(b,session)' in svc and 'pitchTracker.accept(pcm,analyze)' in svc
assert 'epoch!=pitchEpoch' in svc and 'Arrays.fill(pcm,(byte)0)' in svc and 'pitchWorker.shutdown()' in svc
assert 'canvas.drawText(greeting' not in track and 'replies.speak(greeting' in svc
assert 'onWindowVisibilityChanged' in track and 'removeCallbacks(speechTick)' in track
assert 'installOutsideCancel(a,a.getWindow())' in controller and 'installOutsideCancel(activity,value.getWindow())' in controller
assert 'visibleVoicePanel(owner,window)' in controller and 'panel.getWindowToken()' in controller
assert 'if(outputOwner.get()==owner)finishOutput(owner);else stop(owner)' in controller
print('Command-only face, input approval, privacy and lifecycle integration invariants OK (device not exercised)')
