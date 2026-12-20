#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
./gradlew assembleFdroidRelease "$@"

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

VER=$(sed -nE 's/.*versionName *= *"([^"]+)".*/\1/p' buildSrc/src/main/kotlin/AppVersion.kt | head -1)
DEST="publish/KanjiDojo-v${VER}-fdroid.apk"
if [[ -e "$DEST" ]]; then
    echo "refusing to overwrite $DEST; copy manually if intended" >&2
    exit 1
fi
mkdir -p publish
cp "$APK" "$DEST"
echo "$DEST"