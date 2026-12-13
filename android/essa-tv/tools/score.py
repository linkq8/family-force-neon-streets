"""Neon Streets score. Continuous stereo loops, all voices synthesized here.
Usage: python3 tools/score.py [destination]  (numpy, ffmpeg)
"""
import sys, subprocess, math
from pathlib import Path
import numpy as np
OUT=Path(sys.argv[1] if len(sys.argv)>1 else 'Soundtrack')
OUT.mkdir(exist_ok=True,parents=True)
RATE=44100
TAU=2*np.pi
# A recurring rising fourth connects six arrangements. Each row is a 16-bar loop.
# Scale degrees measured from E, natural minor. Chromatic dominant at the turnaround.
score=[
 ('menu',97,0,[0,5,2,6,0,5,3,4,2,6,0,5,3,5,4,4],[4,7,8,9,8,7,4,2,3,5,7,6,4,2,1,4]),
 ('stage_market',112,0,[0,5,6,4,0,2,3,4,5,6,7,2,3,5,6,4],[4,7,8,9,11,9,8,7,2,4,7,9,8,6,5,4]),
 ('stage_transit',135,3,[0,0,5,6,0,3,5,4,5,2,6,3,0,6,5,4],[0,4,7,9,6,4,1,6,0,4,7,11,10,9,7,4]),
 ('stage_harbor',97,-2,[0,3,6,2,5,3,1,4,2,3,5,6,7,5,3,4],[4,7,9,11,12,11,9,7,8,9,10,6,7,4,2,1]),
 ('stage_palace',122,0,[0,4,5,3,0,6,5,4,7,4,5,6,3,0,1,4],[4,7,6,4,5,7,9,8,4,7,10,9,8,6,5,4]),
 ('boss',148,-5,[0,1,0,4,0,0,5,4,5,3,6,4,0,5,1,4],[0,4,7,6,4,0,4,1,0,7,8,7,6,5,4,1])]
scale=[0,2,3,5,7,8,10]
def note(d):return scale[d%7]+12*(d//7)
def hz(n):return 440*2**((n-69)/12)
def render(index):
    name,bpm,key,roots,melody=score[index]
    rng=np.random.default_rng(1100+index)
    beat=60/bpm
    N=round(beat*64*RATE)
    out=np.zeros((N,2))
    delay=np.zeros_like(out)
    def put(at,snd,gain,pan=0,echo=0):
        pos=round(at*beat*RATE)%N
        q=snd[:,None]*gain*np.sqrt([1-pan,1+pan])
        for dst,amt in ((out,1),(delay,echo)):
            if not amt:continue
            end=min(len(q),N-pos)
            dst[pos:pos+end]+=q[:end]*amt
            if end<len(q):dst[:len(q)-end]+=q[end:]*amt
    def tone(at,d,octave,length,vol,voice,pan=0):
        start=40+key+note(d)+12*octave
        f=hz(start)
        dur=beat*length
        release={'pad':.32,'bass':.023,'bell':.30,'pluck':.105}.get(voice,.08)
        t=np.arange(round((dur+release)*RATE))/RATE
        env=np.minimum(1,t/(.063 if voice=='pad' else .005))*np.clip((dur+release-t)/release,0,1)**2
        phase=TAU*f*t
        if voice=='bass':
            phase+=1.6*(1-np.exp(-85*t))
            a=np.tanh(1.55*np.sin(phase)+.5*np.sin(2*phase)+.31*np.sin(3*phase)+.28*np.exp(-10*t)*np.sin(5*phase))
            env*=.65+.35*np.exp(-12*t)
        elif voice=='pad':
            a=sum(np.sin(phase*k*(1+.0023*det))/(k**1.55) for k in range(1,6) for det in [-1,1])*.45
            env*=.88-.18*np.cos(TAU*t/beat)
        elif voice in ('bell','pluck'):
            a=np.sin(phase+np.exp(-12*t)*np.sin(phase*(3.01 if voice=='bell' else 2))*(2.9 if voice=='bell' else 1.6))
            a+=.24*np.sin(2*phase)
            env*=np.exp(-t*(3.35 if voice=='bell' else 10))
        else:
            phase+=.15*np.sin(31*t)*np.minimum(1,t*3)+1.4*(1-np.exp(-60*t))
            a=sum(np.sin(phase*k+(.17 if k%2 else 0))*np.cos(phase*k*.0017)*np.exp(-2*k*t)/(k**1.10) for k in range(1,10))
            a+=.24*np.sin(phase*.5)+.26*np.sin(phase*1.004)
            a=np.tanh(a*1.3)
        put(at,env*a,vol,pan,.48 if voice in ('lead','pluck','bell') else 0)
    def drum(at,kind,v=1,pan=0):
        t=np.arange(round(.52*RATE))/RATE
        noise=rng.normal(size=len(t))
        hi=np.diff(noise,prepend=0)
        if kind=='kick':
            a=np.sin(TAU*(49*t+2.7*(1-np.exp(-48*t))+.27*(1-np.exp(-340*t))))
            a=.76*np.tanh(a*1.75)*np.exp(-11*t)+noise*.18*np.exp(-390*t)
        elif kind=='snare':
            a=(.22*hi+.10*noise)*np.exp(-21*t)+.35*np.sin(TAU*(184*t+.4*(1-np.exp(-52*t))))*np.exp(-28*t)
            a+=.11*noise*np.exp(-23*np.abs(t-.024))
        elif kind=='crash':a=hi*.085*np.exp(-6*t)
        elif kind=='tom':a=.31*np.sin(TAU*(115*t+1.6*(1-np.exp(-35*t))))*np.exp(-17*t)
        else:a=hi*.096*np.exp(-(18 if kind=='open' else 85)*t)
        put(at,a*np.minimum(1,t*1900)*np.minimum(1,(.52-t)*60),v,pan,.21 if kind in ('snare','tom') else 0)
    for bar,r in enumerate(roots):
        b=bar*4
        chorus=8<=bar<14
        sparse=bar in (6,14)
        for j,deg in enumerate((r,r+2,r+4,r+8)):
            tone(b,deg,1,3.88,.072 if j<3 else .039,'pad',(-1 if j%2 else 1)*.53)
        arp=[0,4,8,2,7,4,2,4] if index!=3 else [0,2,4,8,11,8,4,2]
        for j,d in enumerate(arp):
            if sparse and j%2:continue
            tone(b+j*.5,r+d,2 if d<7 else 1,.38,.095 if j%2 else .07,'bell' if index in (1,3) else 'pluck',.48*(-1)**j)
        bass=([0,.75,1.5,2,2.75,3.5],[0,.5,1.5,2.5,3.25,3.75],[0,.5,1,1.5,2,2.5,3,3.5],
              [0,1.5,2.25,3,3.5],[0,.75,1.5,2,2.5,3.5],[0,.5,.75,1.5,2,2.5,2.75,3.5])[index]
        for j,pos in enumerate(bass):
            dur=(bass[j+1] if j+1<len(bass) else 4)-pos
            tone(b+pos,r+(7 if j%3==1 else 4 if j==len(bass)-1 else 0),-1 if r>2 else 0,dur*.84,.29,'bass')
        kicks=[[0,1.5,2,3.5],[0,1,2,3],[0,.75,1.5,2,2.75],[0,1.75,2.5],[0,1,2,3],[0,.75,1.5,2,2.5,3.5]][index]
        for k in ([0] if sparse else kicks):drum(b+k,'kick')
        for j in [1,3]:drum(b+j,'snare',.82)
        for j in range(8 if not sparse else 4):
            drum(b+j*.5+(.04 if index==3 and j%2 else 0),'open' if j in [3,7] else 'hat',.60 if j%2 else .35,.32*(-1)**j)
        if bar%4==0:drum(b,'crash',.8)
        if bar%4==3:
            for j in range(3):drum(b+3.25+j*.25,'tom' if j!=1 else 'snare',.57+j*.11,.45-j*.4)
        # Lead and antiphonal answer; the same four-note cell returns in a higher register.
        rhythm=([0,.75,1.5,2.5],[0,.5,1.25,2.75],[0,.75,1.75,2.5],[.5,1,2,2.75])[bar%4]
        for j,pos in enumerate(rhythm):
            d=melody[(bar%4)*4+j]+(2 if 4<=bar<8 else 0)
            if bar%4==3 and j==3:d=4
            dur=(rhythm[j+1] if j<3 else 3.89)-pos
            tone(b+pos,d,1 if not chorus else 2,dur*.82,.22,'bell' if index==3 and bar<8 else 'lead',-.09)
            if chorus or (index==4 and bar%2==1):
                tone(b+pos,d-2,1,dur*.67,.088,'lead',.32)
        if bar%2==1:
            for j in range(3):tone(b+3.25+j*.25,4+j,2,.21,.115,'bell',-.43)
    for k in range(1,5):out+=np.roll(delay[:,::(-1)**k],round(beat*.75*k*RATE),axis=0)*(.60**k)
    out=np.tanh(1.25*out)
    out*=.87/np.max(abs(out))
    subprocess.run(['ffmpeg','-v','error','-y','-f','f32le','-ar',str(RATE),'-ac','2','-i','-',
                    '-metadata','title=Family Force / '+name,'-c:a','vorbis','-strict','experimental','-q:a','5',str(OUT/(name+'.ogg'))],
                    input=out.astype('<f4').tobytes(),check=True)
    print(name,bpm,round(N/RATE,3),flush=True)
if __name__=='__main__':
    for i in range(len(score)):render(i)
