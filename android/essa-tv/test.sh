#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
jar="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platforms/android-34/android.jar"
# Keep transient class files out of cloud-synced build directories.
work=$(mktemp -d "${TMPDIR:-/tmp}/essa-check.XXXXXX")
trap 'rm -rf "$work"' EXIT
classes="$work/classes"
mkdir -p "$classes"
javac --release 11 -cp "$jar" -d "$classes" src/{Bazaar,Crew,Pad,RunSave,Breakup,Fight,Gulf,FleetPose,FleetKeys,Sundae,RobotRig,District,Hero,StrikeMotion,MarketMotion,Stride,Footwork,ScoreAhead,OutputCadence,FrameClock,MixBus}.java tests/{BazaarTest,ScoreAheadTest,WalkTest,FootworkTest,OutputTimingTest,RelayTest,FightTest,MixTest,GulfTest,FleetPoseTest,Runtime38Test,RobotRigTest}.java
java -cp "$classes:$jar" com.familyforce.essa.tv.ScoreAheadTest
java -cp "$classes:$jar" com.familyforce.essa.tv.WalkTest
java -cp "$classes:$jar" com.familyforce.essa.tv.FootworkTest
java -cp "$classes:$jar" com.familyforce.essa.tv.OutputTimingTest
java -cp "$classes:$jar" com.familyforce.essa.tv.FightTest
java -cp "$classes:$jar" com.familyforce.essa.tv.RelayTest
java -cp "$classes:$jar" com.familyforce.essa.tv.GulfTest
java -cp "$classes:$jar" com.familyforce.essa.tv.FleetPoseTest
java -cp "$classes:$jar" com.familyforce.essa.tv.Runtime38Test
java -cp "$classes:$jar" com.familyforce.essa.tv.RobotRigTest
java -cp "$classes:$jar" com.familyforce.essa.tv.BazaarTest
if [[ "${1:-}" == "--media" ]];then
    stage="$work/media"
    mkdir -p "$stage"
    bash tools/assets.sh "$stage"
    python3 tests/check_stage.py "$stage"
    java -cp "$classes" com.familyforce.essa.tv.MixTest "$stage/assets"
fi
