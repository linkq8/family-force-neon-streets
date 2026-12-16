#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
jar="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platforms/android-34/android.jar"
mkdir -p build/check
javac --release 11 -cp "$jar" -d build/check src/{Crew,Pad,Fight,Sundae,District,Hero,StrikeMotion,MarketMotion,FrameClock,MixBus}.java tests/{FightTest,MixTest}.java
java -cp "build/check:$jar" com.familyforce.essa.tv.FightTest
if [[ "${1:-}" == "--media" ]];then
    stage=$(mktemp -d "${TMPDIR:-/tmp}/neon-media.XXXXXX")
    trap 'rm -rf "$stage"' EXIT
    bash tools/assets.sh "$stage"
    python3 tests/check_stage.py "$stage"
    java -cp build/check com.familyforce.essa.tv.MixTest "$stage/assets"
fi
