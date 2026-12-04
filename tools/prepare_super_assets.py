#!/usr/bin/env python3
"""Copy the shared Super App UI directly into the Android assets directory."""
from pathlib import Path
import shutil
import sys
root=Path(__file__).resolve().parents[1]
out=Path(sys.argv[1])/'super-app'
out.mkdir(parents=True,exist_ok=True)
for name in ('super-app.html','drawer.html','super-app.css','super-app-android.css','theme-tokens.css'):
    shutil.copyfile(root/'preview'/name,out/name)

font=out/'assets/fonts/Doto.ttf'
font.parent.mkdir(parents=True,exist_ok=True)
shutil.copyfile(root/'preview/assets/fonts/Doto.ttf',font)

# The shared page font is served from the same offline origin as the HTML.
nunito=out/'assets/fonts/Nunito.ttf'
shutil.copyfile(root/'preview/assets/fonts/Nunito.ttf',nunito)
