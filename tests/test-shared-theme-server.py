#!/usr/bin/env python3
"""The preview HTTP server regenerates shared outputs and fails closed on invalid input."""
import json
import os
from pathlib import Path
import shutil
import socket
import subprocess
import sys
import tempfile
from urllib.error import HTTPError
from urllib.request import urlopen
root=Path(__file__).resolve().parents[1]
with tempfile.TemporaryDirectory() as directory:
    t=Path(directory)
    for name in ('tools','preview','design'): (t/name).mkdir()
    for name in ('tools/generate_theme.py','preview/serve.py','design/theme.json'): shutil.copy(root/name,t/name)
    (t/'preview/index.html').write_text('<title>Preview</title>')
    with socket.socket() as sock:
        sock.bind(('127.0.0.1',0));port=sock.getsockname()[1]
    p=subprocess.Popen([sys.executable,str(t/'preview/serve.py')],env={**os.environ,'PORT':str(port)},stdout=subprocess.PIPE,stderr=subprocess.PIPE,text=True)
    try:
        assert 'Preview siap' in p.stdout.readline()
        base=f'http://127.0.0.1:{port}'
        with urlopen(base+'/') as res:
            assert res.status==200 and 'no-store' in res.headers['Cache-Control']
        css=t/'preview/theme-tokens.css'; java=t/'app/src/main/java/com/gt30pro/launcher/SharedThemeTokens.java'
        assert css.exists() and java.exists()
        data=json.loads((t/'design/theme.json').read_text());data['light']['canvas']='#123456';(t/'design/theme.json').write_text(json.dumps(data))
        with urlopen(base+'/theme-tokens.css?v=1') as res: assert '--theme-light-canvas:#123456' in res.read().decode()
        assert 'LIGHT_CANVAS=0xFF123456' in java.read_text()
        data['light']['canvas']='bad';(t/'design/theme.json').write_text(json.dumps(data))
        try: urlopen(base+'/index.html'); raise AssertionError('invalid theme must not be served')
        except HTTPError as err: assert err.code==503
        assert 'LIGHT_CANVAS=0xFF123456' in java.read_text()
    finally:
        p.terminate();p.wait(timeout=10)
print('Preview server regenerates both outputs and reports invalid theme without partial changes')
