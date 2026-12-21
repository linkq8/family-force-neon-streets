#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
out=${1:?staging directory}
app=../app/src/main
shasum -a 256 -c Neon/SHA256SUMS.txt
mkdir -p "$out"/{assets/Redraw,res}
cp -R res/. "$out/res/"
mkdir -p "$out/assets/Heroes" "$out/assets/Strikes"
(cd Strikes && shasum -a 256 -c SHA256SUMS.txt)
while read -r digest file; do
    [[ "$file" == Adam-* ]] && continue
    cp "Strikes/$file" "$out/assets/Strikes/"
done < Strikes/SHA256SUMS.txt
(cd Heroes && shasum -a 256 -c SHA256SUMS.txt)
mkdir -p "$out/assets/Royal"
(cd Royal && shasum -a 256 -c SHA256SUMS.txt)
while read -r digest file; do
    [[ "$file" == Adam-* ]] || continue
    cp "Royal/$file" "$out/assets/Royal/"
done < Royal/SHA256SUMS.txt
cp Heroes/{Shaikha,Sulaiman}-{key,skills,walk,opposite}-v1.png "$out/assets/Heroes/"
cp Heroes/Sulaiman-{left,skillsLeft,walkLeft,oppositeLeft}-v1.png "$out/assets/Heroes/"
(cd Redraw && shasum -a 256 -c SHA256SUMS.txt)
while read -r digest file; do
    [[ "$file" == Essa-* ]] || continue
    cp "Redraw/$file" "$out/assets/Redraw/"
done < Redraw/SHA256SUMS.txt
cp Neon/{market,Home,Calm,Strike}.png "$out/assets/"
cp "$app"/assets/backgrounds/panoramas/stage_{market,transit,harbor,palace}.png "$out/assets/"
(cd Relay && shasum -a 256 -c SHA256SUMS.txt)
mkdir -p "$out/assets/Relay"
while read -r digest name;do cp "Relay/$name" "$out/assets/Relay/";done < Relay/SHA256SUMS.txt
(cd Encore && shasum -a 256 -c SHA256SUMS.txt)
mkdir -p "$out"/{assets/Encore,res/raw}
cp Cinematic/opening.mp4 "$out/res/raw/opening.mp4"
while read -r digest file; do
    [[ "$file" == Family-Arcade-* ]] && continue
    cp "Encore/$file" "$out/assets/Encore/"
done < Encore/SHA256SUMS.txt
mkdir -p "$out/assets/Likeness"
(cd Likeness && shasum -a 256 -c SHA256SUMS.txt)
while read -r digest file; do
    [[ "$file" == Promenade-* ]] && continue
    cp "Likeness/$file" "$out/assets/Likeness/"
done < Likeness/SHA256SUMS.txt
python3 tools/soundbank.py "$out/assets"
for fx in move confirm; do cmp "Soundtrack/$fx.wav" "$out/assets/$fx.wav"; done
# Decode the approved loops once. No device codecs or track creation during play.
(cd Score && shasum -a 256 -c SHA256SUMS.txt)
mkdir -p "$out/assets/Score"
for pair in menu:menu stage_market:neon stage_transit:transit stage_harbor:harbor stage_palace:palace boss:warden stage_sundae:sugar boss_sundae:twin stage_gulf:gulf boss_gulf:convoy win:win loss:loss; do
    file=${pair%:*}
    song=${pair#*:}
    ffmpeg -v error -nostdin -y -i "Score/$song.mp3" -ar 48000 -ac 2 -f s16le "$out/assets/$file.pcm"
    if [[ -f "Score/${song}Heat.mp3" ]];then
        ffmpeg -v error -nostdin -y -i "Score/${song}Heat.mp3" -ar 48000 -ac 1 -f s16le "$out/assets/Score/$file.pcm"
    fi
done
(cd Sundae && shasum -a 256 -c SHA256SUMS.txt)
mkdir -p "$out/assets/Sundae"
ffmpeg -v error -nostdin -y -i Cinematic/opening.mp4 -vn -t 21 -ar 48000 -ac 2 -f s16le "$out/assets/Sundae/opening.pcm"
cp Sundae/{rapids,throne,cherry,scoop,palm,twin}.png "$out/assets/Sundae/"
cp Sundae/promenade.png "$out/assets/stage_sundae.png"

(cd Gulf && shasum -a 256 -c SHA256SUMS.txt)
mkdir -p "$out/assets/Gulf"
cp Gulf/{Essa,Adam,Shaikha,Sulaiman,convoy}.png Gulf/*.wav "$out/assets/Gulf/"
cp Gulf/coast.png "$out/assets/stage_gulf.png"

# Reviewed encore18 campaign only. Leave the harbour pilot out of release assets.
(cd Districts && shasum -a 256 -c SHA256SUMS.txt)
mkdir -p "$out/assets/Districts"
cp Districts/night.png Districts/pad.png "$out/assets/Districts/"
for i in 0 1 2 3;do
    ffmpeg -nostdin -y -v error -i "Districts/call$i.mp3" -map_metadata -1 -ar 32000 -ac 1 -c:a pcm_s16le -fflags +bitexact "$out/assets/Districts/call$i.wav"
done

# Keep the reviewed fleet sprite sheets byte-identical in the Android package.
(cd Fleet && shasum -a 256 -c SHA256SUMS.txt)
mkdir -p "$out/assets/Fleet"
cp Fleet/{breakwater-v3,lagoon-v2,vector-v6,aurora-v3,gem21}.png "$out/assets/Fleet/"
cp Fleet/horizon-v1.png "$out/assets/stage_ocean.png"
for pair in stage_ocean:Ocean-Rush stage_sky:Sky-Strike;do
    ffmpeg -v error -nostdin -y -i "Fleet/${pair#*:}.mp3" -ar 48000 -ac 2 -f s16le "$out/assets/${pair%:*}.pcm"
done
cp Fleet/storm20.png "$out/assets/stage_relay.png"

# Reviewed combat windows and original fleet pages. Never package preview candidates.
(cd Action && shasum -a 256 -c SHA256SUMS.txt)
mkdir -p "$out/assets/Action"
cp Action/{harbor,palace,relay,transit}-{fall,guard,hit,wind}.png Action/windows.txt "$out/assets/Action/"
cp Fleet/{sea04,gust02,fort03,surf02,air02,twin19,twin20}.png "$out/assets/Fleet/"

# Only the reviewed market pages, their windows and the eight approved cues.
(cd Bazaar && shasum -a 256 -c SHA256SUMS.txt)
mkdir -p "$out/assets/Bazaar"
cp Bazaar/{arms01,street01,block05,crowd02}.png Bazaar/sprites.txt Bazaar/fx{1..8}.wav "$out/assets/Bazaar/"
