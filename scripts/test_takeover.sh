#!/usr/bin/env bash
# Whether what a root of an older version has in its registry is still there with this one (tests/host/takeover.cpp). Builds the test for
# ARM64, once with this version and once with the engine of another commit, whose shell keeps its things under another name.
#
#   scripts/test_takeover.sh build DIR COMMIT   makes DIR/takeover-new and DIR/takeover-old; needs the NDK, and takes minutes
#   scripts/test_takeover.sh run DIR FORMER     on an ARM64 Linux with pages of 4 KB; FORMER is that name (NOTICE.md)
set -euo pipefail
DIR="${2:?a folder}"
if [[ "$1" == build ]]; then
  ROOT="$(cd "$(dirname "$0")/.." && pwd)"
  mkdir -p "$DIR/old" && DIR="$(cd "$DIR" && pwd)"
  CXX="$(ls "$ANDROID_NDK_HOME"/toolchains/llvm/prebuilt/*/bin/clang++ | head -1)"
  git -C "$ROOT" archive "$3" kernel driver setup shell scripts/build_kernel.sh | tar -x -C "$DIR/old"
  for at in "$ROOT" "$DIR/old"; do
    "$at/scripts/build_kernel.sh" >"$DIR/build.log" 2>&1 || { grep -A5 FAILED "$DIR/build.log" >&2; exit 1; }
  done
  make() {  # SOURCES OBJECTS OUT
    "$CXX" --target=aarch64-linux-android29 -std=c++20 -O1 -ffixed-x18 -fno-sanitize=shadow-call-stack -fno-rtti -static -Wl,-z,noexecstack \
      -Wl,--image-base=0x1F00000000 -I"$1" "$ROOT/tests/host/takeover.cpp" $(find "$2" -name '*.o' ! -name main.cpp.o) -o "$3"
  }
  kernel() { echo "$1/build/android/CMakeFiles/$(sed -n 's/^project(\([a-z]*\) .*/\1/p' "$1/kernel/CMakeLists.txt").dir"; }
  make "$ROOT/kernel/src" "$(kernel "$ROOT")" "$DIR/takeover-new"
  make "$DIR/old/kernel/src" "$(kernel "$DIR/old")" "$DIR/takeover-old"
  exit
fi

FORMER="${3:?the name in the older version}"
cd "$DIR"
config=Windows/System32/config
fresh() { rm -rf root && mkdir -p root/$config root/Users/user; }
show() { ./takeover-new read root "$FORMER"; ls root/$config | sed 's/^/  file: /'; }
echo "== a root of the old version, with a new name's first start"; fresh; ./takeover-old write root "$FORMER" "$FORMER"; ls root/$config; show >first; cat first
echo "== the second start"; show >second; cmp first second && echo "the same"
echo "== with a name that the person gave the computer"; fresh; ./takeover-old write root "$FORMER" "$FORMER" MYPC; show | grep -i computer
echo "== a root of this version"; fresh; ./takeover-new write root "$FORMER" Oriel; show
