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

VER=$(sed -nE 's/.*versionName *= *"([^"]+)".*/\1/p' buildSrc/src/main/kotlin/AppVersion.kt | head -1)

# installer packaging is host-bound: each OS builds only its own format
case "$(uname -s)" in
    Linux)                DESK_OS=linux;   DESK_PKG=packageDeb; DESK_EXT=deb ;;
    Darwin)               DESK_OS=macos;   DESK_PKG=packageDmg; DESK_EXT=dmg ;;
    MINGW*|MSYS*|CYGWIN*) DESK_OS=windows; DESK_PKG=packageMsi; DESK_EXT=msi ;;
    *) echo "unsupported host OS: $(uname -s)" >&2; exit 1 ;;
esac

# refuse to clobber published files before spending a build on them
DESTS=()
if [[ "$ANDROID" == "true" ]]; then DESTS+=("publish/android/KanjiDojo-v${VER}-fdroid.apk"); fi
if [[ "$DESKTOP" == "true" ]]; then DESTS+=("publish/${DESK_OS}/KanjiDojo-v${VER}-${DESK_OS}.${DESK_EXT}"); fi
for dest in "${DESTS[@]}"; do
    if [[ -e "$dest" ]]; then
        echo "refusing to overwrite $dest; copy manually if intended" >&2
        exit 1
    fi
done

if [[ "$ANDROID" == "true" ]]; then
    ./gradlew assembleFdroidRelease "${ARGS[@]}"

    APK=app/build/outputs/apk/fdroid/release/app-fdroid-release.apk
    python3 - "$APK" <<'EOF'
import hashlib, sys, zipfile
z = zipfile.ZipFile(sys.argv[1])
asset = next(n for n in z.namelist() if n.endswith('/kanji-dojo-data-base.sql'))
side = next(n for n in z.namelist() if n.endswith('/kanji-dojo-data-base.sha256'))
digest = hashlib.sha256(z.read(asset)).hexdigest()
expect = z.read(side).decode().strip()
assert digest == expect, f'APK asset {digest} != sidecar {expect}'
print(f'APK asset sha256 ok: {digest}')
EOF

    mkdir -p publish/android
    cp "$APK" "publish/android/KanjiDojo-v${VER}-fdroid.apk"
    echo "publish/android/KanjiDojo-v${VER}-fdroid.apk"
fi

if [[ "$DESKTOP" == "true" ]]; then
    ./gradlew ":desktopApp:${DESK_PKG}" "${ARGS[@]}"

    SRCS=(desktopApp/build/compose/binaries/main/"${DESK_EXT}"/*."${DESK_EXT}")
    if [[ ${#SRCS[@]} -ne 1 || ! -e "${SRCS[0]}" ]]; then
        echo "expected exactly one .${DESK_EXT} in desktopApp/build/compose/binaries/main/${DESK_EXT}/" >&2
        exit 1
    fi
    mkdir -p "publish/${DESK_OS}"
    cp "${SRCS[0]}" "publish/${DESK_OS}/KanjiDojo-v${VER}-${DESK_OS}.${DESK_EXT}"
    echo "publish/${DESK_OS}/KanjiDojo-v${VER}-${DESK_OS}.${DESK_EXT}"
fi
