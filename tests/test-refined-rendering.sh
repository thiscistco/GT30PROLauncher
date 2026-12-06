#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
TC="${TOOLCHAIN:-$HOME/toolchain}"
JAVA="${JAVA_HOME:-$TC/venv/lib/python3.11/site-packages/jdk4py/java-runtime}/bin/java"
ANDROID="${ANDROID_JAR:-$TC/android-platforms/android-35/android.jar}"
TOOLS="${TOOLSJAR:-$TC/npm/dataslope-tools-jar-1.0.0/tools.jar}"
DIR="$(mktemp -d)"; trap 'rm -rf "$DIR"' EXIT
"$JAVA" -Dsun.boot.class.path="$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$ANDROID" -d "$DIR" app/src/main/java/com/gt30pro/launcher/SharedThemeTokens.java app/src/main/java/com/gt30pro/launcher/RefinedSurfaceStyle.java tests/RefinedSurfaceStyleTest.java
"$JAVA" -cp "$DIR" com.gt30pro.launcher.RefinedSurfaceStyleTest
python3 - <<'PY'
from pathlib import Path
j=Path('app/src/main/java/com/gt30pro/launcher')
draw=(j/'ClockSurfaceDrawable.java').read_text(); ui=(j/'AppUi.java').read_text(); cal=(j/'CalendarActivity.java').read_text(); clock=(j/'ClockActivity.java').read_text(); voice=(j/'VoiceController.java').read_text(); css=Path('preview/theme-tokens.css').read_text()
for text in ('#f2f3f5','#e1e3e6','#3b4048','#2a2e34','#ffffffb3','#00000040','#ffffff35','#000000b3','#5b647288','#ffffffdd','#000000bb','#69758466'):
 assert text in css,text
for text in ('RefinedSurfaceStyle.neutralGradient(color,dark)','RefinedSurfaceStyle.raisedLight(dark)','RefinedSurfaceStyle.raisedShadow(dark)','RefinedSurfaceStyle.insetLight(dark)','RefinedSurfaceStyle.insetShadow(dark)','canvas.isHardwareAccelerated()','ClockShadowGeometry.refinedBlur(shadowInset)','if(fill!=null && !(refined && recessed))','canvas.clipPath(clip)'):
 assert text in draw,text
for text in ('SDK_INT>=28','View.LAYER_TYPE_NONE : View.LAYER_TYPE_SOFTWARE','group.setClipChildren(false)','group instanceof android.widget.ScrollView','group instanceof android.widget.HorizontalScrollView','view.isAttachedToWindow()','shadowLayer(view,refined)'):
 assert text in ui,text
assert 'AppUi.shadowLayer(number,true)' in cal and 'AppUi.shadowLayer(view,true)' in clock
assert 'VoiceButtonStyle.applyVoice(b,ui)' in voice
print('Android rendering: CSS palette, shadow states, hardware overflow, scroll clipping and software/voice fallback wired')
PY
