from pathlib import Path
root=Path('app/src/main/java/com/gt30pro/launcher')
superapp=(root/'SuperAppActivity.java').read_text(); voice=(root/'VoiceController.java').read_text(); service=(root/'VoiceService.java').read_text(); wave=(root/'VoiceWaveLogic.java').read_text(); clock=(root/'ClockActivity.java').read_text()
html=Path('preview/index.html').read_text(); js=Path('preview/voice-preview.js').read_text(); xml=Path('app/src/main/res/layout/item_app.xml').read_text()
assert 'VoiceController.floatingTranscriptVisibleLeft(root,fab)' in clock
# The dock, page switch and settings button are the shared page controls; the native
# pages intercept their navigation inside the WebView client.
shared=Path('preview/super-app.html').read_text(); sharedCss=Path('preview/super-app.css').read_text()
for token in ('class="shared-dock"','id="openSuperApp"','id="openAppDrawer"','id="openSettings"','class="page-switch"'):
 assert token in shared,token
assert '.shared-dock { position:fixed; left:var(--dock-bottom); bottom:var(--dock-bottom); display:flex; align-items:center; gap:var(--dock-gap);' in sharedCss
for token in ('/open-drawer','/open-super','/open-settings','LauncherSettingsActivity.class'):
 assert token in superapp,token
assert 'dock.setVisibility' not in voice and 'VoiceReviewLayout.calculate' in voice
assert "getElementById('superDock')" not in js
assert 'drawerParams.leftMargin=dp(8)' not in superapp and 'settingsParams.leftMargin=dp(8)' not in superapp
colors=(root/'VoiceFaceColors.java').read_text()
assert '0xFF64956D:0xFF355D40' in colors and '0xFFA85E62:0xFF803C40' in colors and 'VoiceButtonStyle.apply(yes,ui)' in voice
assert 'onRmsChanged(float rms)' in service and 'VoiceController.voiceLevel(rms)' in service and 'handler.postDelayed(resetRms,350)' in service
assert 'rms<=1.5f' in wave and 'return REST.clone()' in wave
assert 'getUserMedia({audio:true})' not in js and 'voice-review-wave' not in html
assert 'android:scaleType="fitXY"' in xml and 'setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER)' in (root/'ModuleGridSurface.java').read_text()
assert Path('ICON_GUIDELINES.md').exists()
print('Native/preview dock, voice levels, palette and square app-icon rules wired')

drawer=(root/'AppDrawerActivity.java').read_text(); assert 'android.provider.Settings.ACTION_SETTINGS' in drawer and 'ActivityNotFoundException' in drawer
