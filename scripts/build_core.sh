#!/usr/bin/env bash
# Builds the Blood core (core/) and its bridge to Java for Android arm64, after its tests.
# Needs Blood 0.0.27 (https://github.com/anomalyco/blood) and the NDK.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
WANT="$(sed -n 's/^blood=//p' "$ROOT/oriel.properties")"
command -v blood >/dev/null || PATH="$HOME/.blood/bin:$PATH"
command -v blood >/dev/null || { echo "[core] Blood $WANT is not installed: see docs/building.md" >&2; exit 1; }
HAVE="$(blood --version | awk '{print $2}')"
# Before 1.0 every version of the language may differ from the last.
[[ "$HAVE" == "$WANT" ]] || echo "[core] this is Blood $HAVE; the core is written for $WANT" >&2
NDK="${ANDROID_NDK_HOME:-}"
if [[ -z "$NDK" ]]; then
  NDK="$(ls -d "${ANDROID_HOME:-/none}"/ndk/* "$HOME"/Library/Android/sdk/ndk/* "$HOME"/Android/Sdk/ndk/* 2>/dev/null | sort -V | tail -1 || true)"
fi
[[ -d "$NDK" ]] || { echo "[core] Set ANDROID_NDK_HOME" >&2; exit 1; }
CC="$(ls "$NDK"/toolchains/llvm/prebuilt/*/bin/aarch64-linux-android29-clang | head -1)"
OUT="$ROOT/build/core"
mkdir -p "$OUT"
cd "$ROOT/core"
[[ -n "${SKIP_TESTS:-}" ]] || blood test
# generic: phones have older processors than the computers Blood builds for by default.
BLOOD_CPU=generic ANDROID_NDK_HOME="$NDK" blood build oriel.api --emit cdylib --target android-arm64 \
  -o "$OUT/liborielcore.so" --emit-header "$OUT/oriel_core.h"
"$CC" -std=c17 -O2 -Wall -Wextra -Werror -fPIC -shared -Wl,-z,max-page-size=16384 -Wl,-soname,liborieljni.so \
  -I"$OUT" jni/oriel_jni.c -L"$OUT" -lorielcore -o "$OUT/liborieljni.so"
echo "[core] $OUT/liborielcore.so, $OUT/liborieljni.so"
