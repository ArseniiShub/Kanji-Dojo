#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
# -PkanjiDojoAndroidOnly drops the JVM targets from the build — requesting
# them anyway fails task resolution
if [[ " $* " == *" -PkanjiDojoAndroidOnly"* ]]; then
    ./gradlew :app:compileFdroidDebugKotlin "$@"
else
    ./gradlew :app:compileFdroidDebugKotlin :core:compileKotlinJvm :desktopApp:compileKotlinJvm "$@"
fi