package com.familyforce.essa.tv;

import android.content.res.AssetManager;
import android.graphics.*;
import java.io.*;

/** TV preview: draw the original, untouched RGBA pages. All coordinates are source pixels. */
final class Encore {
    final Bitmap crate;
    private final Bitmap[] faces=new Bitmap[3], powers=new Bitmap[3];
    private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF dst=new RectF();
    private final Rect src=new Rect();
    private static final String[] NAMES={"Essa","Adam","Shaikha"};
    // Source divisions, foot anchors, baseline and calibrated standing height.
    private static final int[][] READY={
        {642,1088,1578,2172,840,1344,1840,651,570},
        {653,1090,1540,2172,860,1320,1781,641,577},
        {614,1090,1558,2172,855,1330,1792,646,558}};
    private static final int[][] POWER={
        {0,510,973,1620,2172,275,748,1240,1850,661,545},
        {0,553,1012,1592,2172,304,803,1280,1820,645,552},
        {0,530,1000,1592,2172,336,808,1275,1826,630,510}};
    private final Bitmap[] hands=new Bitmap[3],legs=new Bitmap[3];
    private static final int[][] HAND={
        {0,482,1030,1540,2172,245,710,1290,1796,651,565},
        {0,549,1088,1576,2172,306,793,1310,1836,644,557},
        {0,574,1060,1530,2172,363,815,1292,1779,637,512}};
    private static final int[][] LEG={
        {0,506,1014,1510,2172,270,741,1231,1749,655,587},
        {0,550,1022,1500,2172,321,753,1225,1721,664,596},
        {0,579,1030,1500,2172,356,770,1215,1729,632,511}};
    // Negative indices keep the original contact drawings and their calibrated pivots.
    private static final int[] HAND_TRANSITION={0,0,-1,-1,-1,1,-1,-1,-1,2,-1,-1,-1,3,-1,-1,2,0,0,0};
    private static final int[] LEG_TRANSITION={0,0,1,1,-1,-1,2,2,-1,3,-1,-1,-1,-1,3,-1,2,2,-1,1,1,0,0,-1,-1,-1,-1};
    private void transition(Canvas c,Fight f,int alpha,int frame,boolean hand){
        int i=f.hero.ordinal();
        int[] r=hand?HAND[i]:LEG[i];
        float k=211*f.hero.scale/r[10];
        float x=f.x+StrikeMotion.shift(f),feet=f.y-f.z;
        src.set(r[frame]/2,0,r[frame+1]/2,362);
        float pivot=r[frame+5],base=r[9];
        dst.set((2*src.left-pivot)*k,-base*k,(2*src.right-pivot)*k,(724-base)*k);
        int state=c.save();c.translate(x,feet);c.scale(f.face,1);
        paint.setAlpha(alpha);
        c.drawBitmap((hand?hands:legs)[i],src,dst,paint);
        c.restoreToCount(state);
    }
    Encore(AssetManager files)throws IOException{
        crate=read(files,"Crate-Break",2);
        for(int i=0;i<3;i++){
            faces[i]=read(files,NAMES[i]+"-Ready",2);
            powers[i]=read(files,NAMES[i]+"-Pulse",2);
            legs[i]=read(files,NAMES[i]+"-Leg",2);
            if(HAND[i]!=null)hands[i]=read(files,NAMES[i]+"-Hand",2);
        }
    }
    private Bitmap read(AssetManager files,String path,int sample)throws IOException{
        int revision=path.endsWith("-Hand")&&!path.equals("Essa-Hand")?3:1;
        try(InputStream in=files.open("Encore/"+path+"-v"+revision+".png")){
            BitmapFactory.Options opt=new BitmapFactory.Options();opt.inSampleSize=sample;
            Bitmap b=BitmapFactory.decodeStream(in,null,opt);
            if(b==null||!b.hasAlpha()||b.getWidth()*sample!=2172)
                throw new IOException("Invalid "+path);
            b.prepareToDraw();return b;
        }
    }
    private static final int[] BOX_CENTER={308,830,1338,1865};
    void crate(Canvas c,Fight f){
        int i=f.crateHits<2?f.crateHits:f.crateAge<11?2:3;
        float x=f.crateX,y=f.crateY;
        src.set(272*i,100,Math.min(1086,272*(i+1)),316);
        float offset=BOX_CENTER[i]/2f;
        float scale=f.street==null?.49f:.39f;
        dst.set(x+(src.left-offset)*scale,y-200*scale,x+(src.right-offset)*scale,y+16*scale);
        paint.setAlpha(Math.min(255,(63-f.crateAge)*9));
        int base=c.save();
        if(f.street!=null){
            StreetArt.baseline(c,x,f.street.pitch(x,y)*.12f);
            if(f.crateHits<2){
                paint.setColor(0x6b160e22);
                c.drawOval(x-33,y-4,x+33,y+4,paint);
                paint.setColor(Color.WHITE);
            }
        }
        c.drawBitmap(crate,src,dst,paint);
        c.restoreToCount(base);
    }
    private void draw(Canvas c,Hero h,float x,float feet,float height,int dir,int opacity,int frame,boolean pulse){
        int i=h.ordinal(),sample=2;
        int[] row=pulse?POWER[i]:READY[i];
        float k=height/row[row.length-1];
        int px=row[frame+(pulse?5:4)],py=row[row.length-2];
        src.set(row[frame]/sample,0,row[frame+1]/sample,724/sample);
        dst.set((src.left*sample-px)*k,-py*k,(src.right*sample-px)*k,(724-py)*k);
        paint.setAlpha(opacity);
        int state=c.save();c.translate(x,feet);c.scale(dir,1);
        c.drawBitmap(pulse?powers[i]:faces[i],src,dst,paint);c.restoreToCount(state);
    }
    void ready(Canvas c,Hero h,float x,float y,float height,int tick,int dir,int alpha){
        int phase=(tick+h.ordinal()*19)%92;
        int frame=phase<25?0:phase<49?1:phase<78?0:2;
        draw(c,h,x,y,height,dir,alpha,frame,false);
    }
    boolean combat(Canvas c,Fight f,int alpha){
        if(f.hero==Hero.SULAIMAN)return false;
        float size=211*f.hero.scale;
        if(f.action==Fight.FREE&&!f.walkingPose()){
            ready(c,f.hero,f.x,f.y,size,f.clock,f.face,alpha);return true;
        }
        if(f.action==Fight.PUNCH||f.action==Fight.KICK){
            boolean hand=f.action==Fight.PUNCH;
            int frame=(hand?HAND_TRANSITION:LEG_TRANSITION)[f.age];
            if(frame<0||(hand&&hands[f.hero.ordinal()]==null))return false;
            transition(c,f,alpha,frame,hand);
            return true;
        }
        if(f.action!=Fight.BURST)return false;
        int t=f.age-(f.linked?4:0);
        if(t<0||t>=26){
            draw(c,f.hero,f.x,f.y,size,f.face,alpha,2,false);
        }else{
            int frame=t<5?0:t<11?1:t<21?2:0;
            float thrust=MarketMotion.pulse(t,8,12,21);
            draw(c,f.hero,f.x+12*f.face*thrust,f.y-f.z,size,f.face,alpha,frame,true);
        }
        return true;
    }
}
