"""Play an installed debug build via Android's virtual DualSense. Measure actual View frames."""
import argparse
import json
import math
import re
import subprocess
import threading
import time
from tv_ready import wait_for_home
from pathlib import Path

parser = argparse.ArgumentParser()
parser.add_argument("serial")
parser.add_argument("name")
heroes=["ESSA","ADAM","SHAIKHA","SULAIMAN"]
parser.add_argument("hero", choices=heroes)
parser.add_argument("--capture", action="store_true", help="Record a separate run without polling frame statistics")
parser.add_argument("--drill", action="store_true", help="Record punches and kicks in training")
parser.add_argument("--motion", action="store_true", help="Record locomotion in both directions, defense and attacks in training")
parser.add_argument("--showcase",action="store_true",help="Check a short combo, special and solo assist against the training target")
args = parser.parse_args()
if args.motion or args.showcase:
    args.drill=args.capture=True
assert args.serial.startswith('emulator-') and re.fullmatch(r'[a-zA-Z0-9_-]+',args.name)
adb = ['adb','-s',args.serial]
pkg = 'com.familyforce.essa.tv'
out = Path(__file__).resolve().parents[1]/'build'/'performance'/args.name
out.mkdir(parents=True,exist_ok=True)

def shell(*cmd):
    return subprocess.check_output([*adb,'shell',*cmd],text=True,timeout=12)

def send(**event):
    pad.stdin.write(json.dumps(dict(id=1,**event))+'\n')
    pad.stdin.flush()

def control(kind,k,val):
    send(command='inject',events=[kind,k,val,0,0,0])

def press(k,delay=.067,axis=0):
    kind=3 if axis else 1
    control(kind,k,axis or 1)
    time.sleep(delay)
    control(kind,k,0)
    time.sleep(.065)

def snapshot(label):
    if args.capture:
        (out/(label+'.png')).write_bytes(subprocess.check_output([*adb,'exec-out','screencap','-p'],timeout=8))

def state():
    entries=shell('logcat','-d','--pid='+pid,'-s','EssaTV:I')
    return [line for line in entries.splitlines() if 'screen=' in line][-1]

def poll():
    while not end.is_set():
        try:
            dump=shell('dumpsys','gfxinfo',pkg,'framestats')
            for line in dump.splitlines():
                if line.startswith('Flags,'):fields=line.split(',')
                if not line.startswith('0,'):continue
                row=dict(zip(fields,line.split(',')))
                vsync,done=int(row['Vsync']),int(row['FrameCompleted'])
                if 0<done-vsync<10**10:frames[vsync]=done
        except Exception as e:
            errors.append(str(e))
        end.wait(1.2)

def report():
    dump=shell('dumpsys','gfxinfo',pkg,'framestats')
    (out/'gfxinfo.txt').write_text(dump)
    keys=sorted(frames)
    assert len(keys)>120 and not errors,errors
    delta=[(b-a)/1e6 for a,b in zip(keys,keys[1:])]
    costs=[(frames[v]-v)/1e6 for v in keys]
    def pct(a,p):return round(sorted(a)[math.ceil(len(a)*p)-1],2)
    data=dict(hero=args.hero,frames=len(keys),seconds=round(sum(delta)/1000,2),
              fps=round(1000*len(delta)/sum(delta),2),p50_ms=pct(delta,.5),p95_ms=pct(delta,.95),
              p99_ms=pct(delta,.99),over25ms=sum(t>25 for t in delta),over50ms=sum(t>50 for t in delta),
              longest_ms=max(delta),p95_render_ms=pct(costs,.95))
    print(data,flush=True)
    (out/'timing.json').write_text(json.dumps(data,indent=2)+'\n')
    (out/'frames.csv').write_text('vsync_ns,complete_ns\n'+''.join(f'{t},{frames[t]}\n' for t in keys))

def finish_capture(rec):
    shell('kill','-2',shell('pidof','screenrecord').strip())
    rec.wait(timeout=12)
    (out/'sound.log').write_text(shell('logcat','-d','-v','epoch','-s','ArcadeMix:D','RecArcade:I','EssaTV:I'))
    subprocess.check_call([*adb,'pull','/sdcard/tv-run.mp4',str(out/'run.mp4')])

def play():
    global pid
    shell('am','start','-W','-n',pkg+'/.EssaActivity')
    pid=shell('pidof',pkg).strip()
    time.sleep(.8)
    press(304);wait_for_home(shell,pid)
    if args.drill:
        assert args.capture
        press(17,.16,1)
    press(304);time.sleep(.4)
    line=state()
    assert 'screen=7' in line,line
    for _ in range((heroes.index(args.hero)-heroes.index(line.split('hero=')[1]))%4):
        press(16,.16,1)
    if args.capture:
        shell('log','-t','RecArcade','start')
        rec=subprocess.Popen([*adb,'shell','screenrecord','--size','1280x720','--bit-rate','7500000',
                              '--time-limit','115','/sdcard/tv-run.mp4'])
        time.sleep(.65)
    if args.drill:
        press(304);time.sleep(.55)
        try:
            assert 'screen=3' in state() and 'hero='+args.hero in state(),state()
            if args.showcase:
                press(0,.83,126)
                time.sleep(.9)
                press(312)
                time.sleep(1.24)
                if args.hero=="SULAIMAN":
                    # Allow enough room for the forward dash to make contact.
                    press(0,.48,-126)
                press(311)
                time.sleep(.87)
                press(313)
                time.sleep(1.14)
            elif args.motion:
                press(0,.77,126)
                press(0,.52,-126)
                press(0,.18,126)
                press(310,.27)
            for key in (() if args.showcase else (308,307,304,311) if args.motion else (307,308,304,307,308)):
                press(key)
                time.sleep(.54)
            time.sleep(.3)
            assert 'screen=3' in state()
        finally:
            finish_capture(rec)
        if args.showcase:
            press(315)
            line=state()
            print(line,flush=True)
            events=(out/'sound.log').read_text().split('RecArcade: start')[-1]
            assert 'link players=1' in events and events.count('ArcadeMix: punch ')>=2,line
            assert 'screen=4' in line and int(line.split('score=')[1].split()[0])>=1360,line
        return
    snapshot('roster');press(304);time.sleep(.55)
    assert 'hero='+args.hero in state()
    press(304);time.sleep(.8);snapshot('intro')
    if not args.capture:
        shell('dumpsys','gfxinfo',pkg,'reset')
        worker.start()
    started=time.monotonic()
    last=-1
    prev=''
    while time.monotonic()-started<100:
        line=state()
        if prev!=line:
            print(line,flush=True);prev=line
            with (out/'states.log').open('a') as log: print(line,file=log)
        if 'screen=5' in line:
            end.set()
            if args.capture:
                time.sleep(.8);snapshot('result');time.sleep(1.4)
                finish_capture(rec)
            else:
                worker.join()
                report()
            assert 'cleared=true' in line,line
            return
        if 'screen=3' not in line:time.sleep(.1);continue
        wave=int(re.search('wave=(.)',line).group(1))
        if 'travel=true' in line:
            if wave==0:snapshot('fork')
            press(0,1.08,126)
            continue
        if wave!=last:
            if wave==0:press(0,.67,126)
            if wave==1:snapshot('crossroads')
            if wave==3:control(1,310,1);time.sleep(.78)
            last=wave;i=0
        if wave==3:press([311,308,307,304,307,308,307,304,308,307][i%10])
        else:press(311 if i%10==9 else [308,307,308,307][i%4])
        time.sleep(.16)
        if i==6 and wave==3:snapshot('boss')
        if i==3 and wave==1:snapshot('courier')
        i+=1
    raise RuntimeError('timeout')

frames={};errors=[];end=threading.Event();worker=threading.Thread(target=poll,daemon=True)
shell('am','force-stop',pkg)
shell('setprop','log.tag.ArcadeMix','DEBUG' if args.capture else 'WARN')
pad=subprocess.Popen([*adb,'shell','uinput','-'],text=True,stdin=subprocess.PIPE)
try:
    axes=[0,1,16,17]
    conf=[dict(type=100,data=[1,3]),dict(type=101,data=list(range(304,319))),dict(type=103,data=axes)]
    info=[dict(code=k,info=dict(minimum=-v,maximum=v,flat=0,resolution=0)) for k,v in zip(axes,[127,127,1,1])]
    send(command='register',name='DualSense Wireless Controller',vid=1356,pid=3302,bus='bluetooth',
         configuration=conf,abs_info=info)
    time.sleep(1.8)
    play()
finally:
    end.set()
    pad.stdin.close()
    pad.wait(timeout=10)
