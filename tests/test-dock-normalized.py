from pathlib import Path
import xml.etree.ElementTree as ET

ns = '{http://schemas.android.com/apk/res/android}'
for name in ('star', 'grid', 'settings'):
    svg = ET.parse('preview/assets/dock-'+name+'.svg').getroot()
    vector = ET.parse('app/src/main/res/drawable/ic_dock_'+name+'.xml').getroot()
    assert svg.get('viewBox') == '0 0 24 24'
    assert vector.get(ns+'viewportWidth') == '24' and vector.get(ns+'viewportHeight') == '24'
    svg_paths = [node.get('d') for node in svg]
    vector_paths = [node.get(ns+'pathData') for node in vector.findall('path')]
    assert svg_paths == vector_paths and svg_paths
    assert svg.get('stroke-linecap') == 'round' and svg.get('stroke-linejoin') == 'round'
print('Dock glyphs share the 24×24 rounded-line standard on Android and preview')
