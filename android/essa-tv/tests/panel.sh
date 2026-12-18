#!/bin/bash
# After tests/probe.sh has staged the DEX and game data, this also allows repeat
# runs without starting javac immediately before measuring the emulator.
set -euo pipefail
cd "$(dirname "$0")/.."
sdk=${ANDROID_HOME:-$HOME/Library/Android/sdk}
device=${1:?emulator serial}
stage=${3:-market}
[[ "$stage" == market || "$stage" == sundae || "$stage" == gulf || "$stage" == ocean || "$stage" == sky || "$stage" == transit || "$stage" == harbor || "$stage" == relay || "$stage" == palace ]] || exit 2
players=${2:?0 for flat, 1-4 for the stage}
[[ "$players" != 0 ]] || stage=2160
[[ "$device" =~ ^emulator-[0-9]+$ && "$players" =~ ^[0-4]$ ]] || exit 2
tv(){ "$sdk/platform-tools/adb" -s "$device" "$@"; }
[[ $(tv shell getprop ro.kernel.qemu | tr -d '\r') = 1 ]] || exit 2
dest=$(mktemp -d "${PROBE_DIR:-$PWD/build/neon}/panel-$players.XXXXXX")
echo "Trace directory $dest"
key="ffpanel$$"
trace="/data/misc/perfetto-traces/$key.trace"
if [[ "${PANEL_DETAIL:-0}" == 1 ]];then
    cp tests/panel.pbtxt "$dest/config.txt"
else
    sed -e '/linux.ftrace/,$d' -e 's/^file_write_period_ms: .*/file_write_period_ms: 150000/' -e 's/^flush_period_ms: .*/flush_period_ms: 150000/' tests/panel.pbtxt >"$dest/config.txt"
fi
tv shell 'rm -f /data/local/tmp/ff-panel.csv /data/local/tmp/ff-panel-sound.csv /data/local/tmp/ff-panel-clear.png'
stop(){ tv shell perfetto --attach="$key" --stop >>"$dest/perfetto.log" 2>&1; }
tv shell perfetto -c - --txt -o "$trace" --detach="$key" <"$dest/config.txt" >"$dest/perfetto.log" 2>&1
trap stop EXIT
rc=0
tv shell CLASSPATH=/data/local/tmp/ff-probe.dex app_process / com.familyforce.essa.tv.RenderProbe panel "$players" "$stage" >"$dest/probe.log" 2>&1 &
pid=$!
source tests/visible.sh
check_window FFMarketPanel "$dest/visibility.txt" || rc=1
wait "$pid" || rc=$?
stop
trap - EXIT
tv pull "$trace" "$dest/display.trace"
tv shell rm -f "$trace"
for file in panel.csv panel-sound.csv panel-clear.png; do
    if [[ "$players" != 0 || "$file" == panel.csv ]];then
        tv pull "/data/local/tmp/ff-$file" "$dest/$file" || rc=1
    fi
done
tail -n 12 "$dest/probe.log"
"${PERFETTO_PYTHON:-python3}" tests/panel_metrics.py "$dest" || rc=1
exit "$rc"
