from pathlib import Path
j=Path('app/src/main/java/com/gt30pro/launcher')
c=(j/'VoiceController.java').read_text(); s=(j/'VoiceService.java').read_text(); g=(j/'VoiceCommands.java').read_text(); cal=(j/'CalendarActivity.java').read_text(); buf=(j/'VoiceReviewBuffer.java').read_text()
for part in ('COMBINED=3','static int resolve','hasWord(lower,"yo")'): assert part in g,part
assert 'TYPING' not in g and '"ketik","type","input","masukkan"' not in g
for part in ('VoiceCommands.COMBINED','ViewConfiguration.getLongPressTimeout()', 'MotionEvent.ACTION_CANCEL','b.performClick()', 'readyForHold(a)','finishHold(a)','reviewValid(', 'ACTION_APPROVE','R.drawable.ic_voice_review_eye','VoicePanelGeometry.left','setAccessibilityLiveRegion','c instanceof BottomSwipeActivity'): assert part in c,part
for part in ('ACTION_FINISH', 'ACTION_APPROVE','recognizer.stopListening()', 'handler.postDelayed(finishTimeout,3000)','review.partial(matches.get(0))','review.finish(finalSegment)', 'if(reviewApproving) { approveReview(); return; }','VoiceController.reviewValid(this)','review.approvedText()', 'review.overflowed()', 'if(handle(phrase)) return;', 'EXTRA_PARTIAL_RESULTS,true'): assert part in s,part
assert s.index('if(reviewApproving) { approveReview(); return; }') < s.index('if(matches!=null && !matches.isEmpty() && handle(matches.get(0)))')
assert 'partial=""' in buf and 'LIMIT=1500' in buf
assert 'VoiceController.addDialogVoiceRow(this,form)' in cal and 'VoiceController.cancelReviewForDialog(this,dialog)' in cal
assert cal.index('formRow(form,"Nama acara",title)') < cal.index('VoiceController.addDialogVoiceRow(this,form)')
print('Command-only approval gate, held release, cancellation, privacy and dialog wiring OK')
