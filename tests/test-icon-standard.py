from pathlib import Path
import xml.etree.ElementTree as ET

r = Path(__file__).resolve().parents[1]
assets = r/'preview/assets'
vectors = r/'app/src/main/res/drawable'
ns = '{http://schemas.android.com/apk/res/android}'
for vector in vectors.glob('ic_*.xml'):
    name = vector.stem[3:].replace('_', '-')
    svg = assets/(name+'.svg')
    if name.startswith('voice-eye-') or name in ('voice-review-eye', 'voice-review-save-rounded',
        'voice-review-cancel-rounded', 'shared-favorite', 'voice-command', 'voice-rounded', 'voice-mic') or not svg.exists():
        continue
    svg_root = ET.parse(svg).getroot()
    vector_root = ET.parse(vector).getroot()
    assert svg_root.get('viewBox') == '0 0 24 24', name
    assert vector_root.get(ns+'viewportWidth') == '24', name
    assert vector_root.get(ns+'viewportHeight') == '24', name
    svg_paths = [node.get('d') for node in svg_root]
    vector_paths = [node.get(ns+'pathData') for node in vector_root.findall('path')]
    assert svg_paths == vector_paths and svg_paths, name
    assert svg_root.get('stroke-linecap') == 'round', name
    assert svg_root.get('stroke-linejoin') == 'round', name
print('Launcher controls use the rounded-line standard; restored voice waveform/mic assets are verified separately')
