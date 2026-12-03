#!/usr/bin/env bash
# Optional static inspection of a previously built experimental probe.
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
so="${1:-$root/build/local-ai-probe/libgt30_llama_probe.so}"
[[ -f "$so" ]] || { echo "Build the local AI probe first: $so" >&2; exit 1; }
header=$(readelf -h "$so")
dynamic=$(readelf -d "$so")
symbols=$(readelf -Ws "$so")
grep -q 'Machine:.*AArch64' <<< "$header"
grep -q 'Java_com_gt30pro_launcher_LocalAiProbe_nativeTest' <<< "$symbols"
# Prevent accidental GPU/C++ shared runtime dependencies in this CPU-only probe.
for required in libc.so libm.so libdl.so; do
    grep -Fq "Shared library: [$required]" <<< "$dynamic" || { echo "Missing dependency: $required" >&2; exit 1; }
done
while IFS= read -r library; do
    case "$library" in libc.so|libm.so|libdl.so) ;; *) echo "Unexpected dependency: $library" >&2; exit 1;; esac
done < <(sed -n 's/.*Shared library: \[\(.*\)\].*/\1/p' <<< "$dynamic")
echo 'PASS: experimental arm64 CPU probe ELF; Android execution not tested.'
