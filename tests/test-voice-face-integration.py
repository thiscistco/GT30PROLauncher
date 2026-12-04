"""Integration invariants that do not require an Android device."""
from pathlib import Path
r=Path(__file__).resolve().parents[1]
j=r/'app/src/main/java/com/gt30pro/launcher'
controller=(j/'VoiceController.java').read_text()
chat=(j/'LocalChatActivity.java').read_text()
svc=(j/'VoiceService.java').read_text()
track=(j/'VoiceReviewTrackView.java').read_text()
assert 'showFace(text)' in chat and 'VoiceController.showOutput(this,text' in chat
assert 'VoiceOutputPreferences.enabled(LocalChatActivity.this)' in chat
assert 'prepareFaceInput()' in chat and 'submitFromFace(String text)' in chat
assert 'if(job!=null){job.cancel();job=null;pending=null;' in chat
assert 'onPause(){speechGeneration++;if(replies!=null)replies.cancel()' in chat
assert 'speechHandler.removeCallbacksAndMessages(null)' in chat and 'if(job!=null)job.cancel();if(replies!=null)replies.close()' in chat
assert 'manualChatEditing && outputOwner.get()==a)approveChatEditor(a)' in controller
assert 'manualEditor.get()' in controller and 'VoiceReviewBuffer.LIMIT' in controller
assert 'editor.setJustificationMode(android.text.Layout.JUSTIFICATION_MODE_INTER_WORD)' in controller
assert 'editor.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY)' in controller
assert 'editor.setGravity(android.view.Gravity.TOP|android.view.Gravity.START)' in controller
assert 'targetSnapshot.contentEquals(target.getText())' in controller
assert 'reviewHadUnsupportedTarget' in controller and 'TYPE_TEXT_VARIATION_PASSWORD' in controller
assert 'VoiceService.ACTION_EDIT' in controller and 'SOFT_INPUT_ADJUST_RESIZE' in controller
assert 'VoiceMouthHitGeometry.below' in controller and 'cancelInput(a,editor)' in controller
assert 'voice_cancel_mouth_edit' in controller and 'KEYCODE_ESCAPE' in controller
assert 'installOutsideCancel(a,a.getWindow())' in controller and 'installOutsideCancel(activity,value.getWindow())' in controller
assert 'visibleVoicePanel(owner,window)' in controller and 'panel.getWindowToken()' in controller
assert 'if(outputOwner.get()==owner)finishOutput(owner);else stop(owner)' in controller
assert 'review.clear();if(triggerReview!=null)' in svc and 'ACTION_DISCARD_INPUT' in svc
assert 'manualEditing || discardingInput' in controller
assert 'ACTION_EDIT.equals(intent.getAction())' in svc and 'generation++;handler.removeCallbacksAndMessages(null)' in svc
assert 'review.replaceManual(edited)' in svc and 'VoiceController.reviewValid(this)' in svc
assert 'VoiceReviewFaceGeometry.expandInput' in track and 'ValueAnimator.areAnimatorsEnabled()' in track
assert 'postDelayed(idleTick,10000)' in track and 'postDelayed(idleTick,8200)' in track
assert 'idleAnimator==null && (expression==' in track and 'blinkAfterYawn()' in track
assert 'track.setTouchActive(true)' in controller and 'track.setTouchActive(false)' in controller
assert 'VoiceController.userSpeaking(true)' in svc and 'VoiceController.noteVoiceInteraction()' in svc
assert 'track.currentMouth()' in controller and 'VoiceMouthPlacement placement=currentMouth()' in track
assert 'field.setPadding(textInset,textInset,textInset,textInset)' in controller and 'view.setClipToOutline(true)' in controller
assert 'track.setInputPreview(inputInMouth)' in controller and 'mouthPreview.setText(inputInMouth?transcript:' not in controller # preview is kept separate from editor
assert 'preview.setText(inputInMouth?transcript:' in controller
assert 'VoiceController.showReplyTranscript(answer)' in svc and 'transcriptReply=reply' in controller
assert 'VoiceFaceColors.inputText()' in controller and 'VoiceFaceColors.reply' in controller
assert 'VoiceReviewViewport.height(usableHeight,rp[1],visible.bottom)' in controller
assert 'localChatVoiceReview' in svc and 'finishLocalChatVoice(this,chat)' in svc
assert 'submitFromVoice' in chat and 'Input suara' in chat and 'Tulis di panel' in chat
assert 'drawWaveTrack' in track and 'drawWaveFrame' in track and 'setInputPitch(pitch)' in controller
assert 'capturePitch(b,session)' in svc and 'pitchTracker.accept(pcm,analyze)' in svc
assert 'epoch!=pitchEpoch' in svc and 'Arrays.fill(pcm,(byte)0)' in svc and 'pitchWorker.shutdown()' in svc
assert 'canvas.drawText(greeting' not in track and 'replies.speak(greeting' in svc
assert 'onWindowVisibilityChanged' in track and 'removeCallbacks(speechTick)' in track
assert 'showCommandOutput' in svc and 'VoiceOutputPreferences.enabled(this)' in svc
print('Face/chat routing, input approval, privacy and lifecycle integration invariants OK (device not exercised)')
