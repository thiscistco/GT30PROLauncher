#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
so=app/src/main/jniLibs/arm64-v8a/libgt30_local_chat.so
[[ -f "$so" ]]
readelf -h "$so" | grep -q 'Machine:.*AArch64'
symbols=$(readelf -Ws "$so")
for name in nativeReset nativeCancel nativeGenerate; do
  grep -q "Java_com_gt30pro_launcher_LocalChatRuntime_$name" <<< "$symbols"
done
while IFS= read -r library; do
  case "$library" in libc.so|libm.so|libdl.so) ;; *) echo "Unexpected dependency: $library" >&2; exit 1;; esac
done < <(readelf -d "$so" | sed -n 's/.*Shared library: \[\(.*\)\].*/\1/p')
echo 'PASS: arm64 CPU-only runtime ELF and JNI symbols; Android execution not tested.'
