#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
jar="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platforms/android-34/android.jar"
# Keep transient class files out of cloud-synced build directories.
work=$(mktemp -d "${TMPDIR:-/tmp}/essa-check.XXXXXX")
trap 'rm -rf "$work"' EXIT
classes="$work/classes"
mkdir -p "$classes"
javac --release 11 -cp "$jar" -d "$classes" src/{Crew,Pad,RunSave,Breakup,Fight,Gulf,Sundae,District,Hero,StrikeMotion,MarketMotion,FrameClock,MixBus}.java tests/{RelayTest,FightTest,MixTest,GulfTest}.java
java -cp "$classes:$jar" com.familyforce.essa.tv.FightTest
java -cp "$classes:$jar" com.familyforce.essa.tv.RelayTest
java -cp "$classes:$jar" com.familyforce.essa.tv.GulfTest
if [[ "${1:-}" == "--media" ]];then
    stage="$work/media"
    mkdir -p "$stage"
    bash tools/assets.sh "$stage"
    python3 tests/check_stage.py "$stage"
    java -cp "$classes" com.familyforce.essa.tv.MixTest "$stage/assets"
fi
