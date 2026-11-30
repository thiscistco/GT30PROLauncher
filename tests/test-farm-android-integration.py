#!/usr/bin/env python3
"""Offline blank editor packaging and narrowly scoped reset checks."""
import subprocess
import tempfile
from pathlib import Path
from xml.etree import ElementTree as ET
root=Path(__file__).resolve().parents[1];a='{http://schemas.android.com/apk/res/android}'
manifest=ET.parse(root/'app/src/main/AndroidManifest.xml').getroot();activity=manifest.find("./application/activity[@%sname='.FarmEditorActivity']"%a)
assert activity is not None and activity.get(a+'exported')=='false'
java=(root/'app/src/main/java/com/gt30pro/launcher/FarmEditorActivity.java').read_text()
for required in ['setJavaScriptEnabled(true)','setDomStorageEnabled(true)','setAllowFileAccess(false)','setAllowContentAccess(false)','setAllowUniversalAccessFromFileURLs(false)','shouldInterceptRequest','Collections.emptyMap()','uri.getPort()==-1','ASSETS.contains(name)','farm-export.json','oldExport.delete()']:
    assert required in java,required
for forbidden in ['addJavascriptInterface','ACTION_CREATE_DOCUMENT','ACTION_OPEN_DOCUMENT']:
    assert forbidden not in java,forbidden
assert 'addModule(container, R.drawable.ic_module_farm, "Editor Kebun", FarmEditorActivity.class)' in (root/'app/src/main/java/com/gt30pro/launcher/SuperAppActivity.java').read_text()
reset=(root/'preview/farm-reset.js').read_text();assert "localStorage.removeItem('gt30_farm_design_v1')" in reset;assert 'localStorage.clear' not in reset
with tempfile.TemporaryDirectory() as d:
    subprocess.run(['python3',str(root/'tools/prepare_farm_assets.py'),d],check=True);out=Path(d)/'farm';html=(out/'index.html').read_text()
    assert "connect-src 'none'" in html and "script-src 'self'" in html
    assert 'id="farmEditor"' in html and 'id="farmPhoneScreen"' in html and 'punch-hole' in html
    for old in ['farmCanvas','farmPalette','farmToolbar','farm-model.js','farm-editor.js']:
        assert old not in html,old
    assert sorted(x.name for x in out.iterdir())==sorted(['index.html','android.css','android.js','farm-editor.css','farm-reset.js'])
    for name in ['farm-editor.css','farm-reset.js']:assert (out/name).read_bytes()==(root/'preview'/name).read_bytes()
print('Farm Android: private local-only blank shell and scoped permanent reset OK')
