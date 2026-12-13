"""Capture all four menu portraits and a defeat with the selected character on a disposable TV emulator."""
from pathlib import Path
import subprocess
import sys
import time
from tv_ready import wait_for_home
import re
assert re.fullmatch('emulator-[0-9]+',sys.argv[1])
adb=['adb','-s',sys.argv[1]]
pkg='com.familyforce.essa.tv'
out=Path(__file__).resolve().parents[1]/'build'/'likeness'
out.mkdir(exist_ok=True,parents=True)
def shell(*c):return subprocess.check_output(adb+['shell',*c],timeout=20,text=True)
def state():
    return [l for l in shell('logcat','-d','--pid='+pid,'-s','EssaTV:I').splitlines() if 'screen=' in l][-1]
def keys(*codes):
    shell('input','keyevent',*map(str,codes))
    time.sleep(.39)
def capture(name,screen):
    line=state()
    print(name,line,flush=True)
    assert f'screen={screen} ' in line
    (out/(name+'.png')).write_bytes(subprocess.check_output(adb+['exec-out','screencap','-p'],timeout=15))
shell('am','force-stop',pkg)
shell('am','start','-W','-n',pkg+'/.EssaActivity')
pid=shell('pidof',pkg).strip()
time.sleep(1.3)
keys(66)
wait_for_home(shell,pid)
keys(66)
heroes=['ESSA','ADAM','SHAIKHA','SULAIMAN']
start=heroes.index(state().split('hero=')[1].strip())
for _ in range(start):keys(21)
for i,h in enumerate(heroes):
    if i:keys(22)
    capture('choose-'+h.lower(),7)
    keys(66)
    assert 'hero='+h in state()
    if i<3:keys(4)
for i,place in enumerate(['market','transit','harbor','palace']):
    if i:keys(20)
    capture('map-'+place,6)
keys(20,66)
time.sleep(2.4)
capture('sky',3)
until=time.monotonic()+75
while time.monotonic()<until:
    if 'screen=5' in state():break
    time.sleep(.6)
time.sleep(.8)
capture('defeat',5)
assert 'cleared=false' in state()
keys(66)
time.sleep(2.6)
capture('retry',3)
