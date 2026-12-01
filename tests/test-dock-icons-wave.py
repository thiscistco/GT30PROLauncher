from pathlib import Path
root=Path('app/src/main/java/com/gt30pro/launcher')
superapp=(root/'SuperAppActivity.java').read_text(); voice=(root/'VoiceController.java').read_text(); service=(root/'VoiceService.java').read_text(); wave=(root/'VoiceWaveLogic.java').read_text(); clock=(root/'ClockActivity.java').read_text()
html=Path('preview/index.html').read_text(); js=Path('preview/voice-preview.js').read_text(); xml=Path('app/src/main/res/layout/item_app.xml').read_text()
assert 'VoiceController.floatingTranscriptVisibleLeft(root,fab)' in clock and 'VoiceController.floatingTranscriptVisibleLeft(root,fab)' in superapp
for token in ('super_voice_dock','R.drawable.ic_notes_star','R.drawable.ic_dock_grid','R.drawable.ic_dock_settings','PageTransition.openDrawer(this)','LauncherSettingsActivity.class','setHorizontalScrollBarEnabled(false)'):
 assert token in superapp,token
assert 'dock.setVisibility' not in voice and 'bp[1]-rp[1]+button.getHeight()-text.getHeight()' in voice
assert "getElementById('superDock')" not in js
assert 'ui.soft(row,ui.control,false)' not in superapp and 'drawerParams.leftMargin=dp(8)' in superapp and 'settingsParams.leftMargin=dp(8)' in superapp
assert '0xFF9BCDA8:0xFF466D51' in voice and '0xFFE7A5A5:0xFF9A5151' in voice and 'ui.soft(yes,ui.control,false,36)' in voice
assert 'onRmsChanged(float rms)' in service and 'VoiceController.voiceLevel(rms)' in service and 'handler.postDelayed(resetRms,350)' in service
assert 'rms<=1.5f' in wave and 'return REST.clone()' in wave
assert 'getUserMedia({audio:true})' in js and 'getFloatTimeDomainData' in js and 'getTracks()' in js and 't.stop()' in js
assert 'animation:voice-wave-demo' not in html.split('.voice-review-wave i{',1)[1].split('}',1)[0]
assert 'ImageView.ScaleType.FIT_XY' in superapp and 'android:scaleType="fitXY"' in xml
assert Path('ICON_GUIDELINES.md').exists()
print('Native/preview dock, voice levels, palette and square app-icon rules wired')

drawer=(root/'AppDrawerActivity.java').read_text(); assert 'android.provider.Settings.ACTION_SETTINGS' in drawer and 'ActivityNotFoundException' in drawer
