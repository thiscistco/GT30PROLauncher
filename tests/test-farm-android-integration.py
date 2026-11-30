#!/usr/bin/env python3
"""Offline packaging, module registration and WebView boundary checks."""
import subprocess
import tempfile
from pathlib import Path
from xml.etree import ElementTree as ET
root=Path(__file__).resolve().parents[1]
manifest=ET.parse(root/'app/src/main/AndroidManifest.xml').getroot()
a='{http://schemas.android.com/apk/res/android}'
activity=manifest.find("./application/activity[@%sname='.FarmEditorActivity']"%a)
assert activity is not None and activity.get(a+'exported')=='false'
java=(root/'app/src/main/java/com/gt30pro/launcher/FarmEditorActivity.java').read_text()
for required in ['setJavaScriptEnabled(true)','setDomStorageEnabled(true)','setAllowFileAccess(false)','setAllowContentAccess(true)','setAllowUniversalAccessFromFileURLs(false)','shouldInterceptRequest','Collections.emptyMap()','ACTION_OPEN_DOCUMENT','ACTION_CREATE_DOCUMENT','MAX_BYTES = 2 * 1024 * 1024','farmHasUnsavedChanges','uri.getPort()==-1','ASSETS.contains(name)','part.length()>16384','beginExport','appendExport','finishExport']:
    assert required in java,required
assert 'FarmEditorActivity extends BottomSwipeActivity' in java  # right-edge swipe cannot steal object drag
assert 'addModule(container, R.drawable.ic_module_farm, "Editor Kebun", FarmEditorActivity.class)' in (root/'app/src/main/java/com/gt30pro/launcher/SuperAppActivity.java').read_text()
assert '"notes","farm"' in (root/'app/src/main/java/com/gt30pro/launcher/ModuleOrder.java').read_text()
with tempfile.TemporaryDirectory() as d:
    subprocess.run(['python3',str(root/'tools/prepare_farm_assets.py'),d],check=True)
    out=Path(d)/'farm'; html=(out/'index.html').read_text()
    assert "connect-src 'none'" in html and "script-src 'self'" in html
    assert 'id="farmEditor"' in html and 'id="tabFarmEditor"' not in html
    assert 'PREVIEW · LOKAL' not in html
    for name in ['farm-model.js','farm-camera.js','farm-character.js','farm-art.js','farm-editor.js','farm-editor.css']:
        assert (out/name).read_bytes()==(root/'preview'/name).read_bytes(),name
    for name in ['farm-house-epaper.png','farm-tree-epaper.png','farmer-pixel-front-epaper.png','farmer-pixel-side-epaper.png','farmer-pixel-back-epaper.png']:
        assert (out/'assets'/name).read_bytes()==(root/'preview/assets'/name).read_bytes(),name
print('Farm Android: local-only WebView, private activity, native file picker, module and shared asset packaging OK')
