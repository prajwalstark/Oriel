#!/usr/bin/env bash
# Builds the Oriel Android app without Gradle: aapt2, javac, d8, apksigner.
# Packages build/android/pocketnt as lib/arm64-v8a/libpocketnt.so and pntgpu, which draws for it
# with Vulkan, as libpntgpu.so, and pntsound, which has Android's audio, as libpntsound.so,
# and pntsetup, which unpacks the Windows image, as libpntsetup.so. The Windows
# programs of our own, the shell, the graphics driver and the audio library, are
# assets: the app puts them into its root, so an update brings them along. They need zig.
# With --prebuilt it takes the programs and libraries in prebuilt/ (scripts/collect.sh) instead of building them.
# ORIEL_APP_ID=org.oriel.app.test makes an app that can be installed beside the usual one.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
BT="$(ls -d "$SDK"/build-tools/* | sort -V | tail -1)"
PLATFORM="$(ls -d "$SDK"/platforms/android-* | sort -V | tail -1)"
ANDROID_JAR="$PLATFORM/android.jar"
prop() { sed -n "s/^$1=//p" "$ROOT/oriel.properties"; }
if [[ -z "${JAVA_HOME:-}" && -d "/Applications/Android Studio.app/Contents/jbr/Contents/Home" ]]; then
  export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
fi
JAVAC="${JAVA_HOME:+$JAVA_HOME/bin/}javac"

OUT="$ROOT/build-apk"
if [[ "${1:-}" != --prebuilt ]]; then
"$ROOT/scripts/build_kernel.sh"
"$ROOT/scripts/build_core.sh"
if command -v zig >/dev/null; then
  "$ROOT/scripts/build_shell.sh"
  "$ROOT/scripts/build_driver.sh"
else
  echo "[apk] zig is not installed: the shell and the graphics driver are left out unless they are built" >&2
fi
"$ROOT/scripts/collect.sh"
fi
[[ -f "$ROOT/prebuilt/lib/arm64-v8a/libpocketnt.so" ]] || { echo "[apk] nothing in prebuilt/: build without --prebuilt" >&2; exit 1; }

rm -rf "$OUT"
mkdir -p "$OUT/res" "$OUT/classes" "$OUT/dex" "$OUT/apk/lib/arm64-v8a" "$OUT/apk/assets"

ID="${ORIEL_APP_ID:-$(prop applicationId)}"
sed -e "s/<manifest /<manifest package=\"org.oriel.app\" /" -e "s/\${applicationId}/$ID/" "$ROOT/app/AndroidManifest.xml" > "$OUT/AndroidManifest.xml"
"$BT/aapt2" compile --dir "$ROOT/app/res" -o "$OUT/res/compiled.zip"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$ANDROID_JAR" \
  --manifest "$OUT/AndroidManifest.xml" --rename-manifest-package "$ID" --version-name "$(prop versionName)" --version-code "$(prop versionCode)" --replace-version \
  --min-sdk-version "$(prop minSdk)" --target-sdk-version "$(prop targetSdk)" --java "$OUT/gen" \
  $([[ -n "${ORIEL_RELEASE:-}" ]] || echo --debug-mode) \
  "$OUT/res/compiled.zip"

"$JAVAC" --release 17 -nowarn -classpath "$ANDROID_JAR" -d "$OUT/classes" \
  $(find "$ROOT/app/src" "$OUT/gen" -name '*.java')
"$BT/d8" --release --min-api "$(prop minSdk)" --lib "$ANDROID_JAR" --output "$OUT/dex" \
  $(find "$OUT/classes" -name '*.class')
[[ ! -f "$PLATFORM/data/api-versions.xml" ]] ||
  "$ROOT/scripts/check_api.py" "$BT/dexdump" "$PLATFORM/data/api-versions.xml" "$OUT/dex/classes.dex"

cp "$ROOT"/prebuilt/lib/arm64-v8a/*.so "$OUT/apk/lib/arm64-v8a/"
cp "$ROOT"/prebuilt/assets/* "$OUT/apk/assets/"
cp "$OUT/base.apk" "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q -X "$OUT/unsigned.apk" classes.dex)
(cd "$OUT/apk" && zip -q -X -r "$OUT/unsigned.apk" lib assets)

"$BT/zipalign" -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
KS="${ORIEL_KEYSTORE:-$HOME/.android/debug.keystore}"
"$BT/apksigner" sign --ks "$KS" --ks-pass "pass:${ORIEL_KS_PASS:-android}" \
  --out "$OUT/Oriel.apk" "$OUT/aligned.apk"
echo "[apk] $OUT/Oriel.apk"
