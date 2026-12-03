#!/usr/bin/env bash
# Experimental Android arm64 CPU feasibility build; never packaged in APKs.
set -euo pipefail
root="$(cd "$(dirname "$0")/../.." && pwd)"
: "${ANDROID_NDK_HOME:?Set ANDROID_NDK_HOME to an installed Android NDK}"
: "${LLAMA_SOURCE_DIR:?Set LLAMA_SOURCE_DIR to a clean llama.cpp checkout at b6500}"
expected=a7a98e0fffed794396b3fbad4dcdbbc184963645
actual=$(git -C "$LLAMA_SOURCE_DIR" rev-parse HEAD)
[[ "$actual" == "$expected" ]] || { echo "Unexpected llama.cpp revision: $actual" >&2; exit 1; }
[[ -z "$(git -C "$LLAMA_SOURCE_DIR" status --porcelain --untracked-files=normal)" ]] || { echo "llama.cpp checkout is not clean" >&2; exit 1; }
[[ -f "$ANDROID_NDK_HOME/build/cmake/android.toolchain.cmake" ]] || { echo 'Android NDK toolchain missing' >&2; exit 1; }
cmake_bin=${CMAKE:-cmake}
build_dir=${PROBE_BUILD_DIR:-"$root/build/local-ai-probe"}
"$cmake_bin" -S "$root/tools/local-ai" -B "$build_dir" \
    -DCMAKE_TOOLCHAIN_FILE="$ANDROID_NDK_HOME/build/cmake/android.toolchain.cmake" \
    -DLLAMA_SOURCE_DIR="$LLAMA_SOURCE_DIR" -DANDROID_ABI=arm64-v8a \
    -DANDROID_PLATFORM=android-26 -DANDROID_STL=c++_static -DCMAKE_BUILD_TYPE=Release \
    "$@"
"$cmake_bin" --build "$build_dir" --target gt30_llama_probe --parallel "${BUILD_JOBS:-4}"
echo "Probe: $build_dir/libgt30_llama_probe.so (NOT an APK runtime)"
