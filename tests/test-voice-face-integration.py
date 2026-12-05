"""Command-only face, approval, privacy and lifecycle invariants (no Android device)."""
from pathlib import Path
r=Path(__file__).resolve().parents[1]
j=r/'app/src/main/java/com/gt30pro/launcher'
controller=(j/'VoiceController.java').read_text()
svc=(j/'VoiceService.java').read_text()
track=(j/'VoiceReviewTrackView.java').read_text()
preview=(r/'preview/index.html').read_text()
js=(r/'preview/voice-preview.js').read_text()
assert not (j/'LocalChatActivity.java').exists()
assert not (j/'LocalChatRuntime.java').exists()
assert not (j/'ModelDownload.java').exists()
assert 'LocalChat' not in controller and 'LocalChat' not in svc
assert 'VoiceCommands.TYPING' not in controller and 'VoiceCommands.TYPING' not in svc
assert 'ACTION_EDIT' not in svc and 'ACTION_DISCARD_INPUT' not in svc
assert 'deliverLiteral' not in svc and 'openLocalChat' not in svc
assert 'review.approvedText()' in svc and 'VoiceController.reviewValid(this)' in svc
assert 'VoiceController.showCommandOutput' in svc and 'VoiceOutputPreferences.enabled(this)' in svc
assert 'static float mouthWidth(float size)' in (j/'VoiceReviewFaceGeometry.java').read_text() and 'ValueAnimator.areAnimatorsEnabled()' in track
assert 'expandInput' not in track and 'expand(' not in track
assert 'postDelayed(idleTick,10000)' in track and 'postDelayed(idleTick,8200)' in track
assert 'idleAnimator==null && (expression==' in track and 'blinkAfterYawn()' in track
assert 'track.setTouchActive(true)' in controller and 'track.setTouchActive(false)' in controller
assert 'VoiceController.userSpeaking(true)' in svc and 'VoiceController.noteVoiceInteraction()' in svc
assert 'track.syncMouthPosition()' in controller and 'VoiceMouthPlacement placement=currentMouth()' in track
assert 'mouthPreview' not in controller and 'mouthPreviews' not in controller
assert 'voice_mouth_input_preview' not in controller and 'track.setInputPreview' not in track
face=(r/'app/src/main/java/com/gt30pro/launcher/VoiceReviewFaceGeometry.java').read_text()
assert 'int bodyLeft=layout.frameLeft,bodyTop=eyeBottom;' in controller and 'static float mouthBottom' in face
assert 'mouthZone' not in track and 'new RectF(r.left,r.top,r.right,r.bottom)' in track and 'calculateAtFrameBottom' in track
assert 'text.setBackground(null)' in controller and 'ui.soft(t,ui.control,false,12)' not in controller
assert 'int bodyLeft=layout.frameLeft,bodyTop=eyeBottom;' in controller and 'int bodyWidth=1,bodyHeight=1;' in controller
assert 'float frameMargin=getWidth()*(5f/70.66972f)' in track
assert 'currentTextMouth' not in track, 'removed text-mouth placement must not be drawn'
assert '0xFF22262B:0xFFD3D7DF,false' in track
layout=(j/'VoiceReviewLayout.java').read_text()
assert 'int yl=clamp(Math.round(x+(anchorSize-size)/2f),0,Math.max(0,w-size))' in layout
assert 'int nl=Math.max(0,w-size-yl)' in layout
assert 'var yesLeft=Math.max(0,Math.min(Math.max(0,w-size),x+(anchorSize-size)/2))' in js
assert 'var noLeft=Math.max(0,w-size-yesLeft)' in js
assert 'id="voiceReviewTextMouth"' in preview and 'id="voiceReviewNeck"' in preview
assert 'mouthRise=2.5*unit' in js and 'var mouthBottom=eyeFrameBottom-mouthRise' in js
assert 'var bodyLeft=frameLeft,bodyTop=eyeTop,bodyWidth=frameRight-frameLeft,bodyHeight=eyeFrameBottom-eyeTop' in js
assert 'textMouth.hidden=true' in js and "box.style.height='1px'" in js
assert 'VoiceController.showReplyTranscript(answer)' in svc and 'transcriptReply=reply' in controller
assert not (j/'VoiceTriggerSession.java').exists() and not (j/'VoiceTriggerReview.java').exists() and not (j/'VoiceTriggerPreferences.java').exists()
assert 'VoiceTrigger' not in controller and 'VoiceTrigger' not in svc
assert 'VoiceFaceColors.reply' in controller and 'setTextColor(android.graphics.Color.TRANSPARENT)' in controller
assert 'VoiceReviewLayout.calculate(root.getWidth(),usableHeight' in controller
assert 'drawWaveTrack' in track and 'forActiveTracks(t -> t.setInputPitch(pitch))' in controller
assert 'capturePitch(b,session)' in svc and 'pitchTracker.accept(pcm,analyze)' in svc
assert 'epoch!=pitchEpoch' in svc and 'Arrays.fill(pcm,(byte)0)' in svc and 'pitchWorker.shutdown()' in svc
assert 'canvas.drawText(greeting' not in track and 'replies.speak(greeting' in svc
assert 'onWindowVisibilityChanged' in track and 'removeCallbacks(speechTick)' in track
assert 'installOutsideCancel(a,a.getWindow())' in controller and 'installOutsideCancel(activity,value.getWindow())' in controller
assert 'visibleVoicePanel(owner,window)' in controller and 'panel.getWindowToken()' in controller
assert 'if(outputOwner.get()==owner)finishOutput(owner);else stop(owner)' in controller
print('Trigger-free command-only face, no text area above the eye frame, approval, privacy and lifecycle invariants OK (device not exercised)')
