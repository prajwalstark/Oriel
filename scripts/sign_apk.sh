#!/usr/bin/env bash
# Makes the APK to give to others: release/Oriel-VERSION.apk, signed with your key (scripts/make_key.sh). It cannot be debugged.
#
#   scripts/sign_apk.sh              builds everything
#   scripts/sign_apk.sh --prebuilt   only the app, with prebuilt/ as it is
#
# On GitHub it belongs to a release with the tag vVERSION, under this name: there the app looks for new versions.
set -euo pipefail
source "$(dirname "$0")/signing.sh"
own_key || { echo "[key] First make your key: scripts/make_key.sh" >&2; exit 1; }
load_key

ORIEL_RELEASE=1 "$ROOT/scripts/build_apk.sh" "$@"
IN="$ROOT/build-apk/Oriel.apk" OUT="$ROOT/release/Oriel-$(prop versionName).apk"
if "$BT/aapt2" dump badging "$IN" | grep -q application-debuggable; then echo "[key] This is a debug build." >&2; exit 1; fi
[[ "$(signer_of "$IN")" == "$(ORIEL_CERT_PASS="$ORIEL_KS_PASS" cert_of "$KS" "$KS_ALIAS")" ]] || { echo "[key] It is not signed with your key." >&2; exit 1; }
mkdir -p "$ROOT/release"
cp "$IN" "$OUT"
echo "[key] $OUT"
