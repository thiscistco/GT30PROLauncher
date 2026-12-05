#!/usr/bin/env python3
"""Icon generation, action wiring and status updates (static; not an Android UI test)."""
from pathlib import Path
import importlib.util
import xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
spec=importlib.util.spec_from_file_location('voice_icon',root/'tools/generate_voice_icon.py')
generator=importlib.util.module_from_spec(spec); spec.loader.exec_module(generator)
path,expected=generator.generate()
assert path.read_text(encoding='utf8')==expected
svg,svg_expected=generator.generate_svg()
assert svg.read_text(encoding='utf8')==svg_expected
assert len(generator.BARS)==5 and generator.RADIUS==.36
bars=generator.BARS
assert [bar[0] for bar in bars]==[1,3.5,6,8.5,11]
assert [end-start+1 for _,start,end in bars]==[3,9,13,9,3]
assert all(start+end==12 for _,start,end in bars)
icon=ET.parse(path).getroot()
ns='{http://schemas.android.com/apk/res/android}'
assert icon.get(ns+'viewportWidth')=='13' and icon.get(ns+'viewportHeight')=='13'
assert icon.find('path').get(ns+'pathData').count('a.36,.36')==2*len(generator.points())
svgroot=ET.parse(svg).getroot()
assert svgroot.get('viewBox')=='0 0 13 13'
circles=list(svgroot)
assert len(circles)==37
assert [(float(c.get('cx')),float(c.get('cy'))) for c in circles]==generator.points()
assert all(float(c.get('r'))==.36 for c in circles)
rounded=ET.parse(root/'preview/assets/voice-rounded.svg').getroot()
assert rounded.get('viewBox')=='0 0 13 13'
assert [(float(c.get('cx')),float(c.get('cy'))) for c in list(rounded)]==generator.points()
rounded_path,rounded_expected=generator.generate_rounded_svg()
assert rounded_path.read_text(encoding='utf8')==rounded_expected
assert '<img class="voice-shared-icon" src="assets/voice-command.svg?v=4"' in (root/'preview/index.html').read_text()
java=root/'app/src/main/java/com/gt30pro/launcher'
ctl=(java/'VoiceController.java').read_text(); service=(java/'VoiceService.java').read_text()
assert 'b.setImageDrawable(new VoiceWaveDrawable(a))' in ctl
assert ctl.count('setImageResource(R.drawable.ic_voice_review_eye)')==2
wave=(java/'VoiceWaveDrawable.java').read_text()
assert 'ValueAnimator.areAnimatorsEnabled()' in wave
assert 'VoiceWaveLogic.heights' in wave and 'canvas.drawCircle' in wave and 'canvas.drawRoundRect' in wave
assert 'public void onRmsChanged(float rms)' in service
assert 'VoiceController.voiceLevel(rms)' in service
assert 'handler.postDelayed(resetRms,350)' in service
assert 'VoiceController.resetWave()' in service and 'resetWave();' in ctl
assert 'c instanceof BottomSwipeActivity' in ctl
assert 'b.setOnClickListener(v -> { if(VoiceService.mode' in ctl
assert 'mode==VoiceCommands.COMMAND' in ctl and 'VoiceCommands.TYPING' not in ctl
assert 'setContentDescription(label+state+' in ctl and 'WeakHashMap<ImageButton,Integer>' in ctl
assert service.count('VoiceController.refreshButtons()')>=2
assert 'R.drawable.ic_voice_mic' in service
mic,mic_expected=generator.generate_mic(); assert mic.read_text(encoding='utf8')==mic_expected
assert ET.parse(mic).getroot().get(ns+'viewportWidth')=='13'
home=(java/'MainActivity.java').read_text()
assert 'VoiceController.button(this,0xFFB7CBD6)' not in home
assert 'voice_fab' in ctl and 'VoiceController.attachFloatingButton(this)' in (java/'BottomSwipeActivity.java').read_text()
assert 'VoiceController.button' not in (java/'AppUi.java').read_text()
assert 'VoiceController.button' not in (java/'CalendarActivity.java').read_text()
assert 'VoiceController.attachFloatingButton(this)' in (java/'BottomSwipeActivity.java').read_text()
assert 'Gravity.BOTTOM|android.view.Gravity.RIGHT' in ctl and 'voice_fab' in ctl and 'c instanceof BottomSwipeActivity' in ctl
assert 'margin+Math.round(10f*cssPixel)' in ctl and 'p.rightMargin=right; p.bottomMargin=bottom' in ctl
assert 'PageSwitchGeometry.voiceRight' in ctl and 'PageSwitchGeometry.voiceBottom' in ctl
print('Previous dot-matrix/rounded waveform voice icons and action wiring restored: OK')
