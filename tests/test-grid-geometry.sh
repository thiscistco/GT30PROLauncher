#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
TC="${TOOLCHAIN:-$HOME/toolchain}"
JAVA="${JAVA_HOME:-$TC/venv/lib/python3.11/site-packages/jdk4py/java-runtime}/bin/java"
ANDROID="${ANDROID_JAR:-$TC/android-platforms/android-35/android.jar}"
TOOLS="${TOOLSJAR:-$TC/npm/dataslope-tools-jar-1.0.0/tools.jar}"
DIR="$(mktemp -d)"; trap 'rm -rf "$DIR"' EXIT
STUB="$DIR/stub"; mkdir -p "$STUB/src/java/lang/invoke" "$STUB/src/android/util" "$STUB/out"
cat > "$STUB/src/android/util/DisplayMetrics.java" <<'MET'
package android.util; public class DisplayMetrics { public float density=1f; public float xdpi=160f; public int widthPixels; public int heightPixels; }
MET
cat > "$STUB/src/android/util/TypedValue.java" <<'TYP'
package android.util; public class TypedValue { public static final int COMPLEX_UNIT_MM=5; public static float applyDimension(int unit,float value,DisplayMetrics m){return value*m.xdpi/25.4f;} }
TYP
cat > "$STUB/src/java/lang/invoke/LambdaMetafactory.java" <<'STUBEOF'
package java.lang.invoke;

/** Compile-time stub (class + static) - Android desugars lambdas at runtime. */
public final class LambdaMetafactory {
    private LambdaMetafactory() {}

    public static CallSite metafactory(MethodHandles.Lookup caller,
                                       String invokedName,
                                       MethodType invokedType,
                                       MethodType samMethodType,
                                       MethodHandle implMethod,
                                       MethodType instantiatedMethodType) throws LambdaConversionException {
        throw new UnsupportedOperationException("compile-time stub");
    }
}
STUBEOF
"$JAVA" -Dsun.boot.class.path="$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$STUB/out:$ANDROID" -d "$STUB/out" "$STUB/src/java/lang/invoke/LambdaMetafactory.java"
"$JAVA" -Dsun.boot.class.path="$STUB/out:$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$STUB/out:$ANDROID" -d "$STUB/out" "$STUB/src/android/util/DisplayMetrics.java" "$STUB/src/android/util/TypedValue.java"
"$JAVA" -Dsun.boot.class.path="$STUB/out:$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$STUB/out:$ANDROID" -d "$DIR" app/src/main/java/com/gt30pro/launcher/GridGeometry.java app/src/main/java/com/gt30pro/launcher/ModuleCells.java app/src/main/java/com/gt30pro/launcher/SharedAppearance.java app/src/main/java/com/gt30pro/launcher/SharedSearchGeometry.java app/src/main/java/com/gt30pro/launcher/PageSwitchGeometry.java tests/GridGeometryTest.java
"$JAVA" -cp "$DIR:$STUB/out" com.gt30pro.launcher.GridGeometryTest
