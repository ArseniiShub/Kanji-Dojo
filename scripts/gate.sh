#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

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
if [[ "$ANDROID" == "true" ]]; then TASKS+=(:app:compileFdroidDebugKotlin); fi
if [[ "$DESKTOP" == "true" ]]; then TASKS+=(:desktopApp:compileKotlinJvm); fi

./gradlew "${TASKS[@]}" "${ARGS[@]}"
