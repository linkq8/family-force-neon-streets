"""Wait for local hero art after skipping the intro, including on cold starts."""
import time

def wait_for_home(shell, pid):
    end = time.monotonic() + 60
    while time.monotonic() < end:
        events = shell("logcat", "-d", "--pid=" + pid, "-s", "EssaTV:I")
        if "menu ready" in events:
            return
        time.sleep(.25)
    raise TimeoutError("No menu readiness event in this launch")
