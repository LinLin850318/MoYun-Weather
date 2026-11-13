#!/bin/sh
set -e
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
APK="$ROOT/../MoYun-Weather-v2.10.0-xiaomi-unsigned.apk"
ALIGNED="$ROOT/../MoYun-Weather-v2.10.0-xiaomi-aligned.apk"
SIGNED="$ROOT/../MoYun-Weather-v2.10.0-signedRelease.apk"
cp "$ROOT/app/build/outputs/apk/release/app-release.apk" "$APK"
rm -rf /tmp/moyun-xiaomi-dex && mkdir -p /tmp/moyun-xiaomi-dex
cp "$ROOT/tools/xiaomi-engine/classes6.dex" /tmp/moyun-xiaomi-dex/
cp "$ROOT/tools/xiaomi-engine/classes7.dex" /tmp/moyun-xiaomi-dex/
(cd /tmp/moyun-xiaomi-dex && zip -0 "$APK" classes6.dex classes7.dex >/dev/null)
BT=/home/user/Doubao/chats/38446150607730434/work/tools/android-sdk/build-tools/35.0.0
"$BT/zipalign" -f -p 4 "$APK" "$ALIGNED"
rm -f "$SIGNED"
"$BT/apksigner" sign --ks "$ROOT/MOYUN.jks" --ks-pass pass:'DLAM For 2026' --key-pass pass:'DLAM For 2026' --ks-key-alias 'moyun by dlam' --out "$SIGNED" "$ALIGNED"
"$BT/apksigner" verify --print-certs "$SIGNED" | head -4
ls -l "$SIGNED"
sha256sum "$SIGNED"
