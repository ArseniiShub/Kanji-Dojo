#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
ADB="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-/opt/android-sdk}}/platform-tools/adb"
PKG=io.github.arseniishub.kanjidojo.dev
ACT="$PKG/io.github.arseniishub.kanjidojo.presentation.screen.main.FdroidMainActivity"

# --android/--desktop/--all select platforms (default: Android); stripped so
# Gradle never sees them, other args pass through
ANDROID=false
DESKTOP=false
ARGS=()
for arg in "$@"; do
    case "$arg" in
        --android) ANDROID=true ;;
        --desktop) DESKTOP=true ;;
        --all) ANDROID=true; DESKTOP=true ;;
        *) ARGS+=("$arg") ;;
    esac
done
if [[ "$ANDROID" == "false" && "$DESKTOP" == "false" ]]; then ANDROID=true; fi

TASKS=()
if [[ "$ANDROID" == "true" ]]; then TASKS+=(verifyAndroid :app:assembleFdroidDebug); fi
if [[ "$DESKTOP" == "true" ]]; then TASKS+=(verifyDesktop); fi
./gradlew "${TASKS[@]}" "${ARGS[@]}"

# the emulator part is Android-only — the desktop app can't run on it
if [[ "$ANDROID" != "true" ]]; then
    echo "desktop: verification only, no emulator checks"
    exit 0
fi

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