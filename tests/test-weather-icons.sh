#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
TC="${TOOLCHAIN:-$HOME/toolchain}"
JAVA="${JAVA_HOME:-$TC/venv/lib/python3.11/site-packages/jdk4py/java-runtime}/bin/java"
ANDROID="${ANDROID_JAR:-$TC/android-platforms/android-35/android.jar}"
TOOLS="${TOOLSJAR:-$TC/npm/dataslope-tools-jar-1.0.0/tools.jar}"
DIR="$(mktemp -d)"; trap 'rm -rf "$DIR"' EXIT
mkdir -p "$DIR/src/com/gt30pro/launcher"
{
  echo 'package com.gt30pro.launcher;'
  echo 'public final class R { public static final class drawable {'
  for name in unknown sun moon cloud fog storm snow rain; do echo "public static final int ic_weather_$name=0;"; done
  echo '} }'
} > "$DIR/src/com/gt30pro/launcher/R.java"
"$JAVA" -Dsun.boot.class.path="$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$ANDROID" -d "$DIR" \
  "$DIR/src/com/gt30pro/launcher/R.java" app/src/main/java/com/gt30pro/launcher/WeatherIcons.java tests/WeatherIconsTest.java
"$JAVA" -cp "$DIR" com.gt30pro.launcher.WeatherIconsTest
