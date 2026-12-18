"""Correlate emulator window vsync, actual SurfaceFlinger presents and audio.
Requires the Perfetto Python package. Runs on the host after the game closes.
"""
import bisect
import csv
import json
import statistics
import sys
from pathlib import Path

from perfetto.trace_processor import TraceProcessor


def read_rows(path):
    with path.open() as file:
        return [{k: int(v) for k, v in r.items()} for r in csv.DictReader(file)]


def save(path, rows):
    if rows:
        with path.open("w", newline="") as file:
            writer = csv.DictWriter(file, fieldnames=list(rows[0]))
            writer.writeheader()
            writer.writerows(rows)


def cadence(times):
    if len(times) < 2:
        raise ValueError("Incomplete display trace")
    gaps = sorted((b - a) / 1e6 for a, b in zip(times, times[1:]))
    return dict(frames=len(times), fps=1e9 * len(gaps) / (times[-1] - times[0]),
                p99_ms=gaps[len(gaps) * 99 // 100], worst_ms=gaps[-1],
                over_25_ms=sum(g > 25 for g in gaps))


def stable(timing):
    return (timing["fps"] >= 59.5 and timing["p99_ms"] <= 21
            and timing["worst_ms"] <= 33.5)


def trace_frames(folder, rows):
    # Bounds include the first stage frame and the victory screen, excluding
    # menu navigation and the unmeasured trailing frames for fence completion.
    lower = rows[0]["vsync"] - 500_000
    upper = rows[-1]["begin"] + 1_000_000
    with TraceProcessor(trace=str(folder / "display.trace")) as trace:
        surfaces = list(map(vars, trace.query(f"""
            SELECT a.ts app_ns, a.dur app_time_ns, a.surface_frame_token token,
                   a.display_frame_token display, s.ts+s.dur present_ns,
                   a.present_type status, a.jank_type jank, s.jank_type compositor
            FROM actual_frame_timeline_slice a
            LEFT JOIN actual_frame_timeline_slice s
              ON s.display_frame_token=a.display_frame_token
              AND s.layer_name IS NULL AND s.dur>0
            WHERE a.layer_name LIKE '%FFMarketPanel#%'
              AND a.ts BETWEEN {lower} AND {upper}
            ORDER BY a.ts""")))
        errors = list(map(vars, trace.query("""
            SELECT name, value FROM stats WHERE severity IN ('error','data_loss')
            AND value>0""")))
    save(folder / "present.csv", surfaces)
    save(folder / "errors.csv", errors)
    return surfaces, errors


def event_times(rows, surfaces):
    # Each cue index is the first sample of the block that will contain it.
    # Match its Android timestamp to the SAME render callback and display token.
    # A playback head read is a separate upper bound, quantized by the audio HAL.
    starts = [s["app_ns"] for s in surfaces]
    results = []
    for i, row in enumerate(rows[:-1]):
        if not row["cue"]:
            continue
        j = bisect.bisect_left(starts, row["begin"] - 500_000)
        if j == len(starts) or abs(starts[j] - row["begin"]) > 2_000_000:
            continue
        shown = surfaces[j]["present_ns"]
        if not shown or not row["stamp_ns"]:
            continue
        played = row["stamp_ns"] + (row["cue"] - row["stamp"]) * 1e9 / 48000
        seen = next((x["head_ns"] for x in rows[i+1:i+40]
                     if x["head"] >= row["cue"]), None)
        results.append(dict(index=i, hit=int(rows[i+1]["hits"] != row["hits"]),
                            queue_ms=(row["cue"] - row["head"]) / 48,
                            display_ms=(shown - row["begin"]) / 1e6,
                            estimated_delta_ms=(played - shown) / 1e6,
                            first_seen_ms=(seen - shown) / 1e6 if seen else None))
    return results


def analyze(folder):
    rows = read_rows(folder / "panel.csv")
    surfaces, errors = trace_frames(folder, rows)
    presents = sorted({s["present_ns"] for s in surfaces if s["present_ns"]
                       and s["status"] != "Dropped Frame" and s["app_time_ns"] > 0})
    ticks = cadence([r["vsync"] for r in rows])
    display = cadence(presents)
    ok = (not errors and all(row["draw"] for row in rows)
          and len(rows) == len(surfaces) == len(presents)
          and stable(ticks) and stable(display))
    summary = dict(vsync=ticks, display=display, trace_errors=errors)
    log = (folder / "probe.log").read_text()
    if "players=0" not in log:
        if "logic_ns" in rows[0]:
            def cost(ns):
                milliseconds = sorted(v/1e6 for v in ns)
                return dict(median_ms=statistics.median(milliseconds),
                            p99_ms=milliseconds[len(milliseconds)*99//100],
                            max_ms=milliseconds[-1], over_budget=sum(v>1000/60 for v in milliseconds))
            summary["main_thread"] = {
                "simulation": cost(r["logic_ns"] for r in rows),
                "canvas": cost(r["record_ns"] for r in rows),
                "cpu": cost(r["cpu_ns"] for r in rows),
                "callback_delay": cost(r["begin"]-r["vsync"] for r in rows),
                "no_canvas": sum(r["record_ns"]==0 for r in rows),
            }
        events = event_times(rows, surfaces)
        save(folder / "sync.csv", events)
        if not events:
            raise ValueError("Missing audio timestamps")
        deltas = [abs(e["estimated_delta_ms"]) for e in events]
        audio = read_rows(folder / "panel-sound.csv")
        drift = max(abs(r["elapsed_ns"] / 1e6 - r["audio_frames"] / 48)
                    for r in audio if r["elapsed_ns"] > 500_000_000)
        hits = sum(e["hit"] for e in events)
        summary["sound"] = dict(event_frames=len(events), hit_frames=hits,
                                median_event_ms=statistics.median(deltas),
                                max_event_ms=max(deltas), worst_clock_ms=drift,
                                underruns=max(r["underruns"] for r in audio))
        players = int(log.split(" players=")[1].split()[0])
        palace = any(row["wave"] == 6 for row in rows)
        expected = f"RESULT won=true mask=127 defeats={26 + (players-1)*6}" if palace else "RESULT won=true mask=15 defeats=8"
        road = "VEHICLE " in log or "GULF RUN" in log
        song = 6 if palace else 1
        if "ROUTE " in log:
            route = log.split("ROUTE ")[1].split()[0]
            song = {"MARKET":1, "SUNDAE":6, "TRANSIT":2, "RELAY":2, "HARBOR":3, "PALACE":4, "GULF":8, "OCEAN":12, "SKY":13}[route]
            if route in ("TRANSIT","RELAY","HARBOR","PALACE"):
                expected = "RESULT won=true mask=15 defeats=6"
        vehicle_track = 12 if "OCEAN RUSH" in log else 13 if "SKY STRIKE" in log else 8
        if road:
            expected = "RESULT won=true mask=15 defeats="
        tracks = {r["current_track"] for r in audio}
        ok = (ok and hits > 0 and max(deltas) < 100 and drift < 100
              and expected in log and ({vehicle_track, 9} if road else {song, 7 if palace else 5}) <= tracks)
    proof = folder / "visibility.txt"
    summary["visible"] = proof.exists() and "CONFIRMED FFMarketPanel" in proof.read_text()
    summary["passed"] = bool(ok and summary["visible"] and "PASS callbacks" in log)
    (folder / "assessment.json").write_text(json.dumps(summary, indent=2) + "\n")
    print(folder.name, summary)
    return summary["passed"]


if __name__ == "__main__":
    if len(sys.argv) < 2:
        raise SystemExit("Pass one or more panel trace directories")
    sys.exit(0 if all([analyze(Path(arg)) for arg in sys.argv[1:]]) else 1)
