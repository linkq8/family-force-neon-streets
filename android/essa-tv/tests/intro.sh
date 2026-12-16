#!/bin/bash
# Reuse the staged probe and PCM, like tests/panel.sh, without compiling during a timing run.
set -eu
cd "$(dirname "$0")/.."
sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
device="${1:?TV emulator}"
[[ "$device" =~ ^emulator-[0-9]+$ ]] || exit 1
tv(){ "$sdk/platform-tools/adb" -s "$device" "$@"; }
out="${PROBE_DIR:-$PWD/build/neon}"
tv push Cinematic/opening.mp4 /sdcard/Movies/ff-opening.mp4
dest=$(mktemp -d "$out/intro.XXXXXX")
echo "Opening evidence $dest"
key="ffintro$$"
trace="/data/misc/perfetto-traces/$key.trace"
sed -e 's/^file_write_period_ms: .*/file_write_period_ms: 150000/' -e 's/^flush_period_ms: .*/flush_period_ms: 150000/' -e '/ftrace_events/d' -e 's/categories: "view"/categories: "video"/' -e '/categories: "dalvik"/d' tests/panel.pbtxt >"$dest/config.txt"
tv shell perfetto -c - --txt -o "$trace" --detach="$key" <"$dest/config.txt" >"$dest/perfetto.log" 2>&1
stop(){ tv shell perfetto --attach="$key" --stop >>"$dest/perfetto.log" 2>&1; }
trap stop EXIT
rc=0
tv shell CLASSPATH=/data/local/tmp/ff-probe.dex app_process / com.familyforce.essa.tv.RenderProbe intro >"$dest/opening.log" 2>&1 &
pid=$!
source tests/visible.sh
check_window FFIntroProbe "$dest/visibility.txt" || rc=1
wait "$pid" || rc=$?
stop
trap - EXIT
tv pull "$trace" "$dest/opening.trace"
tv shell rm -f "$trace" /sdcard/Movies/ff-opening.mp4
cat "$dest/opening.log"
"${PERFETTO_PYTHON:-python3}" tests/intro_metrics.py "$dest" || rc=1
exit "$rc"
