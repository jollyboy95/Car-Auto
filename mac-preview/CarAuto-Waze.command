#!/bin/bash
set -euo pipefail
export ANDROID_HOME="$HOME/Library/Android/sdk"
base="$HOME/Library/Application Support/CarAutoPreview"
cd "$base/AndroidAuto"
serial=emulator-5572
device() { "$ANDROID_HOME/platform-tools/adb" -s "$serial" "$@"; }
if ! device get-state 2>/dev/null |grep -q device; then
    echo "Starting the CarAutoPlay emulator..."
    if ! launchctl print "gui/$(id -u)/com.carauto.playtest" 2>/dev/null | grep -q 'state = running'; then
        launchctl bootout "gui/$(id -u)/com.carauto.playtest" 2>/dev/null || true
        launchctl bootstrap "gui/$(id -u)" "$base/playtest.plist"
    fi
fi
for i in {1..100}; do
    if [[ "$(device shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == 1 ]]; then break; fi
    sleep 1
done
device emu avd name | head -1 | tr -d '\r' | grep -qx CarAutoPlay || { echo "The test emulator is unavailable."; exit 1; }
if ! device shell dumpsys display | grep -F 'mBaseDisplayInfo=DisplayInfo{"Emulator 2D Display"' >/dev/null; then
    device emu multidisplay add 1 1280 720 160 0
    sleep 3
fi
device shell input -d 0 keyevent KEYCODE_WAKEUP
device shell wm dismiss-keyguard
device emu geo fix 151.2093 -33.8688
echo "On the phone display, choose Share navigation, A single app, Start, then Waze."
echo "On the dashboard, choose Enable Waze taps. Keep Waze visible on the phone."
echo "Use Stop sharing when finished."
device shell am start --display 0 -n com.carauto.wazepreview/com.simoneluconi.betterauto.WazePreview
