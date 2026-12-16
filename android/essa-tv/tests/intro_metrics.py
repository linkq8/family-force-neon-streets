"""Measure video buffers sent to SurfaceFlinger. The decoder count alone
does not detect uneven spacing, and API 34 does not give the SurfaceView
a usable FrameTimeline token for every video buffer.
"""
import json
import sys
from pathlib import Path
from panel_metrics import cadence, stable, TraceProcessor


def measure(folder):
    with TraceProcessor(trace=str(folder / "opening.trace")) as tp:
        stamps = [row.ts for row in tp.query("""
            SELECT ts FROM slice
            WHERE name LIKE 'setBuffer SurfaceView[FFIntroProbe](BLAST)%hasBuffer=true'
            ORDER BY ts""")]
        # The visible probe is the only animating window. Measure display
        # cadence over the same interval independently of video submissions.
        display = [row.ns for row in tp.query("""
            SELECT DISTINCT ts+dur AS ns FROM actual_frame_timeline_slice
            WHERE layer_name IS NULL AND dur>0 ORDER BY ns""")]
        errors = [vars(row) for row in tp.query(
            "SELECT name,value FROM stats WHERE severity IN ('error','data_loss') AND value>0")]
    lines = (folder / 'opening.log').read_text().splitlines()
    if len(stamps) < 2:
        raise ValueError("Missing video surface trace")
    timing = cadence(stamps)
    shown = cadence([t for t in display if stamps[0] <= t <= stamps[-1]])
    result = dict(buffers=timing, display=shown, trace_errors=errors,
                  decoder_ok="Decoder check PASS" in lines)
    proof = folder / "visibility.txt"
    result["visible"] = proof.exists() and "CONFIRMED FFIntroProbe" in proof.read_text()
    result["passed"] = (not errors and result["decoder_ok"] and result["visible"]
                        and len(stamps) == 1260 and stable(timing) and stable(shown))
    (folder / 'assessment.json').write_text(json.dumps(result, indent=2) + '\n')
    print(result)
    return result["passed"]


if __name__ == '__main__':
    sys.exit(0 if measure(Path(sys.argv[1])) else 1)
