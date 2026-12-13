"""Join the four tv_run --showcase captures with their event cues and one market loop."""
from pathlib import Path
import json
import subprocess
import sys
import tempfile

inputs = []
filters = []
clips = []
duration = 0
with tempfile.TemporaryDirectory() as scratch:
    for i, hero in enumerate(('ESSA','ADAM','SHAIKHA','SULAIMAN')):
        src = Path('build/performance') / ('encore-'+hero)
        video, wav = src/'run.mp4', Path(scratch)/(hero+'.wav')
        info = subprocess.check_output(['ffprobe','-v','error','-show_format','-of','json',video])
        duration += float(json.loads(info)['format']['duration'])
        subprocess.run([sys.executable,'tools/replay_audio.py',src/'sound.log',video,wav,'--effects-only'],check=True)
        inputs.extend(['-i',video,'-i',wav])
        filters.append(f'[{2*i}:v]setpts=PTS-STARTPTS,fps=60[v{i}]')
        clips.extend([f'[v{i}]',f'[{2*i+1}:a]'])
    filters.append(''.join(clips)+'concat=n=4:v=1:a=1[v][fx]')
    filters.append(f'[8:a]aresample=48000,volume=0.32,afade=t=in:d=0.25,afade=t=out:st={duration-.6}:d=0.55[m]')
    filters.append('[fx][m]amix=inputs=2:duration=first:normalize=0,alimiter=limit=0.95:level=false[a]')
    subprocess.run(['ffmpeg','-v','error','-xerror','-y',*inputs,'-stream_loop','-1','-i','Soundtrack/stage_market.ogg',
                    '-filter_complex',';'.join(filters),'-map','[v]','-map','[a]','-c:v','libx264','-preset','veryfast',
                    '-crf','17','-pix_fmt','yuv420p','-c:a','aac','-b:a','192k','-movflags','+faststart',
                    'build/encore/Heroes.mp4'],check=True)
