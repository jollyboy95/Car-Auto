#!/bin/bash
# Local emulator QA only. Pass a fresh checkout of the same revision used by CI.
set -euo pipefail
cd "$(dirname "$0")/.."
root="${1:?Provide a disposable original upstream checkout}"
python3 connection-test/patch.py "$root"
python3 mac-preview/prepare.py "$root"
cd "$root"
bash gradlew :app:assembleDebug :app:testDebugUnitTest --tests '*AppLinksTest' -Pbetterauto.certs=dev -PcarAutoVersionCode=445 --max-workers=2
sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
"$sdk/build-tools/36.0.0/apksigner" sign --ks "$HOME/.android/debug.keystore" --ks-pass pass:android --out preview.apk app/build/outputs/apk/debug/app-debug-unsigned.apk
adb="$sdk/platform-tools/adb"
"$adb" -s emulator-5572 emu avd name | tr -d '\r' | grep -x CarAutoPlay >/dev/null
"$adb" -s emulator-5572 install --no-incremental -r preview.apk
