# For the other scripts, by "source": where the Android tools are, and the key that Oriel is signed with.
#
# The key is not in the project, so that it cannot be published by mistake: scripts/make_key.sh puts it into ~/.oriel, with its password
# in signing.properties beside it. Gradle reads the same file (app/build.gradle.kts).
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
BT="$(ls -d "$SDK"/build-tools/* 2>/dev/null | sort -V | tail -1 || true)"
if [[ -z "${JAVA_HOME:-}" && -d "/Applications/Android Studio.app/Contents/jbr/Contents/Home" ]]; then
  export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
fi
KEYTOOL="${JAVA_HOME:+$JAVA_HOME/bin/}keytool"
KEY_DIR="${ORIEL_KEY_DIR:-$HOME/.oriel}"
KEY_FILE="$KEY_DIR/signing.properties"

prop() { sed -n "s/^$1=//p" "$ROOT/oriel.properties"; }
key_prop() { sed -n "s/^$1=//p" "$KEY_FILE" | sed 's/\\\\/\\/g'; }  # in such a file a backslash is written twice

own_key() { [[ -f "$KEY_FILE" ]]; }

# Sets KS, KS_ALIAS and, for the programs that are started, ORIEL_KS_PASS. Without a key of one's own: the debug key of this computer.
load_key() {
  if own_key; then
    KS="$(key_prop storeFile)" KS_ALIAS="$(key_prop keyAlias)" ORIEL_KS_PASS="$(key_prop storePassword)"
    [[ -f "$KS" ]] || { echo "[key] $KEY_FILE names a key that is not there: $KS" >&2; exit 1; }
  else
    KS="$HOME/.android/debug.keystore" KS_ALIAS=androiddebugkey ORIEL_KS_PASS=android
    [[ -f "$KS" ]] || { echo "[key] no key: run scripts/make_key.sh" >&2; exit 1; }
  fi
  export ORIEL_KS_PASS
}

# The SHA-256 of the certificate that an APK is signed with, on a phone of the given version of Android.
signer_of() { "$BT/apksigner" verify --print-certs --min-sdk-version "${2:-33}" "$1" 2>/dev/null | sed -n 's/.*certificate SHA-256 digest: //p' | head -1 || true; }
# The same of a key.
cert_of() {  # KEYSTORE ALIAS, with the password in ORIEL_CERT_PASS
  "$KEYTOOL" -exportcert -keystore "$1" -alias "$2" -storepass:env ORIEL_CERT_PASS 2>/dev/null | { shasum -a 256 2>/dev/null || sha256sum; } | cut -d' ' -f1 || true
}
