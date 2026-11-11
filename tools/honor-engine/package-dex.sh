#!/usr/bin/env bash
set -e
APK="${1:?usage: package-dex.sh app-release.apk output.apk}"
OUT="${2:?usage: package-dex.sh app-release.apk output.apk}"
DIR="$(cd "$(dirname "$0")" && pwd)"
cp "$APK" "$OUT.tmp"
(cd "$DIR" && zip -0 -q "$OUT.tmp" classes5.dex)
zipalign -f -p 4 "$OUT.tmp" "$OUT"
rm -f "$OUT.tmp"
