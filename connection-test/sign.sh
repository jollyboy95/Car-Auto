#!/usr/bin/env bash
set -euo pipefail
for name in CAR_AUTO_KEYSTORE_BASE64 CAR_AUTO_STORE_PASSWORD CAR_AUTO_KEY_ALIAS CAR_AUTO_KEY_PASSWORD; do
  if [[ -z "${!name:-}" ]]; then
    echo "Missing required signing secret: $name" >&2
    exit 1
  fi
done
umask 077
key=$(mktemp "$RUNNER_TEMP/car-auto.XXXXXXXX")
trap 'rm -f "$key"' EXIT
printf '%s' "$CAR_AUTO_KEYSTORE_BASE64" | base64 --decode > "$key"
unset CAR_AUTO_KEYSTORE_BASE64
bt=$(find "$ANDROID_HOME/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -1)
apk=output/Car-Auto-connection-test.apk
"$bt/apksigner" sign --ks "$key" --ks-key-alias "$CAR_AUTO_KEY_ALIAS" \
  --ks-pass env:CAR_AUTO_STORE_PASSWORD --key-pass env:CAR_AUTO_KEY_PASSWORD \
  --v4-signing-enabled false --out "$apk" upstream/app/build/outputs/apk/debug/*-unsigned.apk
expected=$(keytool -exportcert -keystore "$key" -alias "$CAR_AUTO_KEY_ALIAS" \
  -storepass:env CAR_AUTO_STORE_PASSWORD | sha256sum | cut -d' ' -f1)
report=$("$bt/apksigner" verify --verbose --print-certs "$apk")
grep -Fx "Signer #1 certificate SHA-256 digest: $expected" <<< "$report"
grep -Fx 'Number of signers: 1' <<< "$report"
package=$("$bt/aapt" dump badging "$apk" | grep '^package:')
echo "$package"
[[ "$package" == "package: name='com.carauto.connectiontest' versionCode='$VERSION_CODE' "* ]]
