#!/usr/bin/env bash
# Exercises the identical JNI probe on Linux, never on Android. Requires a host
# llama.cpp build and the random GGUF made by create-synthetic-qwen3.py.
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
: "${ANDROID_NDK_HOME:?Set Android NDK path (for jni.h)}"
: "${LLAMA_SOURCE_DIR:?Set pinned llama.cpp source path}"
: "${HOST_LLAMA_BIN:?Set host llama.cpp build bin directory}"
: "${SYNTHETIC_GGUF:?Set synthetic test model path}"
[[ $(git -C "$LLAMA_SOURCE_DIR" rev-parse HEAD) == a7a98e0fffed794396b3fbad4dcdbbc184963645 ]] || { echo 'Unexpected llama.cpp revision' >&2; exit 1; }
[[ -z $(git -C "$LLAMA_SOURCE_DIR" status --porcelain --untracked-files=normal) ]] || { echo 'llama.cpp checkout is not clean' >&2; exit 1; }
TC=${TOOLCHAIN:-$HOME/toolchain}
JAVA=${JAVA_HOME:-$TC/venv/lib/python3.11/site-packages/jdk4py/java-runtime}/bin/java
TOOLS=${TOOLSJAR:-$TC/npm/dataslope-tools-jar-1.0.0/tools.jar}
ANDROID=${ANDROID_JAR:-$TC/android-platforms/android-35/android.jar}
dir=$(mktemp -d); trap 'rm -rf "$dir"' EXIT
mkdir -p "$dir/include" "$dir/classes" "$dir/src/com/gt30pro/launcher"
cp "$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/include/jni.h" "$dir/include/"
g++ -shared -fPIC -I"$dir/include" -I"$LLAMA_SOURCE_DIR/include" -I"$LLAMA_SOURCE_DIR/ggml/include" \
  "$root/tools/local-ai/probe.cpp" -L"$HOST_LLAMA_BIN" -Wl,-rpath,"$HOST_LLAMA_BIN" -lllama -o "$dir/libprobe.so"
cat >"$dir/src/com/gt30pro/launcher/LocalAiProbe.java" <<'JAVAEOF'
package com.gt30pro.launcher;
public class LocalAiProbe {
    static native int nativeTest(String path);
    public static void main(String[] args) {
        System.load(args[0]);
        if (nativeTest(args[1]) != 0) throw new AssertionError("Synthetic decode failed");
        if (nativeTest(args[1] + ".missing") != -2) throw new AssertionError("Missing model not rejected");
        if (nativeTest(null) != -1) throw new AssertionError("Null path not rejected");
        System.out.println("PASS: host JNI synthetic decode and error paths; Android not tested");
    }
}
JAVAEOF
"$JAVA" -Dsun.boot.class.path="$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 \
  -bootclasspath "$ANDROID" -d "$dir/classes" "$dir/src/com/gt30pro/launcher/LocalAiProbe.java"
"$JAVA" -cp "$dir/classes" com.gt30pro.launcher.LocalAiProbe "$dir/libprobe.so" "$SYNTHETIC_GGUF"
