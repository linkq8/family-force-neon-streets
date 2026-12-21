#!/bin/bash
set -eu
export JAVA_TOOL_OPTIONS="-XX:ActiveProcessorCount=2 -Xmx512m -XX:+UseSerialGC"
cd "$(dirname "$0")/.."
sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
jar="$sdk/platforms/android-34/android.jar"
bt="$sdk/build-tools/${BUILD_TOOLS:-35.0.0}"
device="${1:?TV emulator}";shift
[[ "$device" =~ ^emulator-[0-9]+$ ]] || exit 1
tv(){ "$sdk/platform-tools/adb" -s "$device" "$@"; }
out="${PROBE_DIR:-$PWD/build/neon}"
mkdir -p "$out"/{probe,classes}
# Old test archives may lack the new Action and Fleet assets, even on the
# emulator. Invalidate both copies when the approved inputs change.
inputs=$(shasum -a 256 tools/assets.sh tools/soundbank.py tests/check_stage.py */SHA256SUMS.txt)
if [[ ! -s "$out/test-data.zip" || "${RESTAGE:-0}" == 1 || ! -f "$out/inputs.sha256" ||
      "$(cat "$out/inputs.sha256")" != "$inputs" ]];then
  rm -f "$out/test-data.zip"
  rm -rf "$out/stage"
  bash tools/assets.sh "$out/stage"
  python3 tests/check_stage.py "$out/stage"
  (cd "$out/stage" && zip -0 -q -r ../test-data.zip assets)
  printf '%s\n' "$inputs" >"$out/inputs.sha256"
fi
local_sum=$(shasum -a 256 "$out/test-data.zip")
remote_sum=$(tv shell sha256sum /data/local/tmp/ff-data.zip 2>/dev/null || true)
if [[ "${RESTAGE:-0}" == 1 || "${remote_sum%% *}" != "${local_sum%% *}" ]];then
    tv push "$out/test-data.zip" /data/local/tmp/ff-data.zip
fi
javac -encoding UTF-8 --release 11 -cp "$jar" -d "$out/classes" src/*.java tests/{GulfTest,RenderProbe,MarketProbe,PanelProbe,IntroProbe,TouchProbe}.java
"$bt/d8" --min-api 29 --lib "$jar" --output "$out/probe" "$out"/classes/com/familyforce/essa/tv/*.class "$out"/classes/com/familyforce/updates/*.class
tv shell rm -f /data/local/tmp/ff-probe.dex
tv push "$out/probe/classes.dex" /data/local/tmp/ff-probe.dex
tv shell 'chmod 444 /data/local/tmp/ff-probe.dex'
if [[ "${1:-}" == intro ]];then
  exec bash tests/intro.sh "$device"
fi
if [[ "${1:-}" == stage ]];then exit 0;fi
if [[ "${1:-}" == panel ]];then
    shift
    exec bash tests/panel.sh "$device" "$@"
fi
if [[ "${1:-}" == market ]]; then
    [[ "$#" == 2 && "$2" =~ ^[1-4]$ ]] || { echo "Usage: $0 emulator-N market PLAYERS (1-4)" >&2; exit 2; }
    dest=$(mktemp -d "$out/market-$2-p.XXXXXX")
    echo "Market evidence: $dest"
    prefix="/data/local/tmp/ff-market$2"
    tv shell rm -f "$prefix"-{clear.png,sound.csv,frames.csv}
    # Preserve measurements even when a performance assertion fails.
    set -o pipefail
    rc=0
    tv shell CLASSPATH=/data/local/tmp/ff-probe.dex app_process / com.familyforce.essa.tv.RenderProbe "$@" 2>&1 | tee "$dest/market.log" || rc=$?
    for part in clear.png frames.csv sound.csv;do
        tv pull "$prefix-$part" "$dest/$part" || rc=1
    done
    exit "$rc"
fi
tv shell CLASSPATH=/data/local/tmp/ff-probe.dex app_process / com.familyforce.essa.tv.RenderProbe "$@"
if [[ "${1:-}" == touch ]];then
    for im in $(tv shell 'ls /data/local/tmp/ff-touch-*.png' | tr -d '\r');do tv pull "$im" "$out"/;done
elif [[ $# == 1 && "$1" != gallery ]];then
for im in home roster team play;do tv pull "/data/local/tmp/ff-$im.png" "$out"/; done
fi
