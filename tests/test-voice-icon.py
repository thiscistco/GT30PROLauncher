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
assert len(generator.BARS)==5 and generator.BARS==(4,8,12,16,20)
assert generator.HALF==(1.96,5.88,8.5,5.88,1.96)
icon=ET.parse(path).getroot()
ns='{http://schemas.android.com/apk/res/android}'
assert icon.get(ns+'viewportWidth')=='24' and icon.get(ns+'viewportHeight')=='24'
wave_path=icon.find('path')
assert wave_path.get(ns+'strokeWidth')=='1.8' and wave_path.get(ns+'strokeLineCap')=='round' and wave_path.get(ns+'strokeLineJoin')=='round'
assert wave_path.get(ns+'strokeColor')=='#FFFFFFFF'
assert wave_path.get(ns+'pathData').count('M')==5
svgroot=ET.parse(svg).getroot()
assert svgroot.get('viewBox')=='0 0 24 24'
assert svgroot.get('stroke-width')=='1.8' and svgroot.get('stroke-linecap')=='round' and svgroot.get('stroke-linejoin')=='round'
svg_children=list(svgroot)
assert len(svg_children)==1 and svg_children[0].get('d').count('M')==5
assert 'assets/voice-wave.svg?v=1' in (root/'preview/index.html').read_text()
assert 'voice-command' not in (root/'preview/index.html').read_text()
assert not list((root/'app/src/main/res/drawable').glob('ic_voice_command.xml')), 'ic_voice_command.xml should be deleted'
assert not (root/'preview/assets/voice-command.svg').exists()
assert not (root/'preview/assets/voice-rounded.svg').exists()
java=root/'app/src/main/java/com/gt30pro/launcher'
ctl=(java/'VoiceController.java').read_text(); service=(java/'VoiceService.java').read_text()
assert 'b.setImageDrawable(new VoiceWaveDrawable(a))' in ctl
assert ctl.count('setImageResource(R.drawable.ic_voice_review_eye)')==2
wave=(java/'VoiceWaveDrawable.java').read_text()
assert 'ValueAnimator.areAnimatorsEnabled()' in wave
assert 'void setLevel(float rms,int phase)' in wave
assert 'canvas.drawLine' in wave and 'Paint.Style.STROKE' in wave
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
print('Gear-styled voice waveform icons and action wiring: OK')
