from pathlib import Path
j=Path('app/src/main/java/com/gt30pro/launcher')
c=(j/'VoiceController.java').read_text(); s=(j/'VoiceService.java').read_text(); g=(j/'VoiceCommands.java').read_text(); cal=(j/'CalendarActivity.java').read_text(); buf=(j/'VoiceReviewBuffer.java').read_text()
for part in ('COMBINED=3','"ketik","type","input","masukkan"','static int resolve','hasWord(lower,candidate)'): assert part in g,part
for part in ('VoiceCommands.COMBINED','ViewConfiguration.getLongPressTimeout()', 'MotionEvent.ACTION_CANCEL','b.performClick()', 'readyForHold(a)','finishHold(a)','reviewValid(', 'ACTION_APPROVE','R.drawable.ic_voice_review_save','R.drawable.ic_voice_review_cancel','VoicePanelGeometry.left','berikan perintah','setAccessibilityLiveRegion','c instanceof BottomSwipeActivity'): assert part in c,part
for part in ('ACTION_FINISH', 'ACTION_APPROVE','recognizer.stopListening()', 'handler.postDelayed(finishTimeout,3000)','review.partial(matches.get(0))','review.finish(matches.get(0))', 'if(reviewApproving) { approveReview(); return; }','VoiceController.reviewValid(this)','review.approvedText()', 'review.overflowed()', 'if(handle(phrase)) return;', 'EXTRA_PARTIAL_RESULTS,true'): assert part in s,part
assert s.index('if(reviewApproving) { approveReview(); return; }') < s.index('if(matches!=null && !matches.isEmpty() && handle(matches.get(0)))')
assert 'partial=""' in buf and 'LIMIT=1500' in buf
assert 'VoiceController.addDialogVoiceRow(this,form)' in cal and 'VoiceController.cancelReviewForDialog(this,dialog)' in cal
assert cal.index('formRow(form,"Nama acara",title)') < cal.index('VoiceController.addDialogVoiceRow(this,form)')
print('Voice approval gate, held release, cancellation, privacy and dialog wiring OK')
