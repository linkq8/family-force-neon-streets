package com.familyforce.essa.tv;

import android.content.res.AssetManager;
import android.graphics.*;
import java.io.*;

/** Hand-measured source windows and foot pivots, in the untouched 2172 x 724 PNGs. */
final class HeroArt {
    private static final class Key {
        final Bitmap page;
        final Rect source;
        final int x,y,reference;
        Key(Bitmap page,int l,int r,int x,int y,int reference){
            this.page=page;this.x=x;this.y=y;this.reference=reference;
            int sample=2172/page.getWidth();
            source=new Rect(l/sample,0,r/sample,724/sample);
        }
    }
    private final AssetManager assets;
    private final Key[][] poses=new Key[5][StrikeMotion.COUNT+1];
    private final Footwork walk=new Footwork();
    private final Bitmap[][] soles=new Bitmap[5][8];
    private final RectF target=new RectF();
    private final Paint ink=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final boolean[] loaded=new boolean[4];
    private static final int ADAM_AIR=StrikeMotion.COUNT;
    HeroArt(AssetManager files)throws IOException{
        assets=files;
        // Only ready/attack art is resident for all four choices.
        Bitmap royal=page("Royal/Adam-royal-v2",2);
        poses[1][0]=new Key(royal,810,1360,1060,674,592);
        sheet(2,"Shaikha-key",0,505,570,1050,1560,371,633,808,633,1292,633,1757,633);
        sheet(3,"Sulaiman-key",0,482,570,1050,1575,363,620,821,620,1284,620,1747,620);
        sheet(4,"Sulaiman-left",0,461,600,1040,1530,377,601,815,601,1315,601,1811,601);
    }
    private Bitmap page(String name,int sample)throws IOException{
        try(InputStream in=assets.open(name.contains("/")?name+".png":"Heroes/"+name+"-v1.png")){
            BitmapFactory.Options opts=new BitmapFactory.Options();
            opts.inSampleSize=sample;
            Bitmap b=BitmapFactory.decodeStream(in,null,opts);
            if(b==null||b.getWidth()!=2172/sample||b.getHeight()!=724/sample||!b.hasAlpha())throw new IOException(name);
            b.prepareToDraw();
            return b;
        }
    }
    private void sheet(int index,String name,int first,int reference,int b,int c,int d,int... anchors)throws IOException{
        Bitmap bitmap=page(name,2);
        int[] edge={0,b,c,d,2172};
        for(int n=0;n<4;n++)poses[index][first+n]=new Key(bitmap,edge[n],edge[n+1],anchors[2*n],anchors[2*n+1],reference);
    }
    private void gait(int i,String label,String side,int span,int x1,int y1,int x2,int y2,
                      int other,int l3,int r3,int x3,int y3,int l4,int r4,int x4,int y4)throws IOException{
        Bitmap start=page(label+"-walk"+side,2),end=page(label+"-opposite"+side,2);
        Key[] k=poses[i];
        k[8]=new Key(start,0,595,x1,y1,span);
        k[9]=new Key(start,610,1060,x2,y2,span);
        k[10]=new Key(end,l3,r3,x3,y3,other);
        k[11]=new Key(end,l4,r4,x4,y4,other);
        if(i==4){
            k[12]=new Key(end,596,1104,834,659,other);
            k[13]=new Key(start,1620,2172,1846,645,span);
        }else{
            k[12]=new Key(end,620,1080,i==2?861:810,i==2?651:664,other);
            k[13]=new Key(end,1600,2172,i==2?1794:1790,i==2?651:668,other);
        }
    }
    void select(Hero h){
        if(loaded[h.ordinal()])return;
        try{
            switch(h){
                case ADAM:
                    sheet(1,"Royal/Adam-core-v2",1,532,508,1060,1586,266,638,748,638,1254,636,1810,555);
                    poses[1][ADAM_AIR]=poses[1][4];
                    sheet(1,"Royal/Adam-skills-v2",4,517,500,1008,1490,268,628,756,627,1266,628,1820,617);
                    sheet(1,"Royal/Adam-strike-v2",StrikeMotion.SHORT,578,550,1110,1550,279,648,770,648,1294,648,1794,648);
                    sheet(1,"Royal/Adam-box-v2",StrikeMotion.WIND,591,580,1060,1540,345,669,826,669,1280,669,1736,669);
                    sheet(1,"Royal/Adam-stepA-v2",8,528,560,1080,1560,331,627,833,627,1300,627,1777,627);
                    sheet(1,"Royal/Adam-stepB-v2",12,567,564,1100,1600,314,651,816,651,1346,651,1842,651);
                    break;
                case SHAIKHA:
                    sheet(2,"Strikes/Shaikha-strike-v1",StrikeMotion.SHORT,530,580,1100,1510,359,646,805,646,1290,645,1727,646);
                    sheet(2,"Strikes/Shaikha-box-v1",StrikeMotion.WIND,536,600,1080,1540,367,640,835,640,1314,640,1778,640);
                    sheet(2,"Shaikha-skills",4,504,525,1060,1520,308,624,821,628,1362,630,1826,607);
                    gait(2,"Shaikha","",503,379,626,846,627,553,0,619,373,652,1100,1550,1327,651);
                    break;
                case SULAIMAN:
                    sheet(3,"Strikes/Sulaiman-strike-v1",StrikeMotion.SHORT,490,582,1110,1510,365,627,815,627,1301,628,1713,628);
                    sheet(3,"Strikes/Sulaiman-box-v2",StrikeMotion.WIND,494,600,1040,1500,403,627,833,627,1256,627,1668,627);
                    sheet(3,"Sulaiman-skills",4,466,540,1090,1530,342,582,804,567,1335,583,1832,577);
                    sheet(4,"Strikes/SulaimanLeft-strike-v1",StrikeMotion.SHORT,505,540,1100,1510,375,633,840,629,1320,632,1793,632);
                    sheet(4,"Strikes/SulaimanLeft-box-v1",StrikeMotion.WIND,479,620,1070,1500,410,621,853,621,1309,621,1802,621);
                    sheet(4,"Sulaiman-skillsLeft",4,535,450,1061,1520,254,622,732,581,1273,622,1805,613);
                    gait(3,"Sulaiman","",480,369,618,814,621,595,0,600,341,664,1100,1540,1322,668);
                    gait(4,"Sulaiman","Left",555,345,645,842,641,590,0,566,329,659,1140,1620,1358,666);
                    // Camera sees the anatomical left leg. Plant it before the right leg passes.
                    Key[] left=poses[4];
                    Key swing=left[9];left[9]=left[11];left[11]=swing;
                    break;
                default:break;
            }
            if(h!=Hero.ESSA)for(int row=h.ordinal();row<=(h==Hero.SULAIMAN?4:h.ordinal());row++){
                for(int k=0;k<(h==Hero.ADAM?8:6);k++){
                    Key source=poses[row][8+k];
                    Rect s=source.source;
                    Bitmap slice=Bitmap.createBitmap(source.page,s.left,s.top,s.width(),s.height());
                    slice.prepareToDraw();soles[row][k]=slice;
                }
            }
            loaded[h.ordinal()]=true;
        }catch(IOException e){throw new IllegalStateException("Missing key poses for "+h,e);}
    }
    private final Drape drape=new Drape();
    boolean fabric;
    private void draw(Canvas c,Hero hero,int key,float x,float y,float height,int face,int alpha,Fight f){
        boolean separateLeft=hero==Hero.SULAIMAN&&face<0;
        Key k=poses[separateLeft?4:hero.ordinal()][key];
        float scale=height/k.reference;
        int state=c.save();c.translate(x,y);
        if(face<0&&!separateLeft)c.scale(-1,1);
        int sample=2172/k.page.getWidth();
        target.set((k.source.left*sample-k.x)*scale,-k.y*scale,(k.source.right*sample-k.x)*scale,(724-k.y)*scale);
        ink.setAlpha(alpha);
        if(f.walkingPose()){
            walk.settle=f.settleAmount();
            walk.evaluate(hero,face,f.walk,key-8,target.left,target.top,target.width(),target.height());
            c.drawBitmapMesh(soles[separateLeft?4:hero.ordinal()][key-8],
                Footwork.COLS,Footwork.ROWS,walk.vertices,0,null,0,ink);
        }else if(fabric&&alpha==255&&(hero==Hero.SULAIMAN||hero==Hero.SHAIKHA)
                &&(f.action==Fight.FREE||f.action==Fight.LEAP||f.action==Fight.DASH))
            drape.pose(c,k.page,k.source,target,ink,hero,height,f.clock,separateLeft?1:-1,
                f.action==Fight.FREE?(f.moving?.72f:.18f+.14f*(float)Math.sin(f.clock*.049+hero.ordinal())):1);
        else c.drawBitmap(k.page,k.source,target,ink);
        c.restoreToCount(state);
    }
    void fighter(Canvas c,Fight f,int alpha){
        int key=0,t=f.age;
        float x=f.x,y=f.y-f.z,height=211*f.hero.scale;
        switch(f.action){
            case Fight.FREE:
                if(f.walkingPose()){
                    key=MarketMotion.heroStep(f.hero,f.walk,f.face);
                }
                else{
                    height+=1.6f*(float)Math.sin(f.clock*.085+f.hero.ordinal());
                    int beat=(f.clock+f.hero.ordinal()*71)%320;
                    if(beat>=281&&beat<302&&f.lead.breakup.age==0)key=4;
                }
                break;
            case Fight.PUNCH:
            case Fight.KICK:
            case Fight.LEAP:
                key=f.air&&t>=11&&t<=23?(t<15?StrikeMotion.DRIVE:StrikeMotion.CROSS):StrikeMotion.key(f.action,t,f.hero==Hero.ADAM);
                if(f.hero==Hero.ADAM&&key==StrikeMotion.AIR)key=ADAM_AIR;
                x+=StrikeMotion.shift(f);
                break;
            case Fight.DASH: key=t<3?4:t<12?1:0;break;
            case Fight.BLOCK:key=4;break;
            case Fight.BURST:
                key=t<4?4:t<9?1:t<22?5:t<26?1:0;
                if(f.hero==Hero.SULAIMAN)y-=18*MarketMotion.pulse(t,7,13,24);
                if(f.hero==Hero.ADAM&&t>=6&&t<10)key=StrikeMotion.WIND;
                break;
            case Fight.HURT:key=t<11?6:t<15?4:0;break;
            case Fight.DOWN:key=t<10?6:7;break;
        }
        draw(c,f.hero,key,x,y,height,f.face,alpha,f);
    }
}
