#!/bin/bash
# In-process game UI tests. Use a disposable preview emulator only.
set -eu
device="${1:?emulator serial}"
[[ "$device" =~ ^emulator-[0-9]+$ ]]
test_device(){ "$ANDROID_HOME/platform-tools/adb" -s "$device" "$@"; }
[[ $(test_device shell getprop ro.kernel.qemu | tr -d '\r') = 1 ]]
probe(){ test_device shell CLASSPATH=/data/local/tmp/ff-probe.dex app_process / com.familyforce.essa.tv.RenderProbe "$@"; }
if [[ -n "${RELEASES:-}" ]];then
    test_device push "$RELEASES" /data/local/tmp/ff-releases.json
    probe updater
fi
for team in 1 4;do probe tour "$team";done
