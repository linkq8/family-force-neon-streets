"""Join four virtual gamepads on the disposable Android TV, train and test reconnection."""
import json,subprocess,time,sys
from pathlib import Path
from tv_ready import wait_for_home
serial=sys.argv[1]
assert serial.startswith("emulator-")
out=Path('build/likeness')
adb=['adb','-s',serial]
pkg='com.familyforce.essa.tv'
def shell(*c):return subprocess.check_output(adb+['shell',*c],text=True,timeout=20)
def log():return shell('logcat','-d','--pid='+pid,'-s','EssaTV:I')
def shot(key,screen):
    time.sleep(.27)
    state=[l for l in log().splitlines() if 'screen=' in l][-1]
    print(key,state,flush=True)
    assert 'screen='+str(screen)+' ' in state
    (out/(key+'.png')).write_bytes(subprocess.check_output(adb+['exec-out','screencap','-p']))
def send(i,**msg):
    pipes[i].stdin.write(json.dumps(dict(id=i+1,**msg))+'\n');pipes[i].stdin.flush()
pipes=[None]*4
def join(i):
    pipes[i]=subprocess.Popen(adb+['shell','uinput','-'],text=True,stdin=subprocess.PIPE)
    axes=[0,1,16,17]
    conf=[dict(type=100,data=[1,3]),dict(type=101,data=list(range(304,319))),dict(type=103,data=axes)]
    info=[dict(code=k,info=dict(minimum=-v,maximum=v,flat=0,resolution=0)) for k,v in zip(axes,[127,127,1,1])]
    send(i,command='register',name='DualSense Wireless Controller '+str(i),vid=1356+i,pid=3302+i,bus='bluetooth',configuration=conf,abs_info=info)
def event(i,k,v):send(i,command='inject',events=[3 if k<300 else 1,k,v,0,0,0])
def tap(i,k=304,t=.09,value=1):
    event(i,k,value);time.sleep(t);event(i,k,0);time.sleep(.14)
def leave(i):
    p=pipes[i]
    if p and p.poll() is None:p.stdin.close();p.wait(timeout=8)
def market():
    import threading,math
    end=threading.Event()
    times={}
    def collect():
        while not end.is_set():
            for line in shell('dumpsys','gfxinfo',pkg,'framestats').splitlines():
                if line.startswith('Flags,'):keys=line.split(',')
                if not line.startswith('0,'):continue
                parts=line.split(',')
                vs=int(parts[keys.index('Vsync')]);done=int(parts[keys.index('FrameCompleted')])
                if 0<done-vs<10**10:times[vs]=done
            end.wait(1.2)
    tap(0)
    for i in range(1,4):tap(i)
    assert 'screen=7' in log().splitlines()[-1]
    tap(0);wait_for_home(shell,pid);shot('team-stage',6);tap(0);time.sleep(2)
    shell('dumpsys','gfxinfo',pkg,'reset')
    worker=threading.Thread(target=collect,daemon=True)
    worker.start()
    start=time.monotonic();last='';wave=-1
    try:
        while time.monotonic()-start<110:
            line=[s for s in log().splitlines() if 'screen=' in s][-1]
            if last!=line:print(line,flush=True);last=line
            if 'screen=5' in line:break
            if 'travel=true' in line:
                tap(0,0,1.04,127);continue
            nw=int(line.split('wave=')[1][0])
            if nw!=wave:
                wave=nw;n=0
                for i in range(4):event(i,0,127)
                time.sleep(.38)
                for i in range(4):event(i,0,0)
                if not wave:
                    event(1,1,127);event(2,1,-127);time.sleep(.30)
                    event(1,1,0);event(2,1,0)
            moves=[312,308,307,312,308,307,313,311]
            for i in range(4):event(i,moves[(n+i*2)%8],1)
            time.sleep(.084)
            for i in range(4):event(i,moves[(n+i*2)%8],0)
            time.sleep(.195);n+=1
    finally:
        end.set();worker.join()
    lines=log();(out/'team-arcade.log').write_text(lines)
    shot('team-result',5)
    keys=sorted(times)
    gaps=sorted((b-a)/1e6 for a,b in zip(keys,keys[1:]))
    stat=dict(count=len(keys),fps=round(1000*len(gaps)/sum(gaps),2),over25=sum(t>25 for t in gaps),p99=round(gaps[math.ceil(len(gaps)*.99)-1],2),longest=round(max(gaps),2),links=lines.count('link players=4'))
    print(stat,flush=True)
    (out/'team-timing.json').write_text(json.dumps(stat,indent=2))
    (out/'team-frames.csv').write_text('vsync,complete_ns\n'+''.join(f'{t},{times[t]}\n' for t in keys))
    assert 'cleared=true' in last and stat['links']>0

shell('am','force-stop',pkg)
shell('setprop','log.tag.ArcadeMix','DEBUG')
try:
    for i in range(4):join(i)
    time.sleep(2)
    shell('am','start','-W','-n',pkg+'/.EssaActivity')
    pid=shell('pidof',pkg).strip()
    time.sleep(1.3);tap(0);time.sleep(.6)
    if "--market" in sys.argv:
        market();sys.exit(0)
    tap(0,17);tap(0)
    for i in range(1,4):tap(i)
    shot('crew-select',7)
    tap(0);time.sleep(1.0);shot('crew-hud',3)
    shell('log','-t','RecArcade','start')
    rec=subprocess.Popen(adb+['shell','screenrecord','--size','1280x720','--bit-rate','9000000','--time-limit','12','/sdcard/crew.mp4'])
    try:
        time.sleep(.4)
        for i in range(4):event(i,0,127)
        time.sleep(.67);event(3,0,0)
        time.sleep(.49);event(0,0,0)
        time.sleep(.35);event(1,0,0)
        time.sleep(.77);event(2,0,0)
        tap(0,313);time.sleep(.6)
        tap(2,312);tap(3,304);time.sleep(.5)
        tap(1,311);time.sleep(.6)
        tap(2,313);time.sleep(1.0)
        tap(0,312);time.sleep(.75)
    finally:
        process=shell('pidof','screenrecord').strip()
        if process:shell('kill','-2',process)
        rec.wait(timeout=10)
        (out/'sound.log').write_text(shell('logcat','-d','-v','epoch','-s','ArcadeMix:D','RecArcade:I','EssaTV:I'))
        subprocess.check_call(adb+['pull','/sdcard/crew.mp4',str(out/'crew-raw.mp4')])
    shot('crew-fight',3)
    leave(2);time.sleep(.6);shot('crew-lost',4)
    join(2);time.sleep(2);tap(2,315);shot('crew-rejoined',3)
    print(log()[-900:])
    assert 'link players=4' in log()
finally:
    for i in range(4):leave(i)
