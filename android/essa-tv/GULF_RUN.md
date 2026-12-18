# Gulf Run · Stage 03

Start in Play, confirm the roster and select Gulf Run. Next Stage after Sundae Palace also enters the chase. Clearing the Road Titan opens Midnight Transit. Transit, Harbor and Palace keep their combat difficulty at slots 04, 05 and 06. The sea and sky designs remain in the separate rush13 previews.

| Input | Steer | Fire | Jump |
|---|---|---|---|
| Controller | D-pad or left stick up/down | Hold R2 or Cross | Square or Circle |
| Keyboard | Up/down or W/S | Space | Shift |
| Touch | Drag the left side vertically | Hold the right side | Flick up with the firing thumb |

The car drives forward automatically. Match the cannon height to the target. Destroy crates, jump barriers and mines, or steer around them. Three gears upgrade everyone's cannon. Coins, near misses and enemy streaks score points. A chain of kills powers up the team. Repair, shield, magnet and temporary weapons apply to whoever collects them. Downed drivers return if a teammate survives. Road scores are stored separately for the lead hero.

## Assets and sound

The car source windows and muzzle offsets follow rush13. The stage uses the approved coast, convoy, ammo, kits, crate and hit art. Original files remain unchanged. The shared convoy, ammo and kit sheets are the older 1254 px preview sources. They retain native alpha and do not meet the 2048 px and border targets for new masters. The four vehicle files passed those checks. No boats, aircraft or other route music are selected.

The release staging script verifies Gulf/SHA256SUMS.txt. Decode the road loop once during staging. The 33 mono WAVs were captured offline with tools/gulf_audio.cjs from the approved rush13 oscillator definitions. This optional tool needs Playwright with Chrome and the local preview sources. Normal builds use the checked files directly.

## Testing

Run `bash test.sh --media` for simulation and audio checks. On a disposable Android 14 emulator with a visible 1280×720 surface, stage the current test data with `RESTAGE=1 bash tests/probe.sh emulator-5594 touch`. Then run `bash tests/panel.sh emulator-5594 4 gulf` and repeat with 1. The host needs Perfetto Python. Keep the emulator window unobscured. Review both display and vsync gaps in assessment.json together with the audio counters. The simulation is fixed at 60 Hz independently of presentation.
