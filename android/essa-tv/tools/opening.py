"""Assemble original 720p Higgsfield shots and synthesize a synchronized stereo cue."""
from pathlib import Path
import subprocess, numpy as np
root=Path('build/encore')
rate=48000
def pcm(p):
    return np.frombuffer(subprocess.check_output(['ffmpeg','-loglevel','error','-i',str(p),'-ar','48000','-ac','2','-f','f32le','-']),'<f4').reshape(-1,2)
subprocess.run(['python3','tools/soundbank.py',str(root)],check=True)
a=pcm('Soundtrack/menu.ogg')[:rate*21]*.71
t=np.arange(len(a))/rate
a*=np.clip(np.minimum(t*3,21-t),0,1)[:,None]
a[:rate*6]+=pcm('Soundtrack/boss.ogg')[:rate*6]*np.clip(.32*(6-t[:rate*6]),0,.25)[:,None]
for pos,cue,gain,pan in [(2.6,'quake',.39,-.4),(3.4,'quake',.36,.4),(4.9,'alert',.29,0),
    (5.91,'titan',.50,0),(7.4,'ready',.23,0),(8.86,'smash',.5,.2),(10.28,'blizzard',.56,-.3),
    (11.1,'ready',.23,0),(12.32,'sky',.41,.4),(14.3,'gate',.29,0),(16.35,'air',.47,0),
    (18.07,'quake',.62,0),(19.66,'defeat',.53,0)]:
    i=round(rate*pos);snd=pcm(root/(cue+'.wav'))[:len(a)-i]
    a[i:i+len(snd)]+=snd*gain*[1-pan,1+pan]
a+=.12*np.sin(2*np.pi*(50*t+77*np.exp(-np.maximum(0,t-18)*2))[:,None])*np.clip(np.minimum(21-t,(t-18)*6),0,1)[:,None]
a=np.tanh(a*1.32)
subprocess.run(['ffmpeg','-v','error','-y','-i',str(root/'opening.mp4'),'-i',str(root/'family.mp4'),
    '-f','f32le','-ar','48000','-ac','2','-i','-','-filter_complex',
    '[0:v]trim=end_frame=144,setpts=PTS-STARTPTS[v0];[1:v]trim=end_frame=360,setpts=PTS-STARTPTS[v1];[v0][v1]concat=n=2:v=1:a=0,fade=in:d=0.22,fade=out:st=20.64:d=0.36[v]',
    '-map','[v]','-map','2:a','-pix_fmt','yuv420p','-c:v','libx264','-crf','18','-preset','fast','-c:a','aac','-b:a','192k','-movflags','+faststart','Cinematic/opening.mp4'],
    input=a.astype('<f4').tobytes(),check=True)
