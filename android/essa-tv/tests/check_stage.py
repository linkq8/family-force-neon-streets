"""Run before packaging. Verify runtime inputs directly, with no installed APK."""
from pathlib import Path
import hashlib, json, re, subprocess, sys, wave, xml.etree.ElementTree as ET
from PIL import Image

root=Path(__file__).resolve().parents[1]
stage=Path(sys.argv[1]).resolve() if len(sys.argv)>1 else root/'build/neon/stage'
assets=stage/'assets'
def sha(p):
    return hashlib.sha256(p.read_bytes()).hexdigest()
for line in (root/'Neon/SHA256SUMS.txt').read_text().splitlines():
    digest,path=line.split()
    assert sha(root/path)==digest,path
    where={'res':stage/path,'Neon':assets/Path(path).name,'Cinematic':stage/'res/raw/opening.mp4'}.get(path.split('/')[0])
    if where:assert sha(where)==digest,path
opening=stage/'res/raw/opening.mp4'
meta=json.loads((root/'Cinematic/sources.json').read_text())
assert sha(opening)==meta['sha256']
movie=json.loads(subprocess.check_output(['ffprobe','-v','error','-select_streams','v:0',
        '-show_entries','stream=codec_name,width,height,time_base,avg_frame_rate:packet=pts,duration',
        '-of','json',str(opening)]))
video=movie['streams'][0]
assert (video['codec_name'],video['width'],video['height'])==('h264',1280,720)
assert video['time_base']=='1/60000' and video['avg_frame_rate']=='60/1'
assert len(movie['packets'])==1260 and all(p['pts']==i*1000 and p['duration']==1000
        for i,p in enumerate(movie['packets'])), 'opening presentation timestamps'
aac=subprocess.check_output(['ffmpeg','-nostdin','-v','error','-i',str(opening),
        '-map','0:a:0','-c','copy','-f','hash','-hash','sha256','-']).decode().strip()
assert aac=='SHA256='+meta['presentation']['audio_packets_sha256'], 'approved mix B'
pcm=subprocess.check_output(['ffmpeg','-nostdin','-v','error','-i',str(opening),
        '-vn','-t','21','-ar','48000','-ac','2','-f','s16le','-'])
assert (assets/'Sundae/opening.pcm').read_bytes()==pcm, 'opening PCM differs from mix B'
print('PASS opening 1280x720, 1260 equally spaced frames, 21 s, original AAC mix B and matching PCM')
for file in ('Home','Strike','Calm'):
    with Image.open(assets/(file+'.png')) as page:
        assert page.size==(1672,941) and page.mode=='RGB'
        page.verify()
for group,count in [('Heroes',12),('Redraw',5),('Strikes',8),('Royal',7),('Encore',13),('Likeness',15)]:
    expected={n:h for h,n in (l.split() for l in (root/group/'SHA256SUMS.txt').read_text().splitlines())}
    pages=list((assets/group).glob('*.png'))
    assert len(pages)==count,(group,len(pages))
    for p in pages:
        assert sha(p)==expected[p.name]
        with Image.open(p) as im:assert im.mode=='RGBA' and im.size==(2172,724)
assert not [p for p in stage.rglob('*') if p.suffix.lower() in {'.jpg','.jpeg','.heic','.key','.jks','.apk','.keystore'}]
assert not list(assets.rglob('Promenade-*'))
src=(root/'src/EssaActivity.java').read_text()
fx=re.findall('"([a-z]+)"',src.split('CLIPS={')[1].split('};')[0])
assert len(fx)==len(set(fx))==18
for name in fx:
    p=assets/(name+'.wav')
    with wave.open(str(p)) as cue:
        assert cue.getnchannels()==1 and cue.getframerate()==32000 and cue.getsampwidth()==2
        assert 44+2*cue.getnframes()==p.stat().st_size
    if name in {'move','confirm'}:assert sha(p)==sha(root/'Soundtrack'/p.name)
for name,size in [('opening',4032000),('pulse',720000),('duet',640000)]:
    assert (assets/'Sundae'/(name+'.pcm')).stat().st_size==size
songs=list(assets.glob('*.pcm'))
assert len(songs)==len({sha(f) for f in songs})==8
assert {p.stem for p in songs}=={p.stem for p in (root/'Soundtrack').glob('*.ogg')}|{'boss_sundae','stage_sundae'}
for song in songs:assert song.stat().st_size%4==0 and song.stat().st_size>=20*48000*4
ns='{http://schemas.android.com/apk/res/android}'
app=ET.parse(root/'AndroidManifest.xml').getroot().find('application')
assert app.get(ns+'icon')=='@mipmap/ic_launcher' and app.get(ns+'banner')=='@drawable/tv_banner'
assert app.get(ns+'roundIcon')=='@mipmap/ic_launcher_round'
for density,size in [('mdpi',48),('hdpi',72),('xhdpi',96),('xxhdpi',144),('xxxhdpi',192)]:
    for kind in ['','television-']:
        d=stage/'res'/('mipmap-'+kind+density)
        with Image.open(d/'ic_launcher.png') as ic:assert ic.width==ic.height==(size*5//3 if kind else size)
    with Image.open(stage/'res'/('drawable-'+density)/'tv_banner.png') as im:assert im.width*9==im.height*16
for line in (root/'Sundae/SHA256SUMS.txt').read_text().splitlines():
    digest,name=line.split()
    assert sha(root/'Sundae'/name)==digest
    if name.endswith('.png'):
        p=assets/'stage_sundae.png' if name=='promenade.png' else assets/'Sundae'/name
        assert sha(p)==digest
        with Image.open(p) as im:
            assert im.size==(2172,724)
            if name.split('.')[0] in ('cherry','scoop','palm','twin'):
                assert im.mode=='RGBA' and im.getchannel('A').getextrema()==(0,255)
print('PASS menu and opening hashes, 64 RGBA pages, eight stereo loops, 18 cues, five phone and TV densities')
