#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

# --all adds the desktop/JVM targets, translated to -Pdesktop and stripped
# from passthrough: without the property those tasks don't exist at all
PLATFORM=()
ARGS=()
for arg in "$@"; do
    if [[ "$arg" == "--all" ]]; then PLATFORM+=(-Pdesktop); else ARGS+=("$arg"); fi
done

if [[ ${#PLATFORM[@]} -gt 0 ]]; then
    ./gradlew "${PLATFORM[@]}" :app:compileFdroidDebugKotlin :core:compileKotlinJvm :desktopApp:compileKotlinJvm "${ARGS[@]}"
else
    ./gradlew :app:compileFdroidDebugKotlin "${ARGS[@]}"
fi