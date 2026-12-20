#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

# --all adds the desktop/JVM compile targets; stripped from passthrough
ALL=false
ARGS=()
for arg in "$@"; do
    if [[ "$arg" == "--all" ]]; then ALL=true; else ARGS+=("$arg"); fi
done

if [[ "$ALL" == "true" ]]; then
    ./gradlew :app:compileFdroidDebugKotlin :core:compileKotlinJvm :desktopApp:compileKotlinJvm "${ARGS[@]}"
else
    ./gradlew :app:compileFdroidDebugKotlin "${ARGS[@]}"
fi