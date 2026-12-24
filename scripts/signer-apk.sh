#!/usr/bin/env bash
# Signe un APK avec la clé officielle Kokot en gardant la preuve de filiation avec l'ancienne clé :
# Android 9 et plus voient la clé officielle, Android 8 garde l'ancienne, et les mises à jour
# s'installent par-dessus l'app existante.
# Usage : signer-apk.sh app.apk ancienne.keystore alias_ancien officielle.keystore filiation.bin
# Mots de passe lus dans OLD_STORE_PASS, OLD_KEY_PASS et OFFICIAL_PASS.
set -euo pipefail
APK="$1"; OLD_KS="$2"; OLD_ALIAS="$3"; NEW_KS="$4"; LINEAGE="$5"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
JAR="$(ls "$SDK"/build-tools/*/lib/apksigner.jar | sort -V | tail -1)"
signer() { java -jar "$JAR" "$@"; }

signer sign --rotation-min-sdk-version 28 --lineage "$LINEAGE" --v4-signing-enabled false \
  --ks "$OLD_KS" --ks-key-alias "$OLD_ALIAS" --ks-pass env:OLD_STORE_PASS --key-pass env:OLD_KEY_PASS \
  --next-signer --ks "$NEW_KS" --ks-key-alias kokot --ks-pass env:OFFICIAL_PASS \
  "$APK"

CERT="$(signer verify --min-sdk-version 28 --print-certs "$APK")"
echo "$CERT" | grep -E "DN|SHA-256" || true
if ! echo "$CERT" | grep "certificate DN" | grep -q "CN=Kokot"; then
  echo "L'APK n'est pas signé avec la clé officielle Kokot." >&2; exit 1
fi
signer verify --min-sdk-version 26 "$APK"
