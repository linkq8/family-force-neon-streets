#!/usr/bin/env bash
# Proves that the C# combat core fights exactly like Neon 2.7.0's Java core.
# Needs a JDK (11+) and the .NET 8 SDK. Everything is built outside the repository.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
java_src="$here/../../../android/essa-tv/src"
out="${PARITY_OUT:-$(mktemp -d)}"
export DOTNET_CLI_TELEMETRY_OPTOUT=1 DOTNET_NOLOGO=1
mkdir -p "$out/java"
( cd "$java_src" && javac --release 11 -nowarn -encoding UTF-8 -d "$out/java" Fight.java Bazaar.java Breakup.java Hero.java \
    District.java MarketMotion.java Gulf.java Sundae.java FleetPose.java FleetKeys.java "$here/Parity.java" )
dotnet build "$here/Parity.csproj" -c Release -v q -o "$out/cs" \
  "-p:BaseIntermediateOutputPath=$out/obj/" "-p:MSBuildProjectExtensionsPath=$out/obj/" >"$out/build.log" 2>&1 \
  || { cat "$out/build.log"; exit 1; }
dotnet "$out/cs/Parity.dll" fields "$out/fields.txt"
shards="${PARITY_SHARDS:-$(nproc)}"
shard(){
  java -cp "$out/java" com.familyforce.essa.tv.Parity "$out/fields.txt" "$out/java$1.bin" "$1" "$shards" 2>/dev/null
  dotnet "$out/cs/Parity.dll" run "$out/java$1.bin" "$1" "$shards"
}
pids=()
for ((i=0;i<shards;i++)); do shard "$i" >"$out/shard$i.txt" 2>&1 & pids+=($!); done
failed=0
for p in "${pids[@]}"; do wait "$p" || failed=1; done
grep -hv '^idle' "$out"/shard*.txt
if [ "$failed" = 1 ]; then
  bad="$(grep -hm1 'PARITY FAIL' "$out"/shard*.txt | head -1)"
  c="$(sed -n 's/.*case=\([0-9]*\).*/\1/p' <<<"$bad")"; t="$(sed -n 's/.*tick=\([0-9]*\).*/\1/p' <<<"$bad")"
  if [ -n "$t" ]; then
    java -cp "$out/java" com.familyforce.essa.tv.Parity "$out/fields.txt" "$out/x.bin" "$c" "$t" dump >"$out/a.txt" 2>/dev/null
    dotnet "$out/cs/Parity.dll" dump "$c" "$t" >"$out/b.txt"
    echo "< java   > c#"; diff "$out/a.txt" "$out/b.txt" | head -40 || true
  fi
  exit 1
fi
echo "Never exercised by the bot: $(grep -h '^idle' "$out"/shard*.txt | sort | uniq -c | awk -v n="$shards" '$1==n{print $3}' | tr '\n' ' ')"
echo "PARITY PASS (all $shards shards)"
