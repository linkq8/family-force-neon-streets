#!/usr/bin/env bash
# Plays the stage through the real game loop without Unity, then optionally draws frames.
#   run.sh check                      whole stage, all heroes and levels, on several screens
#   run.sh shots DIR [size touch hero coop level frames inset dpi]   pictures (needs node + playwright)
# Frames: auto (one picture per kind of event) or from-to/step, for example 0-600/2.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"; out="${PREVIEW_OUT:-$(mktemp -d)}"; res="$here/../../Assets/NeonStreets/Resources"
export DOTNET_CLI_TELEMETRY_OPTOUT=1 DOTNET_NOLOGO=1
dotnet build "$here/Preview.csproj" -c Release -v q -o "$out/bin" "-p:BaseIntermediateOutputPath=$out/obj/" "-p:MSBuildProjectExtensionsPath=$out/obj/" >"$out/build.log" 2>&1 || { cat "$out/build.log"; exit 1; }
if [ "${1:-check}" = check ]; then
  bad=0
  for hero in 0 1; do for coop in 0 1; do for level in 0 1 2 3; do
    dotnet "$out/bin/Preview.dll" "$res" "$out/none" $hero $coop $level 1280x720 0 none | head -1 || bad=1; done; done; done
  # Notched phone, iPad, small 4:3 and an unfolded phone, with touch.
  for s in "2400x1080 90 420" "2796x1290 177 460" "2732x2048 0 264" "1024x768 0 160" "2176x1812 0 374"; do set -- $s
    dotnet "$out/bin/Preview.dll" "$res" "$out/none" 0 0 1 $1 1 none $2 $3 | head -2 || bad=1; done
  [ $bad = 0 ] && echo "PREVIEW PASS" || { echo "PREVIEW FAIL"; exit 1; }
else
  dir="$2"; size="${3:-1280x720}"; touch="${4:-0}"; hero="${5:-0}"; coop="${6:-0}"; level="${7:-1}"; frames="${8:-auto}"; inset="${9:-0}"; dpi="${10:-0}"
  rm -rf "$out/frames"; dotnet "$out/bin/Preview.dll" "$res" "$out/frames" "$hero" "$coop" "$level" "$size" "$touch" "$frames" "$inset" "$dpi" || true
  [ -d "$out/node_modules/three" ] || npm --prefix "$out" i three@0.170.0 --no-audit --no-fund >/dev/null
  export NODE_PATH="$(npm root -g)"; n="${PREVIEW_SHARDS:-2}"; pids=()
  for ((i=0;i<n;i++)); do node "$here/view.js" "$out/node_modules/three/build/three.module.js" "$out/frames" "$dir" "${PREVIEW_SCALE:-1}" $i $n & pids+=($!); done
  for p in "${pids[@]}"; do wait "$p"; done
fi
