#!/usr/bin/env bash
# Makes the key that your Oriel is signed with. Once, and for good: Android takes an update of the app only with the same key.
# It asks for a password that you choose. The key and the password stay in ~/.oriel on this computer, which only you can read.
set -euo pipefail
source "$(dirname "$0")/signing.sh"

KEY="$KEY_DIR/oriel.keystore"
if [[ -e "$KEY" || -e "$KEY_FILE" ]]; then
  echo "[key] There is a key already, in $KEY_DIR. It is left as it is."
  exit 1
fi
"$KEYTOOL" -help >/dev/null 2>&1 || { echo "[key] keytool was not found. It comes with Android Studio, and with any JDK." >&2; exit 1; }

echo "Choose a password for the key: at least 12 letters, digits and signs, without spaces."
echo "Nothing is shown while you type."
while :; do
  read -rsp "Password: " PASS; echo
  if [[ ${#PASS} -lt 12 ]]; then echo "That is too short."; continue; fi
  if LC_ALL=C grep -q '[^!-~]' <<<"$PASS"; then echo "Please use only a-z, A-Z, 0-9 and signs such as ! ? - _"; continue; fi
  read -rsp "Once more: " AGAIN; echo
  [[ "$PASS" == "$AGAIN" ]] && break
  echo "The two are not the same."
done

umask 077
mkdir -p "$KEY_DIR"
chmod 700 "$KEY_DIR"
export ORIEL_KS_PASS="$PASS"  # not on a command line, where other programs can see it
"$KEYTOOL" -genkeypair -keystore "$KEY" -storetype PKCS12 -alias oriel -keyalg RSA -keysize 4096 -validity 10950 \
  -dname "CN=Oriel" -storepass:env ORIEL_KS_PASS 2>/dev/null || { rm -f "$KEY"; echo "[key] keytool could not make the key." >&2; exit 1; }
{
  echo "storeFile=$KEY"
  echo "keyAlias=oriel"
  printf 'storePassword=%s\n' "$(printf '%s' "$PASS" | sed 's/\\/\\\\/g')"
} >"$KEY_FILE"

# What was written down has to open the key.
load_key
if [[ "$ORIEL_KS_PASS" != "$PASS" ]] || ! "$KEYTOOL" -list -keystore "$KS" -alias "$KS_ALIAS" -storepass:env ORIEL_KS_PASS >/dev/null 2>&1; then
  rm -f "$KEY" "$KEY_FILE"
  echo "[key] The key could not be opened again, so it was deleted. Please try another password." >&2
  exit 1
fi

export ORIEL_CERT_PASS="$PASS"
echo
echo "[key] Made: $KEY"
echo "[key] Its SHA-256, which everybody may know: $(cert_of "$KEY" oriel)"
echo
echo "Now make a copy of the folder $KEY_DIR somewhere else than on this computer, and write the password"
echo "into your password manager. If both are lost, nobody can update the app any more. Never put them on GitHub."
echo
echo "Next, for a phone that has Oriel already: scripts/switch_key.sh. DO NOT press Run in Android Studio before that:"
echo "it would offer to uninstall the app, which deletes Windows."
