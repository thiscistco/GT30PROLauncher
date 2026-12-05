"""Shared checks for generated rounded-line icons.

Every icon uses the same 24×24 viewport, 1.8 stroke and round caps/joins.
Compatibility generators return the committed output so these checks also
prove that an old entry point cannot reintroduce the former dot matrix.
"""
import xml.etree.ElementTree as ET


def assert_normalized(path, expected):
    actual = path.read_text(encoding="utf-8")
    assert actual == expected, path
    root = ET.fromstring(expected)
    if path.suffix == '.svg':
        assert root.get('viewBox') == '0 0 24 24', path
        assert root.get('fill') == 'none', path
        assert root.get('stroke-linecap') == 'round', path
        assert root.get('stroke-linejoin') == 'round', path
        assert len(root) > 0 and all(node.tag.endswith('path') for node in root), path
    else:
        ns = '{http://schemas.android.com/apk/res/android}'
        assert root.get(ns + 'viewportWidth') == '24', path
        assert root.get(ns + 'viewportHeight') == '24', path
        paths = root.findall('path')
        assert paths, path
        for node in paths:
            assert node.get(ns + 'fillColor') == '#00000000', path
            assert node.get(ns + 'strokeColor') == '#FFFFFFFF', path
            assert node.get(ns + 'strokeWidth') == '1.8', path
            assert node.get(ns + 'strokeLineCap') == 'round', path
            assert node.get(ns + 'strokeLineJoin') == 'round', path
