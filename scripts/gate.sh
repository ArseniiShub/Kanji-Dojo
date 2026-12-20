#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
./gradlew :app:compileFdroidDebugKotlin :core:compileKotlinJvm :desktopApp:compileKotlinJvm "$@"