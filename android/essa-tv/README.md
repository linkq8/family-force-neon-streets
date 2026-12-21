# Family Force • Heroes on Android TV

**Neon · Nine-stage campaign 2.7.0 · Android TV and touchscreen phones · 1–4 local players.** This source tree targets the existing offline package `com.familyforce.essa.tv`. The approved title and both focus states are in `Neon/`. The HUD uses crops from the calm lineup. The stage and combat art keep their original files. Android selects the FF launcher mark and banner from `res/` using television and density qualifiers.

The opening presents the approved 720p mix B at 60 fps. Native video playback owns the screen until completion or skip. Game frames, audio preparation and art loading resume afterwards. The art worker prepares the cast, enemy sheets and scenery before stage selection to avoid decoding PNGs during stage transitions. Combat runs on a 60 Hz simulation clock. Late frames reduce ambient detail in two steps without changing inputs, attack windows, timing or hazard indicators. The frame rate request is a preference. Verify frame delivery on hardware before shipping.

The audio thread streams fourteen approved loops and mixes up to eight pitched, panned effects through one stereo output. A device failure discards the sink and retries with backoff, keeping the current cue. The build decodes the approved Vorbis and MP3 music to 48 kHz PCM to avoid opening codecs or allocating new audio outputs during combat. The palace rhythm stems share the song cursor. Combat pressure and boss phase control the mix. The film keeps its own audio during the intro.

The opening plays at launch. Tap the screen or press Cross or Enter to skip it. **Settings → Play Intro** shows it again and returns to Settings. **Play** opens the roster and district picker. **Training** gives you a passive target and a full meter. **Settings** lets you check buttons and change layout, sound, motion and rumble.

The [Runtime 42 integration report](qa/runtime42/REPORT_AR.md) covers the merged source after 2.6.0. The build reads combat frames from `Action/windows.txt` and the sea and sky poses from `Fleet/`. The SHA lists and staging checks cover the original PNGs. Neither the preview directory nor a prior APK is required.

## Neon Market in 2.7.0

Hold Guard near a tool for a quarter of a second to pick it up. Punch to use it, or keep Guard held and punch to throw it. Kick the barrier, jump it or walk around it. Break the glass to rescue the vendor. Stop the courier and open the shutter. Water conducts electricity near a damaged cabinet.

The market uses four original sheets in `Bazaar/` and eight short sounds. The same input works with touch, keyboard and controllers. The [performance report](qa/runtime45/REPORT_AR.md) includes individual and four-player runs. Frame pacing can still vary on the Android TV emulator.

## Touchscreen play

Tap **Play** or **Training**, tap a portrait, then **Ready**. Tap a stage to see its preview and tap **Start**. Tap the stage card to skip it. In combat, drag the left stick while tapping an attack. Hold **Guard** to block. **Dash** evades, **Special** spends power and **Link** calls the family attack. Tap the pause icon to resume, restart, review controls or leave.

The game keeps a 16:9 arena. The buttons move into two columns along the side of wide cover screens and two rows along the bottom when unfolded. After resizing, lift and place your thumbs again. Touch controls player one. Other players can join with controllers on the roster. Using the primary controller hides the overlay. Touch the screen to bring it back.

Run `bash tests/probe.sh emulator-5594 touch` on a disposable Android 14 emulator. The probe sends multi-pointer Android events and captures the two Fold6 viewport sizes and 1280×720. It checks menus, combat, release order, cancellation, resizing and controller handoff. Verify the installed app separately on a phone.

## Campaign

Neon Market → Sundae Palace → Gulf Run → Midnight Transit → Moonlit Harbor → Ocean Rush → Storm Relay → Neon Palace → Sky Strike.

Select the same stage and party in the same order to resume the last checkpoint. Choosing Restart while paused clears the checkpoint for that party and stage. Training stays separate. In vehicles steer up or down, hold fire and use the existing jump action to clear obstacles. On the keyboard, use Space to fire and L to jump.

Version 2.6.0 retains the package name and signing certificate for existing installations. The campaign carries one-time rewards between stages. When an enemy drops a module, move onto it within five seconds to claim the vehicle bonus. The update also refreshes nine robots, weapon pickups and projectiles, and aligns mines, barriers and ramps with the road view.

The Android TV preview completed all nine stages in solo and four-player tests. In the most recent emulator measurements, eight stages passed audio timing and two passed all timing checks. Sundae Palace showed audio clock drift. Frame pacing varied under load. Physical phones, TVs and controllers still need testing.

## Local play

1. Use the first controller to choose Play or Training. At the roster, press Cross on each additional controller.
2. Move left or right on your own pad to pick a hero. Choosing a taken hero swaps the two seats' heroes. An extra player can press Circle to leave the roster.
3. Player one confirms with Cross. Player tags match the HUD. A disconnected controller pauses play. Reconnect and press Options or Cross to reclaim the empty seat.
4. Tap L2 once for two punches. With two hits and no other buffered action, the hero follows up with a kick. Use R1 for the hero's special. In the first two stages, a full blue bar pays for R2. You can also spend 50 power from each of two active heroes. Your partner must be free or guarding. If one hero remains, 100 power summons a guest. Get in range before triggering the attack.

Walk right after clearing an encounter. The first two stages offer a choice of lane rewards. Later stages restore up to 12 HP between fights. Clearing a district unlocks the **Next Stage** shortcut. All five districts can also be started directly. Score, timer and health reset at the start of each district. Each hero keeps a separate best score. Essa retains the previous single-player record. The last confirmed hero stays selected across restarts.

## Moves shared by Neon Market and Sundae Palace

* Tap the same horizontal direction twice to dash. Punch during the dash for a blitz, in the air for a jumping strike or just after a perfect guard for a counter.
* Hold the direction you want to attack. Release the stick for automatic facing. Chain three punches for a heavy finish, two punches and a kick for a sweep, or punch, kick, punch for a launch.
* R1 costs 50 power here. Essa throws a nearby regular robot through the crowd, with a shockwave when no robot is in grabbing range. Adam dashes into a landing strike. Shaikha freezes a target and deals bonus damage on the next hit. Sulaiman hits four times.
* Link Essa with Adam or Shaikha with Sulaiman for a launch. Shaikha with either armored hero freezes enemies. Sulaiman with either armored hero sweeps them away. Solo guests rotate with the wave.
* Walking over the recovery cross after breaking a crate gives up to 23 HP and 17 power. Surviving teammates bring downed players back between waves.

## Neon Market

* Walk right after each encounter. Pick the upper lane for up to 30 power or the lower lane for up to 20 HP. The highlighted sign shows the actual gain. If that meter is full, take 500 points instead. The bonus applies once on arrival. The route diamonds track all four encounters.
* A small arc marks your feet and turns gold at full power. Match the controller symbols above enemies to guard, dodge or jump. Settings can turn off camera shake, rain, ripples and dash trails together. Music and effects follow the sound setting.
* Clearing the market awards rank S with at least three flawless fights and six hits in one chain, A with two flawless fights or ten hits, B with one flawless fight or six hits, and C otherwise. Time uses simulation ticks and excludes hit freezes and menus.
* Break the crate in each of the first three encounters with two punches or a kick. It awards up to 25 power and 150 points, or 500 points at full power.
* The game includes 18 synthesized sound effects and eight music loops. The recorded gameplay videos use offline stereo mixes reconstructed from emulator events and the APK sounds with `tools/replay_audio.py`. They do not capture TV speaker output.
* Adam wears blue and gold Royal Armor. His HUD portrait and selection poses come from Neon. His victory pose comes from Likeness. Older green artwork stays out of the APK.

The four checkpoints have eight enemies in total. Lantern Gate introduces the Grunt and then the Courier. At Crossroads both approach together. In the Night Bazaar, defeating the Grunt brings in a replacement. The Market Enforcer waits at the end. A damage-free encounter adds 500 points and up to 15 power on top of the regular reward.

* Watch the soft ground cue under the Courier. Its lane and destination lock at the start of a rush. Move up or down or press Circle to leave the marked strip.
* The Enforcer adds a shockwave at two-thirds health and shortens its windup in the final third. The ring covers both sides. Wait for READY to change to JUMP before pressing Cross, move outside the ellipse, or break armor with an R1 special.
* Each health bar shows a character portrait, current HP and a short white trail after damage. The center segments show completed encounters in mint and the current one in gold. Training uses the same portraits with a passive target.
* The market renderer adds animated light around the lanterns, sparks, floor reflections and a warmer second boss phase. The renderer samples existing sheets directly.

## Sundae Palace

The palace is stage two. Its seven fights span the gate and fountain, the water slides and the throne room. The route has 26 robots in solo play and six more per extra player. Dodge Cherry’s rush, sidestep Palm’s long reach and avoid the chill from Scoop. Twin Reactor alternates heads, combines attacks and leaves ice on the floor, then accelerates and takes extra damage outside its armored windup and strike. Retry resumes at the last room entrance with the score saved on entry.

The three panoramas, four robot PNGs and two music tracks in `Sundae/` match the accepted v7 file digests. The renderer clips moving joints and provides 112 pixels of logical overscan without altering the source PNGs. Essa’s walk uses the two opposite contacts and two lower passes, with joint positions driven by distance. The high-knee poses are excluded.

## Heroes and controls

Move left or right with the stick or D-pad and press Cross to confirm. Circle returns to the previous screen. Training starts with full power. Options opens the pause menu, where Main Menu lets you switch heroes. Next Stage and Replay keep your current choice.

| Hero | HP | Movement | R1 special |
|---|---:|---:|---|
| Essa | 120 | 100% | Neon Break hits both sides and breaks armor. |
| Adam | 145 | 92% | Nova Smash hits hard at close range on both sides. |
| Shaikha | 115 | 108% | Pink Blizzard freezes nearby enemies for up to 54 simulation ticks. Another hit releases the freeze. |
| Sulaiman | 120 | 119% | Sky Dash lunges ahead for a long strike in the same lane. Face your target first. |

| Action | PS5 controller | Keyboard |
|---|---|---|
| Move, line up with a foe | D-pad or left stick | Arrows or WASD |
| Confirm in menus | Cross | Enter |
| Double punch | Square | J |
| Kick or combo finish | Triangle | K |
| Jump kick | Cross | Space |
| Evade | Circle and a direction | L |
| Guard | Hold L1 | U |
| Special | R1 | I |
| Short combo | L2 | O |
| Family attack or solo assist | R2 | H |
| Pause and resume | Options | P or Escape |

Land both punches, then press Triangle as Essa returns to guard. A kick after those hits deals 34 damage. To parry, face the enemy and press L1 in the last eight simulation ticks before contact. Parrying adds 35 power. When **EVADE** appears, use Circle to change lanes, jump, parry, or use a full meter to interrupt. Attacks in different lanes miss. A TV remote can navigate and punch with OK, but a controller is recommended for combat.

**Standard** respects the Android button map. Only try **Legacy** if an older TV swaps the face buttons. Settings shows the most recent Android key. Use the TV remote to restore Standard if necessary.

## Build and verify

Use Python 3 and Pillow, FFmpeg, JDK 17, Android SDK platform 34 and build tools 35.0.0. The first checks do not build an APK.

```sh
./test.sh --media
RESTAGE=1 bash tests/probe.sh emulator-5594 600
```

Use an isolated API 34 Android TV emulator for the second command. Set the serial to its actual value. The test-only entry point runs DEX and an archive of assets via the emulator shell. It captures Android Canvas images, invalidates only its own audio output, and measures GPU buffer delivery for a flat control scene, one player and four players. The control is labeled 0P. The probe is separate from the activity and launcher. A successful process exit only means the test ran. Review the delivered cadence, gaps, missing frames and audio underruns before approving a build. A simulation pass alone does not establish display performance.

For the on-screen check, use a disposable Android TV API 34 emulator at 1280 × 720, 60 Hz. On the M1 Pro test host we used the emulator flags `-gpu host -feature -HostComposition` to avoid stalls in the host compositor. These flags are specific to the emulator. Use a Python environment with the Perfetto package, set `PERFETTO_PYTHON` to that interpreter, and substitute the correct emulator serial.

```sh
RESTAGE=1 bash tests/probe.sh emulator-5594 intro
bash tests/panel.sh emulator-5594 0
bash tests/panel.sh emulator-5594 1 market
bash tests/panel.sh emulator-5594 1 sundae
bash tests/tour.sh emulator-5594
for route in market sundae gulf transit harbor ocean relay palace sky; do
    bash tests/panel.sh emulator-5594 4 "$route" || echo "Review $route"
done
```

Set `PROBE_DIR` to an absolute local directory outside synchronized storage to keep traces and staged data there. The first command stages the game, compiles the test DEX and runs the production opening view. It uses the emulator's MediaCodec decoder and AudioTrack output. The game presents the original H.264 frames by timestamp and follows the 48 kHz playback clock. A static PCM track is decoded by the build from the movie's approved AAC. A device that cannot open the scheduled player can fall back to the embedded movie through VideoView. The intro check requires all 1,260 frames, the full soundtrack, no audio underruns and even spacing of video buffers submitted to SurfaceFlinger. The trace also measures display cadence over the interval between the first and last video submissions. Each presentation test verifies the temporary window is visible and unobscured via WindowManager. Older traces without that evidence cannot pass. The second command runs a single-color control. For a repeat movie check with the same staged inputs, use `bash tests/intro.sh emulator-5594`. To limit measurement overhead, the short traces defer file writes until the end of a normal run. Inspect the trace loss counters and both the presentation and audio results before packaging. Subsequent commands reuse the staged assets and DEX. Restage after changing the game. The panel runs the real Android View in a test window. It links Choreographer callbacks to SurfaceFlinger display frames and estimates effect timing from the Android audio timestamp. The report under `build/neon/panel-*` includes the Perfetto trace, frame counts, dropped or delayed frames, audio samples and effect offsets. The check requires every frame to be accounted for, the same cadence bounds as the offscreen probe below, and estimated cue offsets under 100 ms. Audio timestamps measure the virtual device. Physical speakers and Bluetooth can add latency. Use `PANEL_DETAIL=1` for a separate diagnostic trace with scheduler and GPU work.

During combat, common rain and floor strokes reuse a Canvas cache. The audio worker primes the first block before playback. It requests a 30 ms write window, adds 10 ms after an underrun and removes 5 ms for each stable second until it reaches its target. The device can adjust the window for the route.

To compare with the older offscreen test, run each command separately on an idle host. The flat control lasts about as long as the level.

```sh
RESTAGE=1 bash tests/probe.sh emulator-5594 flat 2160
bash tests/probe.sh emulator-5594 market 1
bash tests/probe.sh emulator-5594 market 4
```

The market runs select Adam, move via crew axes and buttons, and require four encounters, eight defeats and a win. Each run writes its log, frame intervals, audio counters and result image under a new `build/neon/market-*-p.*` directory even if a timing check fails. Frame timestamps measure buffers received at 1280 × 720. The test samples Android's playback head through the change to boss music and the start of the victory cue. The probe uses a manually paced offscreen surface and virtual audio. Check the installed app on the target display and speakers separately after creating an approved build.

Review the timing thresholds in `tests/MarketProbe.java`. The current screen requires at least 59.5 fps, every submitted frame delivered, p99 at most 21 ms and no gap above 33.5 ms. The audio check requires both cues, activity from the effects mixer, no underruns, stalls or sink changes, a playback rate within 1% and clock deviation under 100 ms. The alert for stalled playback uses samples spaced over 200 ms apart.

The 2.3.0 emulator tests completed both stages in solo and four-player play. Frame pacing and audio timing varied across runs, including during the opening. Sustained 60 fps on hardware remains unverified.

`./build.sh` signs `build/FamilyForce-Neon-2.7.0.apk` with the existing TV test certificate for upgrade compatibility. The manifest disables debugging by default. Run `bash test.sh --media` to verify game logic, asset hashes and audio before building. Test installation over the previous version, the opening, both launchers, input and sustained frame delivery before distribution. Touch and keyboard inputs are available alongside controllers. The other Android campaign and Unity app are separate.

For an installed build on a **disposable emulator**, replace the sample serial and run these checks separately. Each restarts the game and changes emulator input and log state. The crew and portrait checks write captures and timings under `build/likeness/`.

```sh
python3 tests/tv_run.py emulator-5592 single ADAM
for hero in ESSA ADAM SHAIKHA SULAIMAN
do
  python3 tests/tv_run.py emulator-5592 "encore-$hero" "$hero" --showcase
done
python3 tools/showcase.py
python3 tests/tv_crew.py emulator-5592
python3 tests/tv_crew.py emulator-5592 --market
python3 tests/tv_portraits.py emulator-5592
```

## Art, music and animation

### Likeness · 2.1-dev

Each hero has one PNG in `Likeness/` containing a portrait plus front, guard and victory poses. `Cast.java` uses those source windows for the title, hero picker, stage picker, settings, active and paused HUD, and results. The title composition uses a separate empty street and the same four figures as the menus. Combat still uses the existing full-body movement drawings. The cinematic is unchanged.

The three enemy types in Neon Market share 11 new pages. Each has 12 distinct active drawings. Grunt uses the second Support pose for passing, and the Courier uses the first Support pose for opposite heel contact. The HUD uses a head window in each Guard page. `Redraw.java` retains the prior fixed-tick event mapping and applies the new foot anchors. The TV build excludes previous enemy sheets and the earlier static family title. Other districts retain their own robots.

`tests/check_likeness.py` verifies the exact PNGs in the debug APK, checks column gaps and ground anchors and emits `build/likeness/poses.js` for the local review. That review needs the project's relative paths including the previous screen captures. Evidence is in the private local pipeline directory `art-pipeline/.local/likeness-1213-v1`. Never include photo references or private review files in the APK. The 15 isolated native RGBA originals have 1/255 border traces. The background is 1672 × 941. These are preview sources with production gate failures. Portrait likeness is subject to visual review.

### Earlier artwork · Encore 2.0-dev

The title and thirteen isolated sheets in `Encore/` are byte-identical preview sources. The three revised heroes each have a portrait, three ready poses, three special poses, one victory, four hand and four leg transitions. `Encore.java` interleaves these with the previous contacts. Reference height ratios for Essa, Adam, Shaikha and Sulaiman are 177:108:108:124. Earlier walking, jump and damage drawings remain. Sulaiman keeps his earlier combat art. The HUD includes portraits, player tags and low-health feedback.

The 2172 × 724 isolated PNGs retain their native transparency. The production margin gate flags traces at 1/255. The full-screen title is 1672 × 941. These are local test assets. Keep the original private references and evidence outside all distributable archives. The local records are under `art-pipeline/.local/{team-1213-v1,encore-moves-1213-v1}`.

The 21-second, 1280 × 720 opening combines two Higgsfield shots with music and effects. The 60 fps presentation uses motion interpolation and a mild luma sharpen. Source IDs, the 24 fps master revision, the filter and checksums live in `Cinematic/sources.json`. The staged movie check verifies every presentation timestamp and the unchanged AAC stream. `tools/opening.py` builds an earlier assembly from original clips in `build/encore/` and overwrites the movie, so use a scratch copy for historical reconstruction. `tools/score.py` synthesizes six independent loops in `Soundtrack/`, with a shared motif. The menu, market, transit, harbor, palace and boss tempos are 97, 112, 135, 97, 122 and 148 BPM respectively. The normal APK build uses the existing soundtrack and opening directly.


### Version 1.7 motion

`Royal/` includes the exact Adam-royal-v2 source, six additional Adam pages using the original identity reference, and three new robot pages. The movement drawings are local preview candidates. New sources triggered the clear-border test at alpha 1/255. Their native PNGs are read directly without alpha changes, compositing or atlas compilation. Local requests and review notes are under `art-pipeline/.local/royal-market-1212-v1/`. The build checks every packaged source by hash. It packages 12 Heroes, 12 Redraw, 8 Strikes and 10 Royal files.

`MarketMotion.java` selects eight distance-driven walking drawings for Adam and six for each other hero, with two small rises in each stride. The three market robots retain four stride drawings each. Each now has twelve drawings total, including compression, mid-strike, kneeling and prone. The windup and attack share a braced stance. At tick 8 the extended drawing matches enemy contact. The previous defeat rotation has been replaced with drawn poses. The timing and reach in Fight.java are unchanged.

Use `python3 tests/tv_run.py emulator-5586 royal-move-ADAM ADAM --motion` for the controller exercise in training. It checks movement in both directions, guard, punches, kicks, leap and special. Substitute a current emulator serial and hero name. Open `build/royal/index.html` for the playable recordings and a close look at the approved design.

### Earlier strike animation · 1.6–1.7

`StrikeMotion.java` maps simulation age to art windows shared by the four heroes. The double punch uses eight distinct drawings in 20 ticks, with the lead hand at tick 7 and the rear hand at tick 12. The front kick uses five in 27 ticks, with full extension at tick 10. The jump kick uses five in 34 ticks with contact at 17. The counts include shared ready and recovery poses. During a hit stop the animation holds its contact drawing. The visual weight shift follows facing and height. Strike damage, collision and input buffering are unchanged.

Version 1.6 introduced 40 drawings in ten original 2172 × 724 RGBA PNGs, including separate left and right poses for Sulaiman. These are unmodified local preview sources. The border test flagged alpha 1/255. No production approval, alpha editing or atlas compilation. The two Adam pages have since been superseded by Royal. The original Sulaiman boxing attempt was excluded for haze, and the right-facing page is v2. The local evidence lives in `art-pipeline/.local/strikes-1212-v1/`.

For the recorded drills, run `python3 tests/tv_run.py emulator-5586 final-drill-ESSA ESSA --capture --drill` with the current emulator serial and replace ESSA in both places for the other heroes. The pooled training shots are separate captures. The unedited screen recordings are available under `build/performance/final-drill-*/run.mp4`.

### Base artwork

For Shaikha and Sulaiman, the 12 included PNGs in `Heroes/` are original transparent ImageGen outputs from the December 12 session. The test APK packages them byte-for-byte. SHA256SUMS.txt records their hashes. Each output is 2172 × 724. The project’s strict 5% border check rejected stray pixels at alpha 1/255. The user approved using the unchanged images for this local TV experiment. No background extraction, alpha repair or production approval. The original photos and design references stay out of the APK. The separate local request records in `art-pipeline/.local/heroes-1212-v1/` include output hashes and review notes.

`HeroArt.java` uses measured source rectangles and ground anchors. Ready, anticipation, punch, kick, guard, special, recoil and down poses are combined with walk keys per hero. Only selected movement keys play. Sulaiman has separate left-facing sprites to keep the chest letter readable. Combat and walk sprites for the active hero are decoded at half resolution in memory. The build does not edit any PNG. Menu cards use individual close-up framing. Shaikha and Sulaiman reuse the extended kick in midair. Their dodges reuse anticipation.

In the 1.7-dev local preview, `Redraw.java` samples five Essa pages and seven market robot pages from `Redraw/` directly. The source PNGs match the individual ImageGen outputs byte for byte. The debug build verifies SHA256SUMS.txt and excludes Essa222, Essa225 and the three previous market robot folders. Check the packaged files with `python3 tests/check_arcade.py`. Identity references stay outside the build. The local review records are in `art-pipeline/.local/redraw-1212-v1/` and `art-pipeline/reviews/foes-1212-v1/`. The strict 5% clear border requirement remains open for production, including the lower edges of the defense and combo poses. No alpha repair, atlas compilation or production approval.

The original 1.5-dev set included 16 poses for Essa, including independent punch contacts, a dash, an airborne kick, a guard, a ground strike and four distance-driven walking keys. The earlier video walk had 35 frames, so the walk is more stepped. The 1.5 robots used four combat poses and four movement keys. The HUD portraits use the same ready poses as the fighters. The six-screen comparison in `build/redraw/index.html` covers versions 1.4 and 1.5.

The four district panoramas, enemy sheets and audio come from this repository. A district loads its own background and enemies. Enemy warnings follow the attacker. Only one opponent can wind up or strike at a time. Simulation uses a fixed 60 Hz step, a nine-tick action buffer, short hit stops and pause on focus loss through the activity lifecycle.

## Rendering and audio in 1.7-dev

The frame clock consumes display timestamps at 60 simulation steps per second. It carries sub-tick error across frames and limits catch-up to six steps. Resume starts a new clock. A 90 or 120 Hz screen can skip duplicate draws. Rain strokes and meter divisions are batched, gradients stay within their visible bounds, and the renderer requests early texture uploads. If at least 10% of samples in a one-second window exceed 25 ms, with at least four late samples, fewer rain streaks, ripples and floating sparks are drawn. Four stable windows restore full density. The warning cues, hit timing and special attacks are unchanged by this adjustment.

Gold guard arcs mark the timed parry window. Mint indicates a held guard. Special outlines expand to the attack range by the impact tick. Sulaiman's marked lane is directional. The outlines are visual cues, with the simulation retaining the existing hit tests. StageMusic prepares menu, district and boss tracks asynchronously and starts only the requested track. Changing districts releases the previous district player.

### Repeat the performance check

Use the same disposable Android TV emulator, resolution, graphics backend and power settings for comparisons. Run from this directory after installing the APK. These checks use a virtual controller. The recording is a separate pass because the encoder and screenshots affect performance.

```sh
python3 tests/tv_run.py emulator-5586 royal-ESSA ESSA
python3 tests/tv_run.py emulator-5586 royal-ADAM ADAM
python3 tests/tv_run.py emulator-5586 royal-SHAIKHA SHAIKHA
python3 tests/tv_run.py emulator-5586 royal-SULAIMAN SULAIMAN
python3 tests/tv_run.py emulator-5586 royal-video ADAM --capture
```

Under `build/performance/<name>`, timing.json describes the sampled Android View frame stream from stage intro into the boss fight. The runner polls Android gfxinfo, deduplicates complete, unflagged frames by Vsync timestamp and measures the gaps between them. FPS is the number of intervals divided by elapsed sample time. The last partial polling interval may be absent. FrameCompleted minus Vsync measures rendering latency and can exceed one interval while multiple frames are in flight. The final gfxinfo.txt includes Android's own missed deadlines. None of these values measures a physical television's presentation or controller latency.

## Design references

- [Streets of Rage controls](https://strategywiki.org/wiki/Streets_of_Rage/Moves_and_Controls) informed the compact attack vocabulary and easy directional movement.
- [Streets of Rage 2 gameplay](https://strategywiki.org/wiki/Streets_of_Rage_2/Gameplay) informed the spacing and risk of close combat. In the wider Unity game this includes the grab and throw.
- [Sega's Streets of Rage 3 manual](https://www.sega.jp/genesismini2/assets/manual/pdf/US_Streets-of-Rage-3.pdf#page=8) informed evasive lane changes.
- [PlayStation's Streets of Rage 4 review](https://blog.playstation.com/?p=332576) describes rewards for sustained offense. Essa builds power through consecutive hits and parries.
- [Tribute Games on Shredder's Revenge](https://blog.playstation.com/2024/09/24/radical-reptiles-dlc-crawls-into-tmnt-shredders-revenge-today/) informed the review of readable action poses at full speed and in slower samples.
- [Android controller events](https://developer.android.com/games/sdk/game-controller/controller-input), [TV reconnect handling](https://developer.android.com/training/tv/get-started/controllers) and the [Android 14 DualSense layout](https://android.googlesource.com/platform/frameworks/base/+/android-security-14.0.0_r18/data/keyboards/Vendor_054c_Product_0ce6.kl) informed the input tests.

## TV smoke test

With the debug APK installed, `adb` on PATH and a disposable Android 14 TV emulator using the standard Sony key layout, run `python3 tests/tv_smoke.py emulator-5554` with the correct serial. It restarts the debug app and checks hero and stage selection, analog movement, combat navigation, pause, virtual controller loss and reconnect. Screenshots go to `build/encore/smoke`. This tests Android's virtual input stack without pairing a physical controller.
