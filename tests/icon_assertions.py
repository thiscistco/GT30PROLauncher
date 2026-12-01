"""Check generator output after the common timetable-reference normalization."""
import re
import xml.etree.ElementTree as ET

def assert_normalized(path, expected):
    root=ET.fromstring(expected); actual=ET.parse(path).getroot()
    if path.suffix=='.svg':
        orig=[(float(n.get('cx')),float(n.get('cy')),float(n.get('r'))) for n in root]
        got=[(float(n.get('cx')),float(n.get('cy')),float(n.get('r'))) for n in actual]
        assert len(orig)==len(got)>0, path
        x0=min(x-r for x,y,r in orig);x1=max(x+r for x,y,r in orig);y0=min(y-r for x,y,r in orig);y1=max(y+r for x,y,r in orig)
        scale=12.72/max(x1-x0,y1-y0)
        for (x,y,r),(gx,gy,gr) in zip(orig,got):
            assert abs(gx-(6.5+(x-(x0+x1)/2)*scale))<2e-5 and abs(gy-(6.5+(y-(y0+y1)/2)*scale))<2e-5 and abs(gr-r*scale)<2e-5, path
    else:
        ns='{http://schemas.android.com/apk/res/android}'
        assert root[0].get(ns+'pathData').count('M')==actual[0].get(ns+'pathData').count('M'), path
