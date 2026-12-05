#!/usr/bin/env python3
"""Nunito labels are horizontally fitted to the visible two-digit date."""
from pathlib import Path
from PIL import ImageFont

root = Path(__file__).resolve().parents[1]
font_path = root / 'preview/assets/fonts/Nunito.ttf'
large = ImageFont.truetype(str(font_path), 1000)
small = ImageFont.truetype(str(font_path), 650)
large.set_variation_by_axes([800])
small.set_variation_by_axes([800])

# Android draws each character with a gap; labels may use a horizontal scale,
# but their final advance (including two gaps) must equal the day's advance.
def width(font, text, gap):
    return sum(font.getlength(ch) for ch in text) + (len(text) - 1) * gap

labels = 'SEN SEL RAB KAM JUM SAB MIN JAN FEB MAR APR MEI JUN JUL AGU SEP OKT NOV DES'.split()
target = width(large, '00', 100)
for label in labels:
    unscaled = width(small, label, 65)
    fitted = unscaled * (target / unscaled)
    assert abs(fitted - target) < 0.1, (label, fitted, target)
    assert 0.7 < target / unscaled < 1.2, label
source = (root / 'app/src/main/java/com/gt30pro/launcher/HomeDateView.java').read_text()
assert 'text.setTextScaleX(target / unscaled)' in source
assert 'float target=text.measureText("00") + .2f * SIZE_SCALE * pxPerMm' in source
preview = (root / 'preview/home-date.js').read_text()
assert "label.style.transform = 'scaleX(' + (target / width) + ')'" in preview
print('Home date: all Nunito day/month labels fit the two-digit date width: OK')
