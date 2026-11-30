from pathlib import Path
j=Path('app/src/main/java/com/gt30pro/launcher')
c=(j/'VoiceController.java').read_text(); s=(j/'VoiceService.java').read_text(); g=(j/'VoiceCommands.java').read_text(); cal=(j/'CalendarActivity.java').read_text()
for part in ('COMBINED=3','"ketik","type","input","masukkan"','static int resolve','hasWord(lower,candidate)'): assert part in g,part
for part in ('VoiceCommands.COMBINED','ViewConfiguration.getLongPressTimeout()', 'MotionEvent.ACTION_CANCEL','b.performClick()', 'readyForHold(a)','finishHold(a)','heldOwner.get()==activity', 'showFinalTranscript()', 'foregroundUnlocked(a)','transcript.length()>200','setAccessibilityLiveRegion', 'button.getHeight()-text.getHeight()', 'a instanceof FarmEditorActivity'): assert part in c,part
for part in ('ACTION_FINISH', 'recognizer.stopListening()', 'handler.postDelayed(finishTimeout,3000)', 'if(finishing) { stopSelf(); return; }','EXTRA_PARTIAL_RESULTS,true','onPartialResults', 'VoiceController.showTranscript(matches.get(0))','VoiceCommands.resolve(mode,spoken)', 'VoiceController.showFinalTranscript()', 'replies.isBusy()'): assert part in s,part
assert 'VoiceController.addDialogVoiceRow(this,form)' in cal
print('Voice combined grammar, hold lifecycle, transcript privacy and calendar dialog wiring OK')
