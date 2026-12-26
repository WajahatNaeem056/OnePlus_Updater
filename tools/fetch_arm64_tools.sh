#!/usr/bin/env bash
# Downloads otaripper, lpmake and aria2c for Android (arm64), checks SHA-256 and puts them in jniLibs.
# Needs: curl, unzip, sha256sum.   Usage: bash tools/fetch_arm64_tools.sh
set -euo pipefail
cd "$(dirname "$0")/.."

OTARIPPER_URL="https://github.com/syedinsaf/otaripper/releases/download/v3.5.0/otaripper-3.5.0-android-arm64.zip"
OTARIPPER_SHA256="5687136a4cbbf9930176397628381136f0fedfc58e0c405fceb881aee807587f"   # 'otaripper' inside the zip
LPMAKE_URL="https://raw.githubusercontent.com/ColdWindScholar/MIO-KITCHEN-SOURCE/1c358da192c2ee71a4034f9a3525333cf1e4989b/bin/Android/aarch64/lpmake"
LPMAKE_SHA256="76e499bbd7c5048e1bf04a4f6d89b89f86162d278ba31ca003b00ba269c2782b"
# aria2 1.37.0 official Android build (GPL-2.0), used by Extract > Download.
ARIA2_URL="https://github.com/aria2/aria2/releases/download/release-1.37.0/aria2-1.37.0-aarch64-linux-android-build1.zip"
ARIA2_SHA256="9397aac0de54c8c15b8166486eb80bfe27937bd6d6b6af4bb8383b155213bec1"   # 'aria2c' inside the zip

JNI=app/src/main/jniLibs/arm64-v8a
LIC=app/src/main/assets/licenses
TMP="$(mktemp -d)"; trap 'rm -rf "$TMP"' EXIT
mkdir -p "$JNI" "$LIC"

check() { echo "$2  $1" | sha256sum -c - >/dev/null || { echo "SHA-256 mismatch: $1" >&2; exit 1; }; }

curl -fsSL --retry 3 -o "$TMP/otaripper.zip" "$OTARIPPER_URL"
unzip -q -o "$TMP/otaripper.zip" -d "$TMP/ota"
check "$TMP/ota/otaripper" "$OTARIPPER_SHA256"
# Android apps can only execute lib*.so files from nativeLibraryDir.
install -m 755 "$TMP/ota/otaripper" "$JNI/libotaripper.so"
cp "$TMP/ota/LICENSE" "$LIC/otaripper-LICENSE.txt"

curl -fsSL --retry 3 -o "$TMP/lpmake" "$LPMAKE_URL"
check "$TMP/lpmake" "$LPMAKE_SHA256"
install -m 755 "$TMP/lpmake" "$JNI/liblpmake.so"

curl -fsSL --retry 3 -o "$TMP/aria2.zip" "$ARIA2_URL"
unzip -q -o -j "$TMP/aria2.zip" -d "$TMP/aria2"
check "$TMP/aria2/aria2c" "$ARIA2_SHA256"
install -m 755 "$TMP/aria2/aria2c" "$JNI/libaria2c.so"
cp "$TMP/aria2/COPYING" "$LIC/aria2-COPYING.txt"

cp LICENSE THIRD-PARTY-NOTICES.md "$LIC/"

echo "Done: $(ls "$JNI" | tr '\n' ' ')"
