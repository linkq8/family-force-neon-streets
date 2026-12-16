"""Verify the actual packaged cue bank and approved, byte-identical local hero art."""
import subprocess,hashlib,io,zipfile,wave,re,array,sys
from pathlib import Path
root=Path(__file__).resolve().parents[1]
activity=(root/'src/EssaActivity.java').read_text()
clips=re.findall('"([a-z]+)"',activity.split('CLIPS={')[1].split('};')[0])
assert len(clips)==len(set(clips))==18
with zipfile.ZipFile(root/'build/FamilyForce-Neon-2.3.0.apk') as apk:
    files=set(apk.namelist())
    assert not any(name.lower().endswith(('.jpg','.jpeg','.heic')) or 'photos/' in name for name in files)
    tracks={name:root/"Soundtrack"/(name+".ogg") for name in
            ("menu","boss","stage_market","stage_transit","stage_harbor","stage_palace")}
    tracks.update(stage_sundae=root/"Sundae/Sugar-Rush.mp3",boss_sundae=root/"Sundae/Twin-Reactor.mp3")
    for track,source in tracks.items():
        song=apk.getinfo("assets/"+track+".pcm")
        assert song.compress_type==zipfile.ZIP_STORED
        decoded=subprocess.check_output(["ffmpeg","-v","error","-nostdin","-i",str(source),"-ar","48000","-ac","2","-f","s16le","-"])
        assert len(decoded)%4==0 and apk.read(song)==decoded
    assert len({hashlib.sha256(apk.read("assets/"+t+".pcm")).digest() for t in tracks})==8
    for png in (root/"Sundae").glob("*.png"):
        asset="assets/stage_sundae.png" if png.stem=="promenade" else "assets/Sundae/"+png.name
        assert apk.read(asset)==png.read_bytes(),asset
    for stem,size in (("pulse",720000),("duet",640000),("opening",4032000)):
        audio=apk.getinfo("assets/Sundae/"+stem+".pcm")
        assert audio.compress_type==zipfile.ZIP_STORED and audio.file_size==size,stem
    opening_pcm=subprocess.check_output(["ffmpeg","-v","error","-nostdin","-i",
            str(root/"Cinematic/opening.mp4"),"-vn","-t","21","-ar","48000","-ac","2","-f","s16le","-"])
    assert apk.read("assets/Sundae/opening.pcm")==opening_pcm
    for name in ("Home","Calm","Strike"):
        assert apk.read("assets/"+name+".png")==(root/"Neon"/(name+".png")).read_bytes()
    for name in ("move","confirm"):
        assert apk.read("assets/"+name+".wav")==(root/"Soundtrack"/(name+".wav")).read_bytes()
    assert not any("Promenade-" in f for f in files)
    for tag in ("mipmap-television-","mipmap-","drawable-"):
        assert any(s.startswith("res/"+tag) for s in files)
    assert apk.getinfo("res/raw/opening.mp4").compress_type==zipfile.ZIP_STORED
    assert apk.read("res/raw/opening.mp4")==(root/"Cinematic/opening.mp4").read_bytes()
    hashes=set()
    for clip in clips:
        f=apk.getinfo('assets/'+clip+'.wav')
        assert f.compress_type==zipfile.ZIP_STORED
        with wave.open(io.BytesIO(apk.read(f))) as src:
            assert src.getframerate()==32000 and src.getnchannels()==1 and src.getsampwidth()==2
            n=src.getnframes()
            assert 2400<n<64000
            data=src.readframes(n)
            hashes.add(hashlib.sha256(data).hexdigest())
            values=array.array('h',data)
            if sys.byteorder!='little':values.byteswap()
            assert len(values)==n and values[0]==values[-1]==0
            assert 22000<max(map(abs,values))<30000
    assert len(hashes)==len(clips)
    for group,count in [('Heroes',12),('Redraw',5),('Strikes',8),('Royal',7),('Encore',13),('Likeness',15)]:
        expected={}
        for line in (root/group/'SHA256SUMS.txt').read_text().splitlines():
            digest,file=line.split()
            if file.startswith("Promenade-"):continue
            if group=='Redraw' and not file.startswith('Essa-'):continue
            if group=='Royal' and not file.startswith('Adam-'):continue
            if group=='Encore' and file.startswith('Family-Arcade-'):continue
            if group in ('Strikes','Heroes') and file.startswith('Adam-'):continue
            expected['assets/'+group+'/'+file]=digest
        assert len(expected)==count
        assert {n for n in files if n.startswith('assets/'+group+'/')}==set(expected)
        for name,digest in expected.items():
            assert hashlib.sha256(apk.read(name)).hexdigest()==digest
    assert not any('/Adam-' in name and not name.startswith(('assets/Royal/Adam-','assets/Encore/Adam-','assets/Likeness/Adam-')) for name in files)
    assert 'assets/Strikes/Sulaiman-box-v1.png' not in files
    assert hashlib.sha256(apk.read('assets/Royal/Adam-royal-v2.png')).hexdigest()=='3c2757cd235b5dcbe30f134f530b98d9ec20c4823ffe35fb62f89b1a3e7450a6'
    assert b'Green Smash' not in apk.read('classes.dex')
    for old in ('Essa222','Essa225','Grunt','LanternCourier','MarketEnforcer'):
        assert not any(x.startswith('assets/'+old+'/') for x in files)
    for hero in ('Essa','Adam','Shaikha','Sulaiman'):
        assert len([n for n in files if n.startswith('assets/Likeness/'+hero+'-Cast-')])==1
    for enemy in ('Grunt','LanternCourier','MarketEnforcer'):
        pages=[n for n in files if '/'+enemy+'-' in n]
        assert all(n.startswith('assets/Likeness/') for n in pages),pages
        for group in ('Guard','Stride','Impact'):
            assert len([n for n in pages if '-'+group+'-' in n])==1,pages
    assert not any('Family-Arcade' in n for n in files)
    print('PASS: 60 pages plus 3 approved menu screens byte-identical, four cast sets, three fully renewed market robots and no superseded menu art')
    print('PASS Sundae Palace art, intro PCM, 8 decoded stereo loops, 18 distinct PCM clips, onset, end, peak, native artwork checksums, no raw photo paths')
