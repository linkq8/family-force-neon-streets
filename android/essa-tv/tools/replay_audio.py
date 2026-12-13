"""Mix debug game event logs against a silent emulator screenrecord capture.
Usage: python3 tools/replay_audio.py sound.log run.mp4 replay.wav [delay_seconds] [--effects-only]
Requires numpy, ffmpeg, ffprobe. Only active with log.tag.ArcadeMix DEBUG.
"""
import sys, re, subprocess, tempfile, zipfile
from pathlib import Path
import numpy as np

log, video, dest = sys.argv[1:4]
rate = 48000
delay = float(sys.argv[4]) if len(sys.argv)>4 and sys.argv[4]!='--effects-only' else .16
def run(*args):
    return subprocess.check_output(args)
length = float(run('ffprobe','-v','error','-show_entries','format=duration','-of','csv=p=0',video))
mix = np.zeros((round(rate*length),2),dtype=np.float32)
listing = Path(log).read_text().splitlines()
base = float(next(l for l in reversed(listing) if 'RecArcade: start' in l).split()[0])+delay
changes=[]
count=0
with zipfile.ZipFile('build/FamilyForce-Neon-2.2.0.apk') as apk, tempfile.TemporaryDirectory() as folder:
    def sound(name):
        file = apk.extract('assets/'+name,folder)
        pcm = run('ffmpeg','-v','error','-i',file,'-ac','2','-ar',str(rate),'-f','f32le','-')
        return np.frombuffer(pcm,dtype='<f4').reshape(-1,2)
    effects={}
    for line in listing:
        if 'ArcadeMix:' not in line:continue
        t=round((float(line.split()[0])-base)*rate)
        event=line.split('ArcadeMix:')[1].split()
        label=event[0]
        if label=='music':
            if '--effects-only' not in sys.argv:changes.append((t,event[1]))
            continue
        if not 0<=t<len(mix): continue
        if label not in effects: effects[label]=sound(label+'.wav')
        data=effects[label]
        l,r,pitch=map(float,event[1:])
        frames=min(len(mix)-t,int(len(data)/pitch))
        pos=np.arange(frames)*pitch
        for ch,gain in enumerate([l,r]):
            mix[t:t+frames,ch]+=gain*np.interp(pos,np.arange(len(data)),data[:,ch])
        count+=1
    for (t,track),(end,_) in zip(changes,changes[1:]+[(len(mix),'stop')]):
        if track=='stop' or end<=0 or t>=len(mix):continue
        data=np.frombuffer(apk.read('assets/'+track+'.pcm'),dtype='<i2').reshape(-1,2).astype(np.float32)/32768
        a,b=max(0,t),min(end,len(mix))
        src=data[np.arange(a-t,b-t)%len(data)]
        fade=min(len(src)//2,2000)
        if fade:
            src[:fade]*=np.linspace(0,1,fade)[:,None]
            src[-fade:]*=np.linspace(1,0,fade)[:,None]
        mix[a:b]+=src*.32
print(length,count,sorted(effects),changes[-4:])
assert count>min(30, int(length)) and np.isfinite(mix).all() and np.max(np.abs(mix))>0.05
pcm=(np.tanh(1.34*mix)*30000).astype('<i2')
import wave
with wave.open(dest,'wb') as fp:
    fp.setparams((2,2,rate,len(pcm),'NONE','NONE'));fp.writeframes(pcm.tobytes())
