#!/usr/bin/env bash
# Puts what goes into the APK besides Java into prebuilt/, where build_apk.sh and Gradle take it from. The programs lose
# only what a debugger needs; build/ keeps them whole.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
NDK="${ANDROID_NDK_HOME:-$(ls -d "$SDK"/ndk/* 2>/dev/null | sort -V | tail -1)}"
STRIP="$(ls "$NDK"/toolchains/llvm/prebuilt/*/bin/llvm-strip | head -1)"
LIB="$ROOT/prebuilt/lib/arm64-v8a" ASSETS="$ROOT/prebuilt/assets"
mkdir -p "$LIB" "$ASSETS"
for f in pocketnt pntgpu pntsound pntsetup; do
  "$STRIP" --strip-debug -o "$LIB/lib$f.so" "$ROOT/build/android/$f"
done
for f in orielcore orieljni; do "$STRIP" --strip-debug -o "$LIB/lib$f.so" "$ROOT/build/core/lib$f.so"; done
for f in pntshell.exe pnt{d3d,audio,sxs,ui,gl}{,64,32}.dll; do
  [[ -f "$ROOT/build/guest/$f" ]] && cp "$ROOT/build/guest/$f" "$ASSETS/"
done
(cd "$ROOT/prebuilt" && find lib assets -type f | LC_ALL=C sort | xargs shasum -a 256 > SHA256SUMS)
echo "[collect] $ROOT/prebuilt"
