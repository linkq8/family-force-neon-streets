"""Check the exact menu and enemy draw windows used by Android and export review data."""
import hashlib
import json
import re
import zipfile
from pathlib import Path
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
ART=ROOT/'Likeness'
PREVIEW=ROOT/'build/neon'
PREVIEW.mkdir(exist_ok=True,parents=True)
source=(ROOT/'src/Redraw.java').read_text()
cast=(ROOT/'src/Cast.java').read_text()
heroes=['Essa','Adam','Shaikha','Sulaiman']
robots=['Grunt','LanternCourier','MarketEnforcer']
alpha={}
apk_path=ROOT/'build/FamilyForce-Neon-2.2.0.apk'
with zipfile.ZipFile(apk_path) as apk:
    for file in ART.glob('*.png'):
        if file.stem=='Promenade-Dusk-v1':continue
        assert apk.read('assets/Likeness/'+file.name)==file.read_bytes()
        with Image.open(file) as im:
            assert im.size==(2172,724) and im.mode=='RGBA'
            a=im.getchannel('A')
            assert a.getextrema()==(0,255)
            edge=max(a.crop(rect).getextrema()[1] for rect in
                     ((0,0,2172,37),(0,687,2172,724),(0,0,37,724),(2135,0,2172,724)))
            assert edge<=1,(file.name,edge)
            alpha[file.stem]=a

def validate(file,left,right,cx,y,span):
    a=alpha[file]
    assert 0<=left<cx<right<=2172 and 0<y<724 and 300<span<630
    for x in (left,right):
        assert a.crop((max(0,x-2),0,min(2172,x+2),724)).getextrema()[1]<=2,(file,x)
    # Read-only measurement. The pixels in the APK are the complete original PNG.
    visible=a.crop((left,0,right,724)).point(lambda p: 255 if p>100 else 0).getbbox()
    assert visible and visible[2]-visible[0]>120
    assert abs(visible[3]-y)<=3,(file,y,visible)
    return [file,left,right,cx,y,span]

members=[]
for name,face,anchorsize,anchors in re.findall(r'new Member\(files,"([^"]+)",new Rect\(([^)]+)\),(\d+),\s*new int\[\]\{([^}]+)\}',cast):
    assert name.startswith(heroes[len(members)]+'-Cast-')
    x,y,r,b=map(int,face.split(','))
    assert r-x==b-y and alpha[name].crop((x,y,r,b)).getextrema()[1]>=240
    specs=list(map(int,anchors.split(',')))
    assert len(specs)==12
    members.append(dict(portrait=[x,y,r-x],poses=[validate(name,*specs[i:i+4],int(anchorsize)) for i in (0,4,8)]))
assert len(members)==4
foes=[[None]*12 for _ in robots]
for row,offset,name,numbers in re.findall(r'row\(foes\[(\d)\],(\d),load\(files,"Likeness/([^"]+)",2\),([\d,\s]+)\);',source):
    values=list(map(int,numbers.split(',')))
    span=values[0]
    assert name.startswith(robots[int(row)]+'-')
    boundaries=[0,*values[1:4],2172]
    for j in range(4):
        foes[int(row)][int(offset)+j]=[name,boundaries[j],boundaries[j+1],values[4+j*2],values[5+j*2],span]
for row,slot,name,numbers in re.findall(r'foes\[(\d)\]\[(\d)\]=new Pose\(load\(files,"Likeness/([^"]+)",2\),([\d,\s]+)\);',source):
    assert name.startswith(robots[int(row)]+'-Support')
    foes[int(row)][int(slot)]=[name,*map(int,numbers.split(','))]
for actor,poses in zip(robots,foes):
    assert len({(data[0],data[1]) for data in poses})==12
    for data in poses:validate(*data)
    print(actor, '12 unique runtime windows, clear separators and aligned anchors')
assert set(alpha)=={m['poses'][0][0] for m in members}|{p[0] for row in foes for p in row}
print('PASS 4 portraits + 12 full body poses + 36 robot poses, 15 unmodified RGBA pages')
data={'cast':members,'foes':foes,'apk':hashlib.sha256(apk_path.read_bytes()).hexdigest()}
(PREVIEW/'poses.js').write_text('const data='+json.dumps(data,separators=(',',':'))+';\n')
