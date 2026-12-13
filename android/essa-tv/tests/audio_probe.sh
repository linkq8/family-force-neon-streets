#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
serial="${1:?isolated emulator serial required}"
[[ "$serial" =~ ^emulator-[0-9]+$ ]] || exit 1
sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
tv(){ "$sdk/platform-tools/adb" -s "$serial" "$@"; }
out="$PWD/build/neon"
mkdir -p "$out"
before=$(tv shell pidof audioserver)
echo "audioserver before $before"
bash tests/probe.sh "$serial" sound quick >"$out/audio-probe.log" 2>&1 &
runner=$!
trap 'tv shell rm -f /data/local/tmp/ff-rec.mp4 >/dev/null 2>&1 || true' EXIT
while kill -0 "$runner" 2>/dev/null;do
  if grep -q 'recording window open' "$out/audio-probe.log";then break;fi
  sleep .5
done
grep -q 'recording window open' "$out/audio-probe.log"
tv shell 'date;screenrecord --size 1280x720 --bit-rate 9000000 --time-limit 12 /data/local/tmp/ff-rec.mp4 && test -s /data/local/tmp/ff-rec.mp4 && ls -l /data/local/tmp/ff-rec.mp4'
wait "$runner"
grep 'PASS' "$out/audio-probe.log"
after=$(tv shell pidof audioserver)
echo "audioserver after $after"
[[ "$before" == "$after" ]]
grep -q 'PASS streaming.*underruns=0 sameOutput=true' "$out/audio-probe.log"
echo "PASS continuous sink and concurrent virtual display recording"
