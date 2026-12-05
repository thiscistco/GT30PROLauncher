"""Review controls use matching centered eyes without changing their actions."""
from pathlib import Path
import xml.etree.ElementTree as ET
r=Path(__file__).resolve().parents[1]
ns='{http://schemas.android.com/apk/res/android}'
v=ET.parse(r/'app/src/main/res/drawable/ic_voice_review_eye.xml').getroot()
assert v.get(ns+'viewportWidth')=='24' and v.get(ns+'viewportHeight')=='24'
assert v.find('path').get(ns+'pathData')=='M3.5,12 a8.5,8.5 0 1,0 17,0 a8.5,8.5 0 1,0 -17,0 z'
svg=ET.parse(r/'preview/assets/voice-review-eye.svg').getroot()
assert svg.get('viewBox')=='0 0 24 24' and len(svg)==1
assert svg[0].tag.endswith('circle') and (svg[0].get('cx'),svg[0].get('cy'),svg[0].get('r'))==('12','12','8.5')
controller=(r/'app/src/main/java/com/gt30pro/launcher/VoiceController.java').read_text()
assert controller.count('setImageResource(R.drawable.ic_voice_review_eye)')==2
assert 'no.setContentDescription("Batalkan dan selesaikan suara")' in controller
assert 'yes.setContentDescription("Setujui dan selesaikan suara")' in controller
assert 'else stop(a)' in controller and 'else approve(a)' in controller and 'finishOutput(a)' in controller
colors=(r/'app/src/main/java/com/gt30pro/launcher/VoiceFaceColors.java').read_text()
assert all(c in colors for c in ('0xFF803C40','0xFF355D40','0xFFA85E62','0xFF64956D'))
assert 'VoiceFaceColors.input' in controller and 'VoiceFaceColors.reply' in controller
preview=(r/'preview/index.html').read_text()
assert 'assets/voice-review-eye.svg' in preview and 'aria-label="Batalkan dan selesaikan suara"' in preview and 'aria-label="Setujui dan selesaikan suara"' in preview
print('Matching centered eye artwork, distinct action colors, labels and original actions OK')

track=(r/'app/src/main/java/com/gt30pro/launcher/VoiceReviewTrackView.java').read_text()
assert 'VoiceReviewFaceGeometry.calculate' in track and 'VoiceMouthGroupGeometry.calculate' in track and 'text.getScaleY()' in track
assert 'setClickable(false)' in track and 'IMPORTANT_FOR_ACCESSIBILITY_NO' in track
assert 'id="voiceReviewMouth"' in preview and 'id="voiceMouthEditor"' not in preview
js=(r/'preview/voice-preview.js').read_text()
assert 'face.animate(' in js and 'mouthGap=size*.08' in js and 'mouthRise=2.5*unit' in js
assert 'var bodyLeft=frameLeft,bodyTop=eyeTop,bodyWidth=frameRight-frameLeft,bodyHeight=eyeFrameBottom-eyeTop' in js
assert 'VoiceReviewFaceGeometry.reserve(size,screenMargin,gap,frameInset)' in controller
face=(r/'app/src/main/java/com/gt30pro/launcher/VoiceReviewFaceGeometry.java').read_text()
assert 'int bodyLeft=layout.frameLeft,bodyTop=eyeBottom;' in controller and 'static float mouthBottom' in face
assert 'text.setBackground(null)' in controller and 'int bodyLeft=layout.frameLeft,bodyTop=eyeBottom;' in controller
assert 'margin,textWidth,ft,0,down,stacked' in (r/'app/src/main/java/com/gt30pro/launcher/VoiceReviewLayout.java').read_text()
assert 'voiceMouthInputPreview' not in preview and 'voiceMouthInputPreview' not in js

assert 'voice-mouth-inner' in preview and 'VoiceToggleDrawable.drawTrack(canvas,outer' in track
assert 'voice-mouth-tongue' not in preview and 'mouthTongue' not in track
assert 'voice-mouth-inner::after' not in preview and '0xFFF6E8E8' not in track
assert 'id="voice-mouth-smile"' in preview and 'id="voice-mouth-frown"' in preview
assert track.count('VoiceToggleDrawable.drawCurvedTrack(canvas,')==2
assert 'VoiceToggleDrawable.drawTrack(canvas,inner' in track

eye=(r/'app/src/main/java/com/gt30pro/launcher/VoiceReviewEyeButton.java').read_text()
assert 'ValueAnimator.areAnimatorsEnabled()' in eye and 'onDetachedFromWindow' in eye
assert 'removeCallbacks(nextBlink)' in eye and 'canvas.scale(mirrorExpression?-x:x,eyeScaleY*y' in eye
assert 'setExpression(visible,false)' in track and 'setExpression(visible,true)' in track
assert 'scale:-1 1' in preview
assert 'setIdleBlinkEnabled(show && animate)' in controller
assert 'prefers-reduced-motion: no-preference' in preview and 'voice-eye-blink' in preview

assert 'density*.4f,dark,null,0xFF000000' in track
assert preview.count('background:#000000;box-shadow:inset')==2

# The reference uses a rising center for happy eyes and a falling center for sad eyes.
for name,curve in [('happy','C5,7 19,7 21,16'),('sad','C5,18 19,18 21,9')]:
    android=ET.parse(r/('app/src/main/res/drawable/ic_voice_eye_'+name+'.xml')).getroot().find('path').get(ns+'pathData')
    browser=ET.parse(r/('preview/assets/voice-eye-'+name+'.svg')).getroot()[0].get('d')
    assert android==browser and curve in browser

for name in ('confused','wonder','fear','laugh','guilt'):
    android=ET.parse(r/('app/src/main/res/drawable/ic_voice_eye_'+name+'.xml')).getroot().find('path').get(ns+'pathData')
    browser=ET.parse(r/('preview/assets/voice-eye-'+name+'.svg')).getroot()[0].get('d')
    assert android==browser

# Broad, rounded curved frames, with identical normalized Android and browser geometry.
drawable=(r/'app/src/main/java/com/gt30pro/launcher/VoiceToggleDrawable.java').read_text()
assert 'origin+direction*h*.18f' in drawable and 'origin+direction*h*.75f' in drawable
smile=preview.split('id="voice-mouth-smile"')[1].split('</clipPath>')[0]
frown=preview.split('id="voice-mouth-frown"')[1].split('</clipPath>')[0]
assert 'C.37 .18 .63 .18 .86 0' in smile and 'C.65 1 .35 1 .10 .75' in smile
assert 'C.37 .82 .63 .82 .86 1' in frown and 'C.65 0 .35 0 .10 .25' in frown
assert "VoiceMouthPose.forCharacter('o')" not in track # expression frames use idle dimensions

# Confused eyes are an open spiral stroke, not a filled blob.
spiral_android=ET.parse(r/'app/src/main/res/drawable/ic_voice_eye_confused.xml').getroot().find('path')
spiral_svg=ET.parse(r/'preview/assets/voice-eye-confused.svg').getroot()[0]
assert spiral_svg.get('fill')=='none' and spiral_svg.get('stroke')=='white' and spiral_svg.get('stroke-width')=='1.8'
assert spiral_android.get(ns+'strokeWidth')=='1.8' and spiral_android.get(ns+'strokeLineCap')=='round'
assert track.count('VoiceToggleDrawable.drawZigzagTrack(canvas,')==2
assert 'id="voice-mouth-zigzag"' in preview and 'data-curve="zigzag"' in preview
assert 'float[] upper={.125f,.10f,.25f,.18f' in drawable and 'float[] lower={1f,.70f,.875f,.90f' in drawable
assert 'L.125 .10 .25 .18 .375 .05' in preview and 'L1 .70 .875 .90 .75 .82' in preview

# All vertices of the native zigzag match the normalized preview polygon.
import re
upper=re.search(r'float\[\] upper=\{([^}]+)\}',drawable).group(1)
lower=re.search(r'float\[\] lower=\{([^}]+)\}',drawable).group(1)
native=[float(x.rstrip('f')) for x in (upper+','+lower).split(',')]
clip=preview.split('id="voice-mouth-zigzag"')[1].split('</clipPath>')[0]
path=re.search(r'<path d="([^"]+)"',clip).group(1)
coordinates=[float(x) for x in re.findall(r'[-+]?(?:\d*\.\d+|\d+)',path)]
assert coordinates[:2]==[0,.30] and coordinates[2:]==native
