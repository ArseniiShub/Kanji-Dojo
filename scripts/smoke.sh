#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
ADB="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-/opt/android-sdk}}/platform-tools/adb"
PKG=io.github.arseniishub.kanjidojo.dev
ACT="$PKG/io.github.arseniishub.kanjidojo.presentation.screen.main.FdroidMainActivity"

# --all adds desktop/JVM verification, translated to -Pdesktop and stripped
PLATFORM=()
ARGS=()
for arg in "$@"; do
    if [[ "$arg" == "--all" ]]; then PLATFORM+=(-Pdesktop); else ARGS+=("$arg"); fi
done

./gradlew verifyAll :app:assembleFdroidDebug "${PLATFORM[@]}" "${ARGS[@]}"
"$ADB" logcat -c
"$ADB" install -r app/build/outputs/apk/fdroid/debug/app-fdroid-debug.apk
"$ADB" shell am force-stop "$PKG"
"$ADB" shell am start -n "$ACT"
sleep 8

fatal=$("$ADB" logcat -d -s AndroidRuntime:E | grep -c FATAL || true)
echo "FATAL: $fatal"

"$ADB" shell screencap -p /sdcard/x.png
"$ADB" pull /sdcard/x.png /tmp/opencode/kanjidojo_smoke.png
echo "screenshot: /tmp/opencode/kanjidojo_smoke.png"

[[ "$fatal" == "0" ]]