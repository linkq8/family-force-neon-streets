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
cp Neon/{market,shadow,hit,Home,Calm,Strike}.png "$out/assets/"
cp "$app"/assets/backgrounds/panoramas/stage_{market,transit,harbor,palace}.png "$out/assets/"
cp "$app"/assets/enemies/{rail_runner,signal_warden,railmaster_9,cargo_loader,dock_crusher,tidebreaker,palace_sentinel,vox_avatar,shadow_prime}_anim.png "$out/assets/"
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
for name in menu stage_market stage_transit stage_harbor stage_palace boss; do
    ffmpeg -v error -nostdin -y -i "Soundtrack/$name.ogg" -ar 48000 -ac 2 -f s16le "$out/assets/$name.pcm"
done
(cd Sundae && shasum -a 256 -c SHA256SUMS.txt)
mkdir -p "$out/assets/Sundae"
ffmpeg -v error -nostdin -y -i Cinematic/opening.mp4 -vn -t 21 -ar 48000 -ac 2 -f s16le "$out/assets/Sundae/opening.pcm"
cp Sundae/{rapids,throne,cherry,scoop,palm,twin}.png "$out/assets/Sundae/"
cp Sundae/promenade.png "$out/assets/stage_sundae.png"
ffmpeg -v error -nostdin -y -i Sundae/Sugar-Rush.mp3 -ar 48000 -ac 2 -f s16le "$out/assets/stage_sundae.pcm"
ffmpeg -v error -nostdin -y -i Sundae/Twin-Reactor.mp3 -ar 48000 -ac 2 -f s16le "$out/assets/boss_sundae.pcm"

python3 tools/reactor.py "$out/assets/Sundae"
