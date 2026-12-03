"""Review controls use matching centered eyes without changing their actions."""
from pathlib import Path
import xml.etree.ElementTree as ET
r=Path(__file__).resolve().parents[1]
ns='{http://schemas.android.com/apk/res/android}'
v=ET.parse(r/'app/src/main/res/drawable/ic_voice_review_eye.xml').getroot()
assert v.get(ns+'viewportWidth')=='24' and v.get(ns+'viewportHeight')=='24'
assert v.find('path').get(ns+'pathData')=='M7,12 a5,5 0 1,0 10,0 a5,5 0 1,0 -10,0 z'
svg=ET.parse(r/'preview/assets/voice-review-eye.svg').getroot()
assert svg.get('viewBox')=='0 0 24 24' and len(svg)==1
assert svg[0].tag.endswith('circle') and (svg[0].get('cx'),svg[0].get('cy'),svg[0].get('r'))==('12','12','5')
controller=(r/'app/src/main/java/com/gt30pro/launcher/VoiceController.java').read_text()
assert controller.count('setImageResource(R.drawable.ic_voice_review_eye)')==2
assert 'no.setContentDescription("Batalkan dan selesaikan suara")' in controller
assert 'yes.setContentDescription("Setujui dan selesaikan suara")' in controller
assert 'no.setOnClickListener(v -> stop(a))' in controller and 'yes.setOnClickListener(v -> approve(a))' in controller
assert '0xFF9A5151' in controller and '0xFF466D51' in controller
preview=(r/'preview/index.html').read_text()
assert 'assets/voice-review-eye.svg' in preview and 'aria-label="Batalkan dan selesaikan suara"' in preview and 'aria-label="Setujui dan selesaikan suara"' in preview
print('Matching centered eye artwork, distinct action colors, labels and original actions OK')
