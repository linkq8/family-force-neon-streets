package com.familyforce.essa.tv;

import android.graphics.*;
import android.content.res.AssetManager;
import java.io.*;
import static com.familyforce.essa.tv.Bazaar.*;
import static java.lang.Math.*;

/** Source-space sprite windows. Stage props share a ground plane, including high throws. */
final class StreetArt {
    private final Rect[] frames=new Rect[34];
    // One transient texture, built on the asset thread. Keep a 2 px border
    // between source windows so filtered sampling never picks up a neighbour.
    private final Bitmap cache=Bitmap.createBitmap(1024,1024,Bitmap.Config.ARGB_8888);
    private int left=2,top=2,row;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    // Match the cool shadows and amber lamps on the market panorama.
    // Apply lighting once, in memory, with native alpha. No disk output.
    private final LightingColorFilter dusk=new LightingColorFilter(0xffb18e76,0xff100b1a);
    private final LightingColorFilter brass=new LightingColorFilter(0xffd2ac8d,0xff0f0a19);
    private final RectF dst=new RectF();
    private final float[] debris=new float[4*12];
    static final int[] WIDTH={94,87,92,75,65,52,54,66,47,59,92,83,55,78,70,94,114,132,330,275,129,59,61,62,173,132,112,63,108};
    StreetArt(AssetManager files)throws IOException{
        String last="";Bitmap page=null;int index=0;
        Canvas layer=new Canvas(cache);
        try(BufferedReader in=new BufferedReader(new InputStreamReader(files.open("Bazaar/sprites.txt")))){
            String s;
            while((s=in.readLine())!=null){
                String[] a=s.split(" ");
                if(!last.equals(a[0])){
                    if(page!=null)page.recycle();
                    last=a[0];page=read(files,"Bazaar/"+last);
                }
                int l=Integer.parseInt(a[1]),t=Integer.parseInt(a[2]);
                tile(layer,index++,page,new Rect(l,t,Integer.parseInt(a[3]),Integer.parseInt(a[4])));
            }
        }
        if(index!=32)throw new IOException("Market frame count");
        page.recycle();page=read(files,"Relay/side");
        tile(layer,32,page,new Rect(1011,315,1158,411));
        tile(layer,33,page,new Rect(1178,310,1278,408));
        page.recycle();p.setColorFilter(null);layer.setBitmap(null);cache.prepareToDraw();
    }
    private void tile(Canvas layer,int id,Bitmap page,Rect src)throws IOException{
        if(left+src.width()+2>cache.getWidth()){left=2;top+=row+4;row=0;}
        if(top+src.height()+2>cache.getHeight())throw new IOException("Market texture overflow");
        Rect rect=new Rect(left,top,left+src.width(),top+src.height());
        frames[id]=rect;
        p.setColorFilter(id>=HYDRANT&&id!=LID?dusk:brass);
        layer.drawBitmap(page,src,rect,p);
        row=max(row,src.height());left=rect.right+4;
    }
    static Bitmap read(AssetManager files,String path)throws IOException{
        try(InputStream stream=files.open(path+".png")){
            Bitmap b=BitmapFactory.decodeStream(stream);
            if(b==null||!b.hasAlpha()||b.getWidth()!=2172||b.getHeight()!=724)throw new IOException(path);
            return b;
        }
    }
    void sprite(Canvas c,int i,float x,float y,float w,int alpha){
        Rect b=frames[i];
        dst.set(x-w*.5f,y-w*b.height()/b.width(),x+w*.5f,y);
        p.setColor(Color.WHITE);p.setAlpha(alpha);
        c.drawBitmap(cache,b,dst,p);
    }
    void shade(Canvas c,float x,float y,float w){
        p.setColor(0x34120823);c.drawOval(x-w*.64f,y-6,x+w*.50f,y+7,p);
        p.setColor(0x6815081b);c.drawOval(x-w*.43f,y-4,x+w*.41f,y+3,p);
    }
    // prepareToDraw requests the texture upload but doesn't exercise
    // the tilted bitmap / ellipse pipelines. Prime both once under the
    // opaque opening artwork, before a player can start an encounter.
    private boolean primed;
    void prime(Canvas c){
        if(primed||!c.isHardwareAccelerated())return;
        primed=true;
        int saved=c.save();
        c.clipRect(0,0,132,110);
        shade(c,64,90,84);
        sprite(c,HYDRANT,64,90,52,255);
        baseline(c,64,-.19f);
        shade(c,64,90,84);
        sprite(c,32,64,96,104,255);
        c.scale(1,.72f,64,80);
        sprite(c,PIPE,64,80,68,255);
        c.restoreToCount(saved);
    }
    void held(Canvas c,Bazaar m,Fight h){
        Part t=m.hand[h.seat];if(t==null||h.action==Fight.DOWN||h.action==Fight.BURST||h.health==0)return;
        float progress=h.action==Fight.PUNCH?(float)sin(PI*min(1,h.age/15f)):0;
        float w=WIDTH[t.id]*(t.id==SHIELD||t.id==LID?1.22f:1);
        boolean longTool=t.id<=WRENCH||t.id==BOARD;
        w*=.45f+.55f*h.hero.scale;
        float y=h.y-h.z-(h.action==Fight.BLOCK?154:130)*h.hero.scale;
        int save=c.save();c.translate(h.x+h.face*((h.action==Fight.BLOCK?28:39)+58*progress)*h.hero.scale,y);
        c.scale(h.face,1);
        if(t.id==PIPE||t.id==BAT||t.id==BOARD||t.id==WRENCH)c.rotate(-56+65*progress);
        sprite(c,t.id,longTool?w*.37f:10,frames[t.id].height()*w/frames[t.id].width()*.52f,w,255);
        c.restoreToCount(save);
    }
    void crowd(Canvas c,Bazaar m){
        int t=m.age;
        if(m.wave==0&&t<103){
            // Shoppers run behind the curb, away from the playable lanes.
            if(t<20)sprite(c,28,828,407,68,233);
            else{
                int f=(t/6)%4;float x=828-9.3f*(t-20);
                sprite(c,f==0?29:f==2?31:30,x,407-(f%2)*4,f==0?95:f==2?83:68,min(235,(103-t)*11));
            }
        }else if(m.wave==1){
            float kiosk=m.local(PAVILION);
            if(!m.rescued)sprite(c,26,kiosk,409,78,250);
            else if(m.stall>0)sprite(c,26,kiosk-min(145,(80-m.stall)*3),417,79,min(230,m.stall*12));
        }
        if(m.wave==2&&m.stolen==1&&m.f.foes[1].hp>0){
            Fight.Enemy e=m.f.foes[1];sprite(c,CELL,e.x-35,e.y-e.z-66,53,255);
        }
    }
    void scene(Canvas c,Bazaar m,boolean motion,boolean busy){
        int t=m.age;
        if(m.wet>0){
            float k=min(1,m.wet/32f);
            p.setColor(m.live>0?0x6944e3fb:0x4e3991c5);
            c.drawOval(m.waterX-57,m.waterY-31,m.waterX+298*k,m.waterY+44,p);
            for(int i=0;i<(busy?7:14);i++){
                float a=((t*4+i*7)%100)*.01f;
                float x=m.waterX+270*a*k,y=m.waterY-51*(1-a)-112*a*(1-a)+i%4*5;
                p.setColor(i%2==0?0xa784e4fb:0x88ffffff);p.setStrokeWidth(i%3+2);
                c.drawLine(x,y,x+16*k,y+2+9*a,p);
                c.drawCircle(x,y+10+i%4*4,2,p);
            }
            sprite(c,HYDRANT,m.waterX,m.waterY,52,201);
        }
        if(m.live>0){
            p.setColor(0xa7ffdd82);p.setStrokeWidth(2);
            for(int i=0;i<9;i++){
                float x=m.arcX+(i-4)*(m.wet>0?38:10);
                float y=m.arcY+(float)sin(t*.41+i)*10;
                c.drawLine(x,y,x+7,y-14,p);c.drawLine(x+7,y-14,x+16,y-6,p);
            }
        }
        if(m.hasVent)vent(c,m,motion);
        crowd(c,m);
        scenery(c,m,motion);
    }
    private void vent(Canvas c,Bazaar m,boolean motion){
        int t=m.age,v=m.vent;
        shade(c,m.wellX,m.wellY,112);
        p.setColor(0xff141622);c.drawOval(m.wellX-51,m.wellY-12,m.wellX+51,m.wellY+12,p);
        if(v>0){
            int save=c.save();c.translate(m.wellX+(v<=WARNING[m.level]&&motion?t%4-2:0),m.wellY);c.scale(1,.25f);
            sprite(c,LID,0,47,102,186);c.restoreToCount(save);
        }
        if(v<=WARNING[m.level]||m.ambush>0&&m.wave==0){
            float u=v>0?1-(float)v/WARNING[m.level]:1;
            for(int i=0;i<8;i++){
                float a=((t*2+7*i)%47)/47f;
                p.setColor(0x48d9faff);p.setAlpha((int)(104*(1-a)));
                c.drawCircle(m.wellX-37+i*10+(float)sin(t*.12+i)*7,m.wellY-8-a*u*(v>0?69:184),5+12*a,p);
            }
        }
    }
    // Keep posts vertical. Slide the two feet along the ground plane
    // instead of rotating the entire object and leaving one end floating.
    static void baseline(Canvas c,float x,float slope){
        c.translate(x,0);c.skew(0,slope);c.translate(-x,0);
    }
    private Part pending;
    void fenceThrough(Canvas c,Bazaar m,float depth,boolean motion){
        Part s=pending;
        if(s==null||s.y>depth)return;
        pending=null;
        float x=s.x,y=s.y;
        int save=c.save();
        baseline(c,x,m.barSlope(s));
        p.setColor(0x47190c26);c.drawOval(x-58,y-5,x+56,y+9,p);
        p.setColor(0x8c120c21);
        for(int foot=-1;foot<=1;foot+=2)c.drawOval(x+foot*36-14,y-4,x+foot*36+14,y+3,p);
        if(s.flinch>0&&motion)c.translate(s.flinch%2==0?2:-2,0);
        sprite(c,32,x,y+8,104,s.flinch>0?208:255);
        if(s.hp<s.max){
            p.setColor(0xd52a1824);p.setStrokeWidth(3);
            c.drawLine(x-11,y-38,x+1,y-27,p);c.drawLine(x+1,y-27,x-5,y-19,p);
        }
        c.restoreToCount(save);
    }
    private void scenery(Canvas c,Bazaar m,boolean motion){
        pending=null;
        int t=m.age;
        for(Part s:m.things){
            if(s.owner>=0||s.id==GRATE||s.hp==0&&s.timer==0)continue;
            int id=s.id;float x=s.x,y=s.y,w=WIDTH[id];
            if(id==TRUCK&&motion)x+=max(0,460-12*t);
            if(id==BAR&&s.hp>0){pending=s;continue;}
            if(s.hp==0){
                if(id==DOOR){
                    p.setColor(0xf50a101f);c.drawRect(x-64,y-116,x+64,y,p);
                    p.setColor(0xffe99b39);c.drawRect(x-64,y-116,x+64,y-110,p);
                    float raised=min(116,(9999-s.timer)*7);
                    if(raised<116){
                        int clip=c.save();c.clipRect(x-64,y-116,x+64,y);
                        sprite(c,DOOR,x,y-raised,w,255);c.restoreToCount(clip);
                    }
                }
                if(id==CAR){sprite(c,CAR,x,y,w,146);p.setColor(0x90ff9646);c.drawCircle(x-119,y-36,6+t%8,p);}
                if(s.timer<=28){
                    if(id==LIGHT||id==BIKE||id==BAR||id==CHAIR){
                        int save=c.save();if(id==BAR)baseline(c,x,m.barSlope(s));c.rotate((28-s.timer)*3.2f,x,y);
                        sprite(c,id==BAR?32:id,x,id==BAR?y+8:y,id==BAR?104:w,min(255,s.timer*16));c.restoreToCount(save);
                    }
                    fragments(c,x,y,s.timer,id==GLASS?0xa4a1f8ff:0xc5ffbb65);
                }
                continue;
            }
            int save=c.save();
            if(!s.portable()){
                if(id==CART)baseline(c,x,m.pitch(x,y)*.24f);
                if(id==HYDRANT)w=52;
                if(id==DRUM)w*=.94f;
                if(id!=SIGN)shade(c,x,y,w*.84f);
                if(s.flinch>0&&motion&&id!=DOOR)x+=s.flinch%2==0?2:-2;
            }else{
                boolean resting=!s.airborne&&s.z==0;
                boolean shaft=id<=WRENCH||id==BOARD||id==GUN||id==ARM;
                if(resting&&shaft)baseline(c,x,m.pitch(x,y)*.32f);
                if(s.uses!=0){
                    float contact=shaft?.52f:id==LID||id==SHIELD?.54f:.34f;
                    shade(c,x,y,w*contact);
                }
                y-=s.z;
                if(id==LID&&s.z>1)c.rotate(t*15,x,y-w*.5f);
                if(id==GUN&&s.uses==0){
                    p.setColor(0x91ff9d38);c.drawRoundRect(x-19,y-5,x+19,y+5,5,5,p);
                    p.setColor(0xfffff2a5);c.drawRoundRect(x-12,y-2,x+12,y+2,2,2,p);
                    c.restoreToCount(save);continue;
                }
                if(s.airborne&&id!=GUN)c.rotate(t*23,x,y-w*.33f);
                if(s.airborne&&s.vx<0&&id==GUN)c.scale(-1,1,x,y);
                if(resting){
                    w*=Fight.clamp(.64f+(s.y-450)*.0008f,.64f,.77f);
                    if(id==SHIELD||id==LID)c.scale(1,.30f,x,y);
                    if(shaft)c.scale(1,.72f,x,y);
                }
            }
            if(id==DRUM)y+=5; // Transparent cell padding below the drum.
            if(id==DOOR&&m.wave==2&&t<46){
                int clip=c.save();c.clipRect(x-w/2,y-116,x+w/2,y);
                p.setColor(0xe4071020);c.drawRect(x-w/2,y-116,x+w/2,y,p);
                sprite(c,id,x,y-min(105,6*(46-t)),w,255);
                c.restoreToCount(clip);c.restoreToCount(save);continue;
            }

            if(id==SIGN&&motion)c.rotate(1.6f*(float)sin(t*.056),x,y-41);

            // Damage cracks the surface without tipping a fixed cabinet.
            sprite(c,id==DRUM?33:id,x,y,w,id==GLASS?158:s.flinch>0?191:s.portable()&&id!=LID?min(255,(420-m.level*40-s.resting)*9):255);
            if(id==DOOR){
                for(int i=0;i<2;i++)if(s.hp>i){
                    float latch=x-32+i*64;
                    p.setColor(0xff382133);c.drawRoundRect(latch-8,y-53,latch+8,y-35,3,3,p);
                    p.setColor(0xffffce68);c.drawRoundRect(latch-6,y-48,latch+6,y-37,2,2,p);
                    p.setColor(0xff573229);c.drawCircle(latch,y-43,2,p);
                }
            }else if(id==TRUCK||id==CAR&&m.alarm>0){
                p.setColor(0xadff633a);
                if((t/12)%2==0)c.drawCircle(x-w*.41f,y-38,7,p);
            }else if(s.hp<s.max){
                p.setColor(0xed151329);p.setStrokeWidth(3);
                c.drawLine(x-14,y-60,x+8,y-45,p);c.drawLine(x+8,y-45,x-3,y-22,p);
            }
            c.restoreToCount(save);
        }
        if(m.blast>0)fragments(c,m.bangX,m.bangY,m.blast,m.gun==DRUM?0xe8ff9a51:0xdd99f9ff);
        if(m.magnet>0)sprite(c,MAGNET,m.pullX,m.pullY-10,58,217);
        if(m.fog>0)for(int i=0;i<8;i++){
            p.setColor(0x47cce8f9);c.drawCircle(m.bangX+i*20-80,m.bangY-48-(73-m.fog)-i%3*16,19,p);
        }
    }
    private void fragments(Canvas c,float x,float y,int ticks,int tint){
        float a=28-ticks;
        for(int i=0;i<12;i++){
            float vx=(i-5.5f)*.78f,vy=-3-(i*5%7);
            int j=4*i;
            debris[j]=x+a*vx;debris[j+1]=y-43+vy*a+.286f*a*a;
            debris[j+2]=debris[j]+vx*1.7f;debris[j+3]=debris[j+1]+vy+a*.36f;
        }
        p.setColor(tint);p.setAlpha(min(210,ticks*13));p.setStrokeWidth(3);c.drawLines(debris,p);
    }
}
