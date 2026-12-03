#!/usr/bin/env python3
"""Overlay manifest wiring and security/lifecycle regression checks (not device tests)."""
from pathlib import Path
import xml.etree.ElementTree as ET
R=Path(__file__).resolve().parent.parent
java=R/'app/src/main/java/com/gt30pro/launcher'
manifest=ET.parse(R/'app/src/main/AndroidManifest.xml').getroot()
a='{http://schemas.android.com/apk/res/android}'
permissions={x.get(a+'name') for x in manifest.findall('uses-permission')}
assert {'android.permission.SYSTEM_ALERT_WINDOW','android.permission.FOREGROUND_SERVICE_SPECIAL_USE'}<=permissions
app=manifest.find('application')
overlay=next(x for x in app.findall('service') if x.get(a+'name')=='.VoiceOverlayService')
assert overlay.get(a+'exported')=='false' and overlay.get(a+'foregroundServiceType')=='specialUse'
assert overlay.find('property').get(a+'name')=='android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE'
activity=next(x for x in app.findall('activity') if x.get(a+'name')=='.VoiceOverlayActivity')
assert activity.get(a+'exported')=='false' and activity.get(a+'theme')=='@style/VoiceOverlayTheme'
service=(java/'VoiceOverlayService.java').read_text()
controller=(java/'VoiceController.java').read_text()
voice=(java/'VoiceService.java').read_text()
settings=(java/'LauncherSettingsActivity.java').read_text()
review=(java/'VoiceOverlayActivity.java').read_text()
for text in ['Settings.canDrawOverlays(this)','notificationsAllowed(this)','START_NOT_STICKY','ACTION_SCREEN_OFF','ACTION_USER_PRESENT','isDeviceLocked()','VoiceOverlayActivity.cancelActive()','SharedAppearance.iconScale(this)','VoicePositionStore.write(this,current)','VoiceMoveGesture','activityStarted()','activityStopped()']:
    assert text in service,text
assert 'frameParams' not in service and 'VoiceFrameGeometry' not in service
assert 'underlay' not in service and 'windows.addView(button,buttonParams)' in service
assert 'RECORD_AUDIO' in service and 'SpeechRecognizer' not in service and 'startForegroundService(' not in service
assert 'ACTION_MANAGE_OVERLAY_PERMISSION' in settings and 'POST_NOTIFICATIONS' in settings
assert 'reviewValid(this)' in voice and voice.index('reviewValid(this)') < voice.index('startForeground(ID,listening()')
assert 'private static float voiceScale(Context c) { return SharedAppearance.iconScale(c); }' in controller
assert 'postDelayed(() -> {if(!a.isFinishing() && VoiceService.mode==VoiceCommands.OFF)a.finish();},560)' in review
assert 'holdWasReleased()' in controller and 'hasWindowFocus()' in review and 'resumeAuthorizedStart()' in review
assert 'onPause()' in (java/'BottomSwipeActivity.java').read_text()
print('Overlay manifest, opt-in, safety and lifecycle wiring OK (device validation still required)')
