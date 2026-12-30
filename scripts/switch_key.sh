#!/usr/bin/env bash
# Moves the Oriel on a phone from the debug key of this computer to your own (scripts/make_key.sh), and keeps Windows and all else in it.
# Once for each phone; the phone is connected as for Android Studio.   scripts/switch_key.sh [SERIAL]
#
# Usually another key means to uninstall the app, with all it has. But Android 9 and later take an update with a new key if the old one
# has signed for it. Android checks that. If it says no, nothing on the phone is changed: this never uninstalls anything.
set -euo pipefail
source "$(dirname "$0")/signing.sh"

ID="$(prop applicationId)"
ADB="$(command -v adb || echo "$SDK/platform-tools/adb")"
OLD="$HOME/.android/debug.keystore"
own_key || { echo "[key] First make your key: scripts/make_key.sh" >&2; exit 1; }
[[ -x "$ADB" ]] || { echo "[key] adb was not found in $SDK/platform-tools" >&2; exit 1; }
[[ -n "$BT" ]] || { echo "[key] No build-tools in $SDK" >&2; exit 1; }
[[ -f "$OLD" ]] || { echo "[key] The debug key is not there: $OLD" >&2; exit 1; }
load_key

# Which phone: the one that has Oriel.
SERIAL="${1:-}"
if [[ -z "$SERIAL" ]]; then
  FOUND=""
  for s in $("$ADB" devices | tr -d '\r' | awk '$2 == "device" {print $1}'); do
    if "$ADB" -s "$s" shell pm path "$ID" </dev/null 2>/dev/null | grep -q '^package:'; then FOUND="$FOUND $s"; fi
  done
  set -- $FOUND
  if [[ $# = 0 ]]; then echo "[key] No connected phone has Oriel. Is it connected, and unlocked?" >&2; exit 1; fi
  if [[ $# -gt 1 ]]; then
    echo "[key] More than one has Oriel. Say which one:" >&2
    for s in "$@"; do echo "  scripts/switch_key.sh $s    $("$ADB" -s "$s" shell getprop ro.product.model </dev/null | tr -d '\r')" >&2; done
    exit 1
  fi
  SERIAL="$1"
fi
on_phone() { "$ADB" -s "$SERIAL" "$@" </dev/null | tr -d '\r'; }
API="$(on_phone shell getprop ro.build.version.sdk)"
echo "[key] Phone: $(on_phone shell getprop ro.product.model), Android API $API"

TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
AT="$(on_phone shell pm path "$ID" | sed -n 's/^package://p' | head -1)"
[[ -n "$AT" ]] || { echo "[key] Oriel is not on this phone." >&2; exit 1; }
on_phone pull "$AT" "$TMP/there.apk" >/dev/null

MINE="$(ORIEL_CERT_PASS="$ORIEL_KS_PASS" cert_of "$KS" "$KS_ALIAS")"
DEBUG="$(ORIEL_CERT_PASS=android cert_of "$OLD" androiddebugkey)"
THERE="$(signer_of "$TMP/there.apk" "$API")"
if [[ "$THERE" == "$MINE" ]]; then echo "[key] This phone has Oriel with your key already. Nothing to do."; exit 0; fi
if [[ -z "$THERE" || "$THERE" != "$DEBUG" ]]; then
  echo "[key] The Oriel on this phone is signed with a key that is not on this computer, so it cannot be switched. Nothing was changed." >&2
  exit 1
fi

echo "[key] Building the app"
"$ROOT/gradlew" -p "$ROOT" --console=plain -q assembleDebug
NEW="$ROOT/app/build/outputs/apk/debug/app-debug.apk"
[[ -f "$NEW" ]] || { echo "[key] Gradle made no $NEW" >&2; exit 1; }

# The old key signs for the new one.
"$BT/apksigner" rotate --out "$TMP/lineage" \
  --old-signer --ks "$OLD" --ks-key-alias androiddebugkey --ks-pass pass:android \
  --new-signer --ks "$KS" --ks-key-alias "$KS_ALIAS" --ks-pass env:ORIEL_KS_PASS
"$BT/apksigner" sign --lineage "$TMP/lineage" --rotation-min-sdk-version 28 --out "$TMP/switch.apk" \
  --ks "$OLD" --ks-key-alias androiddebugkey --ks-pass pass:android \
  --next-signer --ks "$KS" --ks-key-alias "$KS_ALIAS" --ks-pass env:ORIEL_KS_PASS "$NEW"
[[ "$(signer_of "$TMP/switch.apk" "$API")" == "$MINE" ]] || { echo "[key] The app was not signed as it should be. Nothing was changed." >&2; exit 1; }

since() { on_phone shell dumpsys package "$ID" | sed -n 's/.*firstInstallTime=//p' | head -1; }
BEFORE="$(since)"
echo
echo "Shut Windows down in Oriel now if it runs: the update ends it."
read -rp "Press Enter to update the app on the phone, or Ctrl+C to leave it as it is. " _
if ! "$ADB" -s "$SERIAL" install -r -t "$TMP/switch.apk"; then
  echo "[key] Android did not take it. Nothing on the phone was changed, and Windows is still there." >&2
  exit 1
fi
AT="$(on_phone shell pm path "$ID" | sed -n 's/^package://p' | head -1)"
on_phone pull "$AT" "$TMP/after.apk" >/dev/null
[[ "$(signer_of "$TMP/after.apk" "$API")" == "$MINE" ]] || { echo "[key] The phone still shows the old key." >&2; exit 1; }
if [[ "$(since)" != "$BEFORE" ]]; then echo "[key] The phone counts this as a new installation. Look whether Windows is there." >&2; exit 1; fi
echo
echo "[key] Done: the phone has Oriel with your key, as an update of the one that was there. From now on Run in Android Studio works as before."
