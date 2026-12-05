#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
TC="${TOOLCHAIN:-$HOME/toolchain}"; JAVA="${JAVA_HOME:-$TC/venv/lib/python3.11/site-packages/jdk4py/java-runtime}/bin/java"; ANDROID="${ANDROID_JAR:-$TC/android-platforms/android-35/android.jar}"; TOOLS="${TOOLSJAR:-$TC/npm/dataslope-tools-jar-1.0.0/tools.jar}"
DIR="$(mktemp -d)"; trap 'rm -rf "$DIR"' EXIT
mkdir -p "$DIR/src/android/util"
cat > "$DIR/src/android/util/DisplayMetrics.java" <<'JAVA'
package android.util; public class DisplayMetrics { public float density=1f; public float xdpi=160f; }
JAVA
cat > "$DIR/src/android/util/TypedValue.java" <<'JAVA'
package android.util; public class TypedValue { public static final int COMPLEX_UNIT_MM=5; public static float applyDimension(int unit,float value,DisplayMetrics m){return value*m.xdpi/25.4f;} }
JAVA
"$JAVA" -Dsun.boot.class.path="$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$ANDROID" -d "$DIR" $(find "$DIR/src" -name '*.java') app/src/main/java/com/gt30pro/launcher/SharedSearchGeometry.java app/src/main/java/com/gt30pro/launcher/PageSwitchGeometry.java tests/SharedSearchGeometryTest.java
"$JAVA" -cp "$DIR" com.gt30pro.launcher.SharedSearchGeometryTest
