#!/usr/bin/env bash
# Build pinned llama.cpp CPU-only Android arm64 runtime; no models bundled.
set -euo pipefail
root="$(cd "$(dirname "$0")/../../.." && pwd)"
: "${ANDROID_NDK_HOME:?Set Android NDK}"
: "${LLAMA_SOURCE_DIR:?Set clean pinned llama.cpp checkout}"
[[ $(git -C "$LLAMA_SOURCE_DIR" rev-parse HEAD) == a7a98e0fffed794396b3fbad4dcdbbc184963645 ]]
[[ -z $(git -C "$LLAMA_SOURCE_DIR" status --porcelain --untracked-files=normal) ]]
dir=${LOCAL_CHAT_BUILD_DIR:-"$root/build/local-chat-runtime"}
cmake -S "$root/tools/local-ai/runtime" -B "$dir" -G Ninja \
 -DCMAKE_TOOLCHAIN_FILE="$ANDROID_NDK_HOME/build/cmake/android.toolchain.cmake" \
 -DLLAMA_SOURCE_DIR="$LLAMA_SOURCE_DIR" -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-26 \
 -DANDROID_STL=c++_static -DCMAKE_BUILD_TYPE=Release
cmake --build "$dir" --target gt30_local_chat --parallel "${BUILD_JOBS:-4}"
mkdir -p "$root/app/src/main/jniLibs/arm64-v8a"
cp "$dir/libgt30_local_chat.so" "$root/app/src/main/jniLibs/arm64-v8a/"
"$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-strip" --strip-unneeded "$root/app/src/main/jniLibs/arm64-v8a/libgt30_local_chat.so"
