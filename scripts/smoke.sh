#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
ADB="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-/opt/android-sdk}}/platform-tools/adb"
PKG=io.github.arseniishub.kanjidojo.dev
ACT="$PKG/io.github.arseniishub.kanjidojo.presentation.screen.main.FdroidMainActivity"

./gradlew verifyAll :app:assembleFdroidDebug
"$ADB" logcat -c
"$ADB" install -r app/build/outputs/apk/fdroid/debug/app-fdroid-debug.apk
"$ADB" shell am force-stop "$PKG"
"$ADB" shell am start -n "$ACT"
sleep 8

fatal=$("$ADB" logcat -d -s AndroidRuntime:E | grep -c FATAL || true)
echo "FATAL: $fatal"

if [[ "${1:-}" == "--screenshot" ]]; then
    "$ADB" shell screencap -p /sdcard/x.png
    "$ADB" pull /sdcard/x.png /tmp/opencode/kanjidojo_smoke.png
    echo "screenshot: /tmp/opencode/kanjidojo_smoke.png"
fi

[[ "$fatal" == "0" ]]