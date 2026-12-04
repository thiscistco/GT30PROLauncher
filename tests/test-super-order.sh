#!/bin/bash
set -eu
ROOT=$(cd "$(dirname "$0")/.." && pwd); cd "$ROOT"
TOOLCHAIN=${TOOLCHAIN:-$HOME/toolchain}
JAVA=${JAVA_HOME:-$TOOLCHAIN/venv/lib/python3.11/site-packages/jdk4py/java-runtime}/bin/java
TOOLS=${TOOLSJAR:-$TOOLCHAIN/npm/dataslope-tools-jar-1.0.0/tools.jar}
ANDROID=${ANDROID_JAR:-$TOOLCHAIN/android-platforms/android-35/android.jar}
D=$(mktemp -d); trap 'rm -rf "$D"' EXIT
"$JAVA" -Dsun.boot.class.path="$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$ANDROID" -d "$D" app/src/main/java/com/gt30pro/launcher/SuperAppOrder.java tests/SuperAppOrderTest.java
"$JAVA" -cp "$D" com.gt30pro.launcher.SuperAppOrderTest
