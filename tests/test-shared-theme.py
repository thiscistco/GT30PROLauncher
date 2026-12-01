#!/usr/bin/env python3
"""Shared tokens generate deterministically for preview and Android, including alpha."""
import json
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile

root=Path(__file__).resolve().parents[1]
subprocess.run([sys.executable,str(root/'tools/generate_theme.py'),'--check'],check=True)
with tempfile.TemporaryDirectory() as temp:
    temp=Path(temp);(temp/'tools').mkdir();(temp/'design').mkdir()
    shutil.copy(root/'tools/generate_theme.py',temp/'tools/generate_theme.py')
    shutil.copy(root/'design/theme.json',temp/'design/theme.json')
    command=[sys.executable,str(temp/'tools/generate_theme.py')]
    assert subprocess.run(command+['--check'],capture_output=True).returncode != 0
    subprocess.run(command,check=True)
    css=temp/'preview/theme-tokens.css';java=temp/'app/src/main/java/com/gt30pro/launcher/SharedThemeTokens.java'
    subprocess.run(command+['--check'],check=True)
    data=json.loads((temp/'design/theme.json').read_text());data['dark']['raised_shadow']='#7F123456';data['light']['canvas']='#ABCDEF'
    (temp/'design/theme.json').write_text(json.dumps(data))
    assert subprocess.run(command+['--check'],capture_output=True).returncode != 0
    subprocess.run(command,check=True)
    assert '--theme-dark-raised-shadow:#1234567f' in css.read_text() and 'DARK_RAISED_SHADOW=0x7F123456' in java.read_text()
    assert '--theme-light-canvas:#abcdef' in css.read_text() and 'LIGHT_CANVAS=0xFFABCDEF' in java.read_text()
    old=(css.read_text(),java.read_text());data['light']['ink']='#INVALID';(temp/'design/theme.json').write_text(json.dumps(data))
    assert subprocess.run(command,capture_output=True).returncode != 0
    assert old==(css.read_text(),java.read_text()),'invalid theme must not partially rewrite outputs'
print('Single-source shared palette: deterministic generation, alpha conversion, stale detection, invalid input OK')
