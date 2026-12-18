#!/bin/bash
# Android TV and touchscreen phones. Keep the existing certificate for in-place updates. Package only the explicit game assets below.
set -euo pipefail
cd "$(dirname "$0")"
sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
tools="$sdk/build-tools/${BUILD_TOOLS:-35.0.0}"
jar="$sdk/platforms/android-34/android.jar"
mkdir -p build
out=$(mktemp -d "$PWD/build/work.XXXXXX")
trap 'rm -rf "$out"' EXIT
mkdir -p "$out"/{classes,dex}
bash tools/assets.sh "$out"
python3 tests/check_stage.py "$out"
"$tools/aapt2" compile --dir "$out/res" -o "$out/resources.zip"
"$tools/aapt2" link -I "$jar" --manifest AndroidManifest.xml -A "$out/assets" -0 mp4 -0 pcm -0 wav -o "$out/base.apk" "$out/resources.zip"
javac --release 11 -encoding UTF-8 -cp "$jar" -d "$out/classes" src/*.java
"$tools/d8" --min-api 26 --lib "$jar" --output "$out/dex" "$out"/classes/com/familyforce/essa/tv/*.class "$out"/classes/com/familyforce/updates/*.class
(cd "$out/dex" && zip -q -0 "$out/base.apk" classes.dex)
"$tools/zipalign" -f 4 "$out/base.apk" "$out/align.apk"
key="$HOME/.android/debug.keystore"
if [[ ! -e "$key" ]]; then key="$PWD/build/debug.keystore"; fi
[[ -f "$key" ]] || { echo "Existing TV update key required" >&2; exit 1; }
apk=build/FamilyForce-Neon-2.6.0.apk
"$tools/apksigner" sign --ks "$key" --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android --out "$apk" "$out/align.apk"
"$tools/apksigner" verify "$apk"
shasum -a 256 "$apk"
