package com.familyforce.essa.tv;

import android.content.res.AssetManager;
import android.graphics.*;
import java.io.*;

/** Approved full-screen artwork. Cards and HUD portraits are source rectangles. */
final class Cast {
    static final int FRONT=0, GUARD=1, WIN=2;
    private static final class Member {
        final Bitmap page;
        final Rect portrait;
        final Rect[] body = new Rect[3];
        final int[] anchor;
        final int height;
        Member(AssetManager files,String name,Rect portrait,int height,int[] anchor)throws IOException {
            this.page=read(files,name);
            this.portrait=portrait;
            this.anchor=anchor;
            this.height=height;
            if(page.getWidth()!=1086||page.getHeight()!=362||!page.hasAlpha())
                throw new IOException("Invalid cast art "+name);
            for(int pose=0;pose<3;pose++) {
                int i=pose*4;
                body[pose]=new Rect(anchor[i]/2,0,anchor[i+1]/2,362);
            }
        }
    }
    final Bitmap backdrop,calm,strike;
    private static final Rect[] FACES={new Rect(72,46,376,350),new Rect(480,85,794,399),
        new Rect(898,85,1212,399),new Rect(1312,33,1628,349)};
    private final Rect panel=new Rect();
    void card(Canvas c,Hero h,boolean selected,RectF dest){
        brush.setAlpha(255);int x=h.ordinal()*418;
        panel.set(x,0,x+418,941);
        c.drawBitmap(selected?strike:calm,panel,dest,brush);
    }
    private final Member[] team = new Member[4];
    private final Paint brush=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF rect=new RectF();
    private static Bitmap read(AssetManager files,String name)throws IOException {
        try(InputStream in=files.open((name.contains("-Cast-")?"Likeness/":"")+name+".png")){
            BitmapFactory.Options opt=new BitmapFactory.Options();
            if(name.contains("-Cast-"))opt.inSampleSize=2;
            Bitmap page=BitmapFactory.decodeStream(in,null,opt);
            if(page==null)throw new IOException("Missing "+name);
            page.prepareToDraw();
            return page;
        }
    }
    Cast(AssetManager files)throws IOException{
        backdrop=read(files,"Home");calm=read(files,"Calm");strike=read(files,"Strike");
        // Portrait is square. Per pose store the clear column edges, the point between the feet, and sole y.
        team[0]=new Member(files,"Essa-Cast-v2",new Rect(211,158,599,546),518,
            new int[]{650,1050,848,649, 1050,1520,1288,649, 1520,2030,1755,649});
        team[1]=new Member(files,"Adam-Cast-v3",new Rect(113,162,483,532),458,
            new int[]{600,1060,813,594, 1060,1600,1335,594, 1600,2120,1873,594});
        team[2]=new Member(files,"Shaikha-Cast-v2",new Rect(186,139,650,603),548,
            new int[]{660,1070,853,665, 1070,1520,1291,665, 1520,2000,1723,665});
        team[3]=new Member(files,"Sulaiman-Cast-v2",new Rect(173,131,623,581),559,
            new int[]{640,1030,838,654, 1030,1510,1278,654, 1510,1990,1736,654});
    }
    void portrait(Canvas canvas,Hero hero,RectF dst){
        brush.setAlpha(255);
        canvas.drawBitmap(calm,FACES[hero.ordinal()],dst,brush);
    }
    void figure(Canvas canvas,Hero hero,int pose,float x,float feet,float height,int alpha){
        Member m=team[hero.ordinal()];
        Rect src=m.body[pose];
        int cx=m.anchor[pose*4+2],cy=m.anchor[pose*4+3];
        float scale=height/m.height;
        rect.set(x+(src.left*2-cx)*scale,feet-cy*scale,x+(src.right*2-cx)*scale,feet+(724-cy)*scale);
        brush.setAlpha(alpha);
        canvas.drawBitmap(m.page,src,rect,brush);
    }
}
