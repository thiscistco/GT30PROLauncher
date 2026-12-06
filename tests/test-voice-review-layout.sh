#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
TC="${TOOLCHAIN:-$HOME/toolchain}"
JAVA="${JAVA_HOME:-$TC/venv/lib/python3.11/site-packages/jdk4py/java-runtime}/bin/java"
ANDROID="${ANDROID_JAR:-$TC/android-platforms/android-35/android.jar}"
TOOLS="${TOOLSJAR:-$TC/npm/dataslope-tools-jar-1.0.0/tools.jar}"
DIR="$(mktemp -d)"; trap 'rm -rf "$DIR"' EXIT
STUB="$DIR/stub"; mkdir -p "$STUB/src/android/util" "$STUB/out"
cat > "$STUB/src/android/util/DisplayMetrics.java" <<'MET'
package android.util; public class DisplayMetrics { public float density=1f; public float xdpi=160f; public int widthPixels; public int heightPixels; }
MET
cat > "$STUB/src/android/util/TypedValue.java" <<'TYP'
package android.util; public class TypedValue { public static final int COMPLEX_UNIT_MM=5; public static float applyDimension(int unit,float value,DisplayMetrics m){return value*m.xdpi/25.4f;} }
TYP
"$JAVA" -Dsun.boot.class.path="$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$ANDROID" -d "$STUB/out" "$STUB/src/android/util/DisplayMetrics.java" "$STUB/src/android/util/TypedValue.java"
"$JAVA" -Dsun.boot.class.path="$STUB/out:$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$STUB/out:$ANDROID" -d "$DIR" app/src/main/java/com/gt30pro/launcher/VoiceOutsideTap.java tests/VoiceOutsideTapTest.java app/src/main/java/com/gt30pro/launcher/VoiceMouthHitGeometry.java tests/VoiceMouthHitGeometryTest.java app/src/main/java/com/gt30pro/launcher/VoiceExpression.java tests/VoiceExpressionTest.java app/src/main/java/com/gt30pro/launcher/VoiceMouthGroupGeometry.java app/src/main/java/com/gt30pro/launcher/VoiceMouthPlacement.java app/src/main/java/com/gt30pro/launcher/VoiceFaceColors.java app/src/main/java/com/gt30pro/launcher/VoiceInputWave.java app/src/main/java/com/gt30pro/launcher/VoicePitchTracker.java tests/VoicePitchTrackerTest.java app/src/main/java/com/gt30pro/launcher/VoiceReviewViewport.java app/src/main/java/com/gt30pro/launcher/GridGeometry.java app/src/main/java/com/gt30pro/launcher/SharedAppearance.java app/src/main/java/com/gt30pro/launcher/SharedSearchGeometry.java app/src/main/java/com/gt30pro/launcher/PageSwitchGeometry.java tests/VoiceRequestedChangesTest.java tests/VoiceMouthPlacementTest.java app/src/main/java/com/gt30pro/launcher/VoiceMouthPose.java tests/VoiceMouthPoseTest.java app/src/main/java/com/gt30pro/launcher/VoiceSpeechSyllables.java tests/VoiceSpeechSyllablesTest.java app/src/main/java/com/gt30pro/launcher/VoiceReviewLayout.java app/src/main/java/com/gt30pro/launcher/VoiceReviewTrackGeometry.java app/src/main/java/com/gt30pro/launcher/VoiceReviewFaceGeometry.java tests/VoiceReviewLayoutTest.java tests/VoiceReviewTrackGeometryTest.java
"$JAVA" -cp "$DIR" com.gt30pro.launcher.VoiceOutsideTapTest
"$JAVA" -cp "$DIR" com.gt30pro.launcher.VoiceMouthHitGeometryTest
"$JAVA" -cp "$DIR" com.gt30pro.launcher.VoiceExpressionTest
"$JAVA" -cp "$DIR" com.gt30pro.launcher.VoicePitchTrackerTest
"$JAVA" -cp "$DIR:$STUB/out" com.gt30pro.launcher.VoiceRequestedChangesTest
"$JAVA" -cp "$DIR" com.gt30pro.launcher.VoiceMouthPlacementTest
"$JAVA" -cp "$DIR" com.gt30pro.launcher.VoiceMouthPoseTest
"$JAVA" -cp "$DIR" com.gt30pro.launcher.VoiceSpeechSyllablesTest
"$JAVA" -cp "$DIR" com.gt30pro.launcher.VoiceReviewLayoutTest
"$JAVA" -cp "$DIR" com.gt30pro.launcher.VoiceReviewTrackGeometryTest
