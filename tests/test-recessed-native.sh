#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
TC="${TOOLCHAIN:-$HOME/toolchain}"
JAVA="${JAVA_HOME:-$TC/venv/lib/python3.11/site-packages/jdk4py/java-runtime}/bin/java"
ANDROID="${ANDROID_JAR:-$TC/android-platforms/android-35/android.jar}"
TOOLS="${TOOLSJAR:-$TC/npm/dataslope-tools-jar-1.0.0/tools.jar}"
DIR="$(mktemp -d)"; trap 'rm -rf "$DIR"' EXIT
"$JAVA" -Dsun.boot.class.path="$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$ANDROID" -d "$DIR" app/src/main/java/com/gt30pro/launcher/RecessedSurfaceGeometry.java tests/RecessedSurfaceGeometryTest.java
"$JAVA" -cp "$DIR" com.gt30pro.launcher.RecessedSurfaceGeometryTest
python3 - <<'PY'
from pathlib import Path
j=Path('app/src/main/java/com/gt30pro/launcher')
draw=(j/'ClockSurfaceDrawable.java').read_text(); ui=(j/'AppUi.java').read_text(); calendar=(j/'CalendarActivity.java').read_text();clock=(j/'ClockActivity.java').read_text(); voice=(j/'VoiceController.java').read_text()
assert 'if(fill!=null && !(refined && recessed))' in draw
assert 'canvas.clipPath(clip)' in draw and 'RecessedSurfaceGeometry.depth(density,area.width(),area.height())' in draw
assert draw.count('canvas.drawRect(area,p);') == 4
for part in ['area.left,area.top,area.left,area.top+depth,near,Color.TRANSPARENT','area.left,area.top,area.left+depth,area.top,near,Color.TRANSPARENT','area.left,area.bottom-depth,area.left,area.bottom,Color.TRANSPARENT,far','area.right-depth,area.top,area.right,area.top,Color.TRANSPARENT,far']:
 assert part in draw,part
assert 'android.R.attr.state_pressed},new ClockSurfaceDrawable(density,color,dark,true' in ui
assert 'android.R.attr.state_selected},new ClockSurfaceDrawable(density,color,dark,true' in ui
assert 'fill,dark,chosen || pressed,false,12f,null,true' in calendar
assert 'color,ui.dark,recessed,outline,12f,null,true' in clock
assert 'new AppUi(b.getContext(),false)' in voice
print('Refined native pressed/selected/calendar/clock wiring, four clipped fading edges and voice exception OK')
PY
