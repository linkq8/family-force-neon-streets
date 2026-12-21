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
    if path in ('Neon/hit.png','Neon/shadow.png'):
        assert not where.exists(),path
    elif where:assert sha(where)==digest,path
sheets=assets/'Relay'
spec=(root/'Relay/SHA256SUMS.txt').read_text().splitlines()
assert len(spec)==len(list(sheets.iterdir()))==12
assert not list(assets.glob('*_anim.png'))
for row in spec:
    digest,name=row.split()
    assert sha(sheets/name)==sha(root/'Relay'/name)==digest
    with Image.open(sheets/name) as im:
        assert im.mode=='RGBA' and im.size==(2172,724)
        a=im.getchannel('A')
        assert a.getextrema()==(0,255)
        l,t,r,b=a.getbbox()
        assert min(l,t,im.width-r,im.height-b)>=37,name
print('PASS 12 original Relay strips, strict RGBA bounds and byte identity')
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
assert aac=='SHA256='+meta['presentation']['audio_packets_sha256'], 'approved encore16'
pcm=subprocess.check_output(['ffmpeg','-nostdin','-v','error','-i',str(opening),
        '-vn','-t','21','-ar','48000','-ac','2','-f','s16le','-'])
assert (assets/'Sundae/opening.pcm').read_bytes()==pcm, 'opening PCM differs from encore16'
print('PASS opening 1280x720, 1260 equally spaced frames, 21 s, approved encore16 AAC and matching PCM')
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
for name,size in [('opening',4032000)]:
    assert (assets/'Sundae'/(name+'.pcm')).stat().st_size==size
songs=list(assets.glob('*.pcm'))
assert len(songs)==len({sha(f) for f in songs})==14
assert {p.stem for p in songs}=={p.stem for p in (root/'Soundtrack').glob('*.ogg')}|{'boss_sundae','stage_sundae','stage_gulf','boss_gulf','win','loss','stage_ocean','stage_sky'}
stems=list((assets/'Score').glob('*.pcm'))
assert {s.stem for s in stems}=={'stage_market','boss','stage_sundae','boss_sundae','stage_gulf','boss_gulf'}
for stem in stems:
    assert stem.stat().st_size*2==(assets/stem.name).stat().st_size
gulf=assets/'Gulf'
assert len(list(gulf.glob('*.wav')))==33
for file in gulf.iterdir():
    assert sha(file)==sha(root/'Gulf'/file.name)
    if file.suffix=='.png':
        with Image.open(file) as im:
            assert im.mode=='RGBA' and im.getchannel('A').getextrema()==(0,255)
            if file.stem in ('Essa','Adam','Shaikha','Sulaiman'):
                x,y,r,b=im.getchannel('A').getbbox()
                assert im.size==(2172,724) and min(x,y,im.width-r,im.height-b)>=37
    else:
        with wave.open(str(file)) as w:assert w.getframerate()==32000 and w.getnchannels()==1
assert sha(assets/'stage_gulf.png')==sha(root/'Gulf/coast.png')
for song in songs:assert song.stat().st_size%4==0 and song.stat().st_size>=(15 if song.stem=="win" else 20)*48000*4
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
print('PASS menu and opening hashes, 64 character pages, Gulf assets, 14 stereo loops / six locked layers, 51 cues, five phone and TV densities')
approved=assets/'Districts'
assert {x.name for x in approved.iterdir()}=={'night.png','pad.png',*(f'call{i}.wav' for i in range(4))}
assert sha(approved/'pad.png')=='26c0357ba77f4ac1dcd9727974e559e5b003c217254c48d3ccfd201c749afa60'
assert sha(approved/'night.png')=='e643bc2c3bb18664ee4eb022a331f59dd9cd16fb16606ad4aa14994ea5406e7f'
for i in range(4):
    path=approved/f'call{i}.wav'
    with wave.open(str(path)) as cue:
        assert cue.getnchannels()==1 and cue.getframerate()==32000 and cue.getsampwidth()==2
        assert 44+2*cue.getnframes()==path.stat().st_size and 4000<cue.getnframes()<96000
for line in (root/'Fleet/SHA256SUMS.txt').read_text().splitlines():
    digest,name=line.split()
    assert sha(root/'Fleet'/name)==digest
    if name.endswith('.png'):
        p=assets/'stage_relay.png' if name=='storm20.png' else assets/'stage_ocean.png' if name=='horizon-v1.png' else assets/'Fleet'/name
        assert sha(p)==digest
        if name not in ("horizon-v1.png","storm20.png"):
            with Image.open(p) as im:
                assert im.mode=='RGBA' and im.getchannel('A').getextrema()==(0,255)
                if name=='gem21.png':
                    w,h=im.size
                    assert (w,h)==(2172,724)
                    a=im.getchannel('A')
                    l,t,r,b=a.getbbox()
                    assert min(l,t,w-r,h-b)>=(min(w,h)+19)//20
                    assert digest=="1e107214501dc4ddbfc5ccedd83361a08d2697e9c4a35e0e00b8e8493acf3254"
                    print("PASS native sheet matches reviewed SHA, full alpha bounds",a.getbbox())
print('PASS nine-stage campaign, fleet and soundtrack hashes.')

# Verify the exact runtime subset, including the frame index used by EnemyCast.
poses={'fall','guard','hit','wind'}
districts={'HARBOR','PALACE','RELAY','TRANSIT'}
action={d.lower()+'-'+pose+'.png' for d in districts for pose in poses}
fleet={'sea04','gust02','fort03','surf02','air02','twin19','twin20'}
assert {p.name for p in (assets/'Action').iterdir()}==action|{'windows.txt'}
assert {p.stem for p in (assets/'Fleet').iterdir()}==fleet|{'gem21','breakwater-v3','lagoon-v2','vector-v6','aurora-v3'}
for line in (root/'Action/SHA256SUMS.txt').read_text().splitlines():
    digest,name=line.split()
    assert sha(assets/'Action'/name)==sha(root/'Action'/name)==digest,name
for p in [assets/'Action'/f for f in action]+[assets/'Fleet'/(f+'.png') for f in fleet]:
    with Image.open(p) as im:
        assert im.mode=='RGBA' and im.size==(2172,724),p
        alpha=im.getchannel('A')
        assert alpha.getextrema()==(0,255),p
        l,t,r,b=alpha.getbbox()
        assert min(l,t,im.width-r,im.height-b)>=37,p
seen=set()
for row in (assets/'Action/windows.txt').read_text().splitlines():
    district,pose,page,*coords=row.split()
    assert page=='Action/'+district.lower()+'-'+pose+'.png' and len(coords)==12
    assert (district,pose) not in seen
    seen.add((district,pose))
    for l,t,r,b in zip(*[iter(map(int,coords))]*4):
        assert 0<=l<r<=2172 and 0<=t<b<=724,page
assert seen=={(d,p) for d in districts for p in poses}
print('PASS 16 combat sheets, 48 windows and 7 fleet pages with strict RGBA margins')

market=assets/'Bazaar'
pages={'arms01':12,'street01':6,'block05':8,'crowd02':6}
expected={p+'.png' for p in pages}|{'sprites.txt'}|{'fx%d.wav'%i for i in range(1,9)}
hashes={name:digest for digest,name in (row.split() for row in (root/'Bazaar/SHA256SUMS.txt').read_text().splitlines())}
assert set(hashes)==expected=={p.name for p in market.iterdir()}
for name,digest in hashes.items():
    assert sha(market/name)==sha(root/'Bazaar'/name)==digest,name
windows=(market/'sprites.txt').read_text().splitlines()
assert [w.split()[0] for w in windows]==[p for p,count in pages.items() for _ in range(count)]
for line in windows:
    p,*coords=line.split()
    l,t,r,b=map(int,coords)
    assert 0<=l<r<=2172 and 0<=t<b<=724,line
for p in pages:
    with Image.open(market/(p+'.png')) as img:
        assert img.mode=='RGBA' and img.size==(2172,724)
        alpha=img.getchannel('A')
        assert alpha.getextrema()==(0,255)
        l,t,r,b=alpha.getbbox()
        assert min(l,t,2172-r,724-b)>=37,p
for i in range(1,9):
    with wave.open(str(market/f'fx{i}.wav')) as cue:
        assert (cue.getnchannels(),cue.getsampwidth(),cue.getframerate())==(1,2,32000)
        assert cue.getnframes()>0
print('PASS market 4 original RGBA sheets, 32 windows and 8 signed-off effects')
