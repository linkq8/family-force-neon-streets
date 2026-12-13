"""Exercise an installed debug APK with a virtual DualSense on an isolated TV emulator."""
import argparse
import json
from pathlib import Path
import subprocess
import time
from tv_ready import wait_for_home

parser = argparse.ArgumentParser()
parser.add_argument("serial", help="Android TV emulator serial, e.g. emulator-5554")
args = parser.parse_args()
if not args.serial.startswith("emulator-"):
    parser.error("Use a disposable test emulator")
adb = ["adb", "-s", args.serial]
package = "com.familyforce.essa.tv"
out = Path(__file__).resolve().parents[1] / "build" / "likeness" / "smoke"
out.mkdir(parents=True, exist_ok=True)


def shell(*cmd):
    return subprocess.check_output([*adb, "shell", *cmd], text=True, timeout=15)


def capture(name, screen):
    time.sleep(.45)
    report = shell("logcat", "-d", "--pid=" + pid, "-s", "EssaTV:I")
    state = [line for line in report.splitlines() if "screen=" in line][-1]
    assert f"screen={screen} " in state, (name, state)
    print(name, state)
    image = subprocess.check_output([*adb, "exec-out", "screencap", "-p"], timeout=10)
    assert image.startswith(b"\x89PNG")
    (out / (name + ".png")).write_bytes(image)
    return state


def start_pad():
    global pad
    pad = subprocess.Popen([*adb, "shell", "uinput", "-"], text=True, stdin=subprocess.PIPE)
    keys = list(range(304, 319))
    axes = [0, 1, 16, 17]
    configure = [{"type": 100, "data": [1, 3]}, {"type": 101, "data": keys},
                 {"type": 103, "data": axes}]
    ranges = []
    for code in axes:
        limit = 1 if code >= 16 else 127
        ranges.append(dict(code=code, info=dict(minimum=-limit, maximum=limit,
                                                flat=0, fuzz=0, resolution=0)))
    send(command="register", name="DualSense Wireless Controller", vid=0x054c, pid=0x0ce6,
         bus="bluetooth", configuration=configure, abs_info=ranges)
    time.sleep(1.8)
    assert "Vendor_054c_Product_0ce6.kl" in shell("dumpsys", "input")


def send(**event):
    pad.stdin.write(json.dumps(dict(id=1, **event)) + "\n")
    pad.stdin.flush()


def press(code, duration=.12, axis=0):
    kind = 3 if axis else 1
    send(command="inject", events=[kind, code, axis or 1, 0, 0, 0])
    time.sleep(duration)
    send(command="inject", events=[kind, code, 0, 0, 0, 0])
    time.sleep(.1)


def disconnect():
    pad.stdin.close()
    pad.wait(timeout=8)


if "android.software.leanback" not in shell("pm", "list", "features"):
    parser.error("Android TV required")
shell("am", "force-stop", package)
try:
    start_pad()
    shell("am", "start", "-W", "-n", package + "/.EssaActivity")
    pid = shell("pidof", package).strip()
    time.sleep(1.1);press(304)
    wait_for_home(shell, pid)
    press(304)
    heroes = ["ESSA", "ADAM", "SHAIKHA", "SULAIMAN"]
    selected = capture("roster", 7).split("hero=")[1].strip()
    for i in range(4):
        press(16, .09, 1)
        press(304)
        selected = heroes[(heroes.index(selected) + 1) % 4]
        assert "hero=" + selected in capture("pick-" + selected, 6)
        press(305)
        capture("focus-" + selected, 7)
    press(304)
    capture("select", 6)
    press(17, axis=1)
    press(304)
    capture("intro", 2)
    time.sleep(1.5)
    press(0, .8, 127)
    press(308)
    time.sleep(.12)
    press(307)
    capture("fight", 3)
    press(315)
    capture("pause", 4)
    press(315)
    press(310, .25)
    disconnect()
    capture("disconnect", 4)
    start_pad()
    press(315)
    capture("resume", 3)
    press(315)
    press(17, axis=-1)
    press(304)
    capture("menu", 0)
finally:
    if pad.poll() is None:
        disconnect()
