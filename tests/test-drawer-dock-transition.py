#!/usr/bin/env python3
from pathlib import Path
import xml.etree.ElementTree as ET
r=Path(__file__).resolve().parents[1]; base=r/'app/src/main/java/com/gt30pro/launcher'; ns='{http://schemas.android.com/apk/res/android}'
drawer=(base/'AppDrawerActivity.java').read_text(); superapp=(base/'SuperAppActivity.java').read_text(); transition=(base/'PageTransition.java').read_text(); voice=(base/'VoiceController.java').read_text(); bottom=(base/'BottomSwipeActivity.java').read_text(); farm=(base/'FarmEditorActivity.java').read_text()
for token in ('header.removeViewAt(1)','R.drawable.ic_dock_grid','header.addView(searchBox','setCompoundDrawablesRelative','R.drawable.ic_sort_alpha','drawer_voice_dock','switchButton("Super App",false','switchButton("App Drawer",true','R.drawable.ic_dock_settings','button.setSelected(selected)','VoiceController.floatingTranscriptVisibleLeft(root,fab)','grid.setClipToPadding(false)','dp(90)','setPage(false,true)','sharedDrawer.loadUrl(SHARED_DRAWER_URL+switchHash(animate))'):
 assert token in drawer,token
assert 'setPage(!drawerMode,true)' in superapp and 'setPage(!drawerMode,true)' in drawer
assert '/open-settings' in superapp and '/open-settings' in drawer
assert 'overridePendingTransition(0,0)' in transition and 'R.anim.drawer_enter' not in transition
assert 'ValueAnimator.areAnimatorsEnabled()' in drawer and 'ValueAnimator.areAnimatorsEnabled()' in superapp
assert 'FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP' in transition
assert 'PageTransition.openDrawer(a)' in voice and '((AppDrawerActivity)a).openSuper()' in voice
assert 'protected boolean supportsVoice() { return true; }' in bottom and 'if(!supportsVoice()) return false;' in bottom
assert 'supportsVoice(){return false;}' in farm and 'VoiceController.stop(this)' in farm
for name in ('drawer_enter','super_exit','super_enter','drawer_exit'):
 e=ET.parse(r/'app/src/main/res/anim'/f'{name}.xml').getroot();assert e.get(ns+'duration')=='220';assert e.find('alpha') is not None and e.find('translate') is not None
print('Native drawer header, dock, paired transitions, reduced motion and game voice exclusion OK')
