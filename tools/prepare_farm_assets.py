#!/usr/bin/env python3
"""Build the Android WebView assets from the same editor source as preview."""
from pathlib import Path
import shutil
import sys
root = Path(__file__).resolve().parents[1]
out = Path(sys.argv[1]) / 'farm'
out.mkdir(parents=True, exist_ok=True)
source = (root / 'preview/index.html').read_text(encoding='utf-8')
start = source.index('    <section id="farmEditor"')
end = source.index('    </section>', start) + len('    </section>')
section = source[start:end].replace('aria-label="Editor game farming" hidden', 'aria-label="Editor game farming" data-theme="light"')
section = section.replace('PREVIEW · LOKAL', 'LOKAL').replace('Simpan di browser atau ekspor berkas untuk melanjutkan nanti.', 'Simpan di perangkat atau ekspor berkas untuk melanjutkan nanti.')
html = '''<!doctype html>
<html lang="id"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
<meta http-equiv="Content-Security-Policy" content="default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; connect-src 'none'; object-src 'none'; base-uri 'none'; frame-src 'none'">
<title>Editor Kebun</title><link rel="stylesheet" href="farm-editor.css"><link rel="stylesheet" href="android.css"></head>
<body><main class="wrap">''' + section + '''</main>
<script src="android.js"></script><script src="farm-model.js"></script><script src="farm-camera.js"></script><script src="farm-character.js"></script><script src="farm-art.js"></script><script src="farm-editor.js"></script></body></html>'''
(out / 'index.html').write_text(html, encoding='utf-8')
for name in ['farm-model.js','farm-camera.js','farm-character.js','farm-art.js','farm-editor.js','farm-editor.css']:
    shutil.copyfile(root / 'preview' / name, out / name)
for name in ['android.css','android.js']:
    shutil.copyfile(root / 'app/src/main/farm' / name, out / name)
assets = out / 'assets'
assets.mkdir(exist_ok=True)
for name in ['farm-house-epaper.png','farm-tree-epaper.png','farmer-pixel-front-epaper.png','farmer-pixel-side-epaper.png','farmer-pixel-back-epaper.png']:
    shutil.copyfile(root / 'preview/assets' / name, assets / name)
