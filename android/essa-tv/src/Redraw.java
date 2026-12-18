package com.familyforce.essa.tv;

import android.content.res.AssetManager;
import android.graphics.*;
import java.io.*;

/** Direct source windows for the TV preview. Coordinates use the original 2172 x 724 pages. */
final class Redraw {
    private static final class Pose {
        final Bitmap page;
        final Rect window;
        final int dx, feet, height;
        Pose(Bitmap page,int l,int r,int pivot,int y,int span){
            this.page=page;
            int sample=2172/page.getWidth();
            window=new Rect(l/sample,0,r/sample,page.getHeight());
            dx=window.left*sample-pivot;feet=y;height=span;
        }
    }
    private final Pose[] essa=new Pose[StrikeMotion.COUNT];
    private final Bitmap[] strides=new Bitmap[4];
    private static final int COLS=16,ROWS=24;
    private final float[] joints=new float[2*(COLS+1)*(ROWS+1)];
    private final Pose[][] foes=new Pose[3][12];
    // Source pixels in the sampled guard pages, independent of the old actor assets.
    private final Rect[] heads={new Rect(110,89,206,185),new Rect(80,67,189,176),new Rect(93,62,179,148)};
    private final Paint ink=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF dest=new RectF();
    private static final int[] FOE_HEIGHT={202,196,238};

    private static Bitmap load(AssetManager files,String name,int sample)throws IOException{
        try(InputStream in=files.open((name.contains("/")?"":"Redraw/")+name+".png")){
            BitmapFactory.Options options=new BitmapFactory.Options();
            options.inSampleSize=sample;
            Bitmap b=BitmapFactory.decodeStream(in,null,options);
            if(b==null||!b.hasAlpha()||b.getWidth()*sample!=2172||b.getHeight()*sample!=724)
                throw new IOException("Invalid preview page "+name);
            b.prepareToDraw();
            return b;
        }
    }
    private static void row(Pose[] poses,int start,Bitmap b,int span,int l,int m,int r,int... xy){
        int[] edges={0,l,m,r,2172};
        for(int i=0;i<4;i++)poses[start+i]=new Pose(b,edges[i],edges[i+1],xy[i*2],xy[i*2+1],span);
    }
    Redraw(AssetManager files)throws IOException{
        row(essa,0,load(files,"Essa-guard-v1",2),569,520,990,1600,282,650,761,650,1269,650,1772,650);
        row(essa,4,load(files,"Essa-defense-v1",2),571,430,1002,1480,216,646,720,640,1270,646,1832,646);
        row(essa,8,load(files,"Essa-combo-v1",2),570,500,1100,1560,229,668,765,668,1330,668,1808,589);
        Bitmap near=load(files,"Essa-walk-a-v1",2),far=load(files,"Essa-walk-b-v1",2);
        essa[12]=new Pose(near,0,556,310,653,581);
        essa[13]=new Pose(near,1110,1580,1314,653,581);
        essa[14]=new Pose(far,548,1160,843,671,615);
        essa[15]=new Pose(far,1640,2172,1876,671,615);
        for(int n=0;n<4;n++){
            Pose pose=essa[12+n];
            Rect r=pose.window;
            strides[n]=Bitmap.createBitmap(pose.page,r.left,r.top,r.width(),r.height());
            strides[n].prepareToDraw();
        }
        row(essa,StrikeMotion.SHORT,load(files,"Strikes/Essa-strike-v1",2),558,
            556,1120,1510,330,645,803,644,1263,642,1708,642);
        row(essa,StrikeMotion.WIND,load(files,"Strikes/Essa-box-v1",2),563,
            578,1012,1470,355,644,783,643,1227,643,1718,645);
        row(foes[0],0,load(files,"Likeness/Grunt-Guard-v1",2),366,544,1086,1630,
            297,531,791,531,1311,531,1903,531);
        row(foes[1],0,load(files,"Likeness/LanternCourier-Guard-v1",2),412,544,1086,1630,
            271,564,765,563,1296,563,1932,564);
        row(foes[2],0,load(files,"Likeness/MarketEnforcer-Guard-v1",2),417,544,1070,1620,
            273,560,760,560,1278,560,1887,560);
        row(foes[0],4,load(files,"Likeness/Grunt-Stride-v1",2),426,544,1086,1630,
            284,583,799,583,1351,583,1874,583);
        // The near knee crosses the far support boot on this half-cycle.
        foes[0][7]=new Pose(load(files,"Likeness/Grunt-Support-v1",2),544,1086,812,538,377);
        row(foes[1],4,load(files,"Likeness/LanternCourier-Stride-v2",2),412,544,1086,1630,
            278,575,786,571,1316,571,1852,571);
        foes[1][6]=new Pose(load(files,"Likeness/LanternCourier-Support-v2",2),0,544,282,567,414);
        row(foes[2],4,load(files,"Likeness/MarketEnforcer-Stride-v1",2),478,544,1086,1630,
            261,604,791,603,1357,603,1890,603);
        row(foes[0],8,load(files,"Likeness/Grunt-Impact-v1",2),373,540,1090,1580,
            286,543,759,543,1381,543,1854,549);
        row(foes[1],8,load(files,"Likeness/LanternCourier-Impact-v1",2),370,540,1090,1560,
            247,544,752,544,1346,547,1850,548);
        row(foes[2],8,load(files,"Likeness/MarketEnforcer-Impact-v1",2),396,498,1060,1530,
            259,549,722,549,1320,549,1820,553);
    }
    void portrait(Canvas c,int type,RectF bounds){
        ink.setAlpha(255);
        c.drawBitmap(foes[type][0].page,heads[type],bounds,ink);
    }
    private void draw(Canvas c,Pose pose,float x,float y,float h,int face,int opacity,float angle){
        float k=h/pose.height;
        int save=c.save();
        c.translate(Math.round(x),Math.round(y));c.scale(face,1);
        if(angle!=0)c.rotate(angle,0,-h*.42f);
        dest.set(pose.dx*k,-pose.feet*k,(pose.dx+pose.window.width()*(2172/pose.page.getWidth()))*k,(724-pose.feet)*k);
        ink.setAlpha(opacity);c.drawBitmap(pose.page,pose.window,dest,ink);
        c.restoreToCount(save);
    }
    // The weight-bearing boot travels back at ground speed. During passing,
    // lower the free knee and boot independently of the support leg and head.
    private void stride(Canvas c,Fight f,int alpha){
        int key=MarketMotion.heroStep(Hero.ESSA,f.walk,f.face),index=key-12;
        Pose pose=essa[key];
        float scale=211f/pose.height;
        float time=f.walk-index*.25f;
        if(time>.5f)time-=1;
        boolean passing=(index&1)!=0;
        float rise=.4f*MarketMotion.lift(f.walk);
        float torso=1.9f*MarketMotion.sway(f.walk);
        int at=0;
        for(int j=0;j<=ROWS;j++){
            float y=(724f*j/ROWS-pose.feet)*scale;
            float lower=Fight.clamp((y+104)/98,0,1);
            float weight=lower*lower*(3-2*lower);
            for(int i=0;i<=COLS;i++){
                float x=(pose.dx+2f*pose.window.width()*i/COLS)*scale;
                float swing=passing?Fight.clamp((x-4)/19,0,1):0;
                float side=Fight.clamp(x/21,-1,1);
                // At the broad far contact the heel is 15 px farther out
                // than on the opposite source. Close the stride from the hip.
                float travel=Fight.clamp(time*168,-13,13);
                float advance=passing?weight*(travel*(swing*1.15f-1)-swing*3):
                    -weight*(travel*.62f+side*((index==2?13:1)+Math.abs(travel)*.36f));
                float drop=swing*Fight.clamp((y+107)/54,0,1)*(index==1?13:16);
                joints[at++]=x+advance+torso*(1-weight);
                joints[at++]=y+drop-rise*(1-weight);
            }
        }
        c.save();c.translate(f.x,f.y-f.z);c.scale(f.face,1);
        ink.setAlpha(alpha);
        c.drawBitmapMesh(strides[index],COLS,ROWS,joints,0,null,0,ink);
        c.restore();
    }
    void fighter(Canvas c,Fight f,int alpha){
        int t=f.age,key=0;
        float x=f.x,y=f.y-f.z,h=211;
        switch(f.action){
            case Fight.FREE:
                if(f.moving){
                    stride(c,f,alpha);return;
                }
                else h+=1.35f*(float)Math.sin(f.clock*.092);
                break;
            case Fight.PUNCH:
            case Fight.KICK:
            case Fight.LEAP:
                key=f.air&&t>=11&&t<=23?(t<15?StrikeMotion.DRIVE:StrikeMotion.CROSS):StrikeMotion.key(f.action,t,true);
                x+=StrikeMotion.shift(f);
                break;
            case Fight.BLOCK:key=4;break;
            case Fight.DASH:key=t<2?1:t<12?8:1;break;
            case Fight.BURST:key=t<4?4:t<10?10:t<22?5:t<26?1:0;break;
            case Fight.HURT:key=t<11?6:t<15?4:0;break;
            case Fight.DOWN:key=t<11?6:7;break;
        }
        draw(c,essa[key],x,y,h,f.face,alpha,0);
    }
    void enemy(Canvas c,Fight.Enemy e,int clock,int opacity){
        float h=FOE_HEIGHT[e.type],x=e.x,y=e.y,angle=0;
        int key=MarketMotion.enemyKey(e),t=e.age;
        switch(e.state){
            case Fight.READY:
                if(e.moving)y-=MarketMotion.lift(e.walk)*(e.boss?.7f:1f);
                else h+=1.8f*(float)Math.sin(clock*.09+e.type);
                break;
            case Fight.WINDUP:
            case Fight.STRIKE:
                x-=e.face*(e.armored?13:6)*MarketMotion.brace(e);
                if(e.state==Fight.STRIKE){
                    float thrust=MarketMotion.pulse(t,0,8,21);
                    x+=e.face*(e.boss?20:12)*thrust;
                    if(e.pattern==Fight.RUSH)y-=10*thrust;
                }
                break;
            case Fight.RECOIL:
                if(e.ice==0)y-=7*MarketMotion.pulse(t,0,4,e.boss?9:14);
                break;
            case Fight.FALL:
                y-=16*MarketMotion.pulse(t,0,5,13)+4*MarketMotion.pulse(t,15,17,21);
                opacity=Math.min(opacity,Math.max(0,(56-t)*12));
                break;
        }
        draw(c,foes[e.type][key],x,y,h,e.face,opacity,angle);
    }
}
