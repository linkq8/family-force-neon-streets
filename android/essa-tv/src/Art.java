package com.familyforce.essa.tv;

import android.content.res.AssetManager;
import android.graphics.*;
import java.io.*;

/** Read existing atlas pages directly. No new alpha or resampled source files. */
final class Art {
    private static final class Frame {
        final Bitmap sheet;
        final Rect src;
        Frame(Bitmap bitmap,int x,int y,int w,int h){
            sheet=bitmap;src=new Rect(x,y,x+w,y+h);
            if(x<0||y<0||src.right>sheet.getWidth()||src.bottom>sheet.getHeight())
                throw new IllegalArgumentException("Atlas bounds "+src);
        }
    }
    final Encore encore;
    final Cast cast;
    final Bitmap market;
    private final HeroArt family;
    Bitmap street;
    private final Bitmap[] streets=new Bitmap[District.ALL.length];
    final SundaeArt sundae;
    final GulfArt gulf;
    final Bitmap[] previews=new Bitmap[District.ALL.length];
    private District loaded;
    final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG|Paint.ANTI_ALIAS_FLAG);
    private final RectF dest=new RectF();
    private final AssetManager assets;
    private final Redraw redraw;
    private final Frame[][][] lineups=new Frame[4][][];
    private Frame[][] robots;
    private static final int[][] FACING={null,{1,-1,1},{1,-1,1},{-1,1,1}};
    private static final Rect[][] HEADS={
        null,
        {new Rect(839,285,925,371),new Rect(1040,278,1120,358),new Rect(1251,276,1336,361)},
        {new Rect(822,293,905,376),new Rect(1035,298,1114,377),new Rect(1286,275,1379,368)},
        {new Rect(830,282,907,359),new Rect(1032,279,1118,365),new Rect(1244,269,1342,367)}
    };
    void portrait(Canvas c,Hero h,RectF bounds){
        cast.portrait(c,h,bounds);
    }
    void marketBadge(Canvas c,int type,RectF bounds){
        int save=c.save();
        c.scale(-1,1,bounds.centerX(),bounds.centerY());
        redraw.portrait(c,type,bounds);
        c.restoreToCount(save);
    }
    void portrait(Canvas c,int type,RectF bounds){
        if(loaded==District.SUNDAE){sundae.portrait(c,type,bounds);return;}
        if(loaded==District.MARKET){marketBadge(c,type,bounds);return;}
        int save=c.save();
        c.scale(-1,1,bounds.centerX(),bounds.centerY());
        c.drawBitmap(robots[0][type].sheet,HEADS[loaded.legacyRank()][type],bounds,paint);
        c.restoreToCount(save);
    }
    final Bitmap padSkin;
    private final Frame[] spark;
    Art(AssetManager files) throws IOException {
        assets=files;padSkin=bitmap("Districts/pad");cast=new Cast(files); encore=new Encore(files);family=new HeroArt(files); market=bitmap("market");spark=strip("impact",RelayArt.IMPACT);
        redraw=new Redraw(files);
        BitmapFactory.Options preview=new BitmapFactory.Options();
        preview.inSampleSize=4;
        for(District district:District.ALL){
            try(InputStream stream=assets.open(district.panorama()+".png")){
                previews[district.ordinal()]=BitmapFactory.decodeStream(stream,null,preview);
            }
        }
        // Keep every possible partner ready before the first input or family attack.
        for(Hero h:Hero.ALL)family.select(h);
        // The art thread decodes all districts. No image I/O on the input
        // callback that starts a district or switches to the next one.
        for(District route:District.ALL){
            if(route.vehicle())continue;
            streets[route.ordinal()]=route==District.MARKET?marketStreet():bitmap(route.panorama(),route==District.SUNDAE);
            int rank=route.legacyRank();
            if(rank>0&&lineups[rank]==null)lineups[rank]=loadFoes(route);
        }
        sundae=new SundaeArt(assets,streets[District.SUNDAE.ordinal()]);
        gulf=new GulfArt(files,spark[0].sheet);
        select(District.MARKET,Hero.ESSA);
    }
    void warm(Hero h){family.select(h);}
    void select(District district,Hero hero){
        family.select(hero);
        if(loaded==district||district.vehicle())return;
        street=streets[district.ordinal()];
        robots=lineups[district.legacyRank()];
        loaded=district;
    }
    // Bake the stationary street tint once at 1:1. The camera then scrolls through it.
    private Bitmap marketStreet()throws IOException{
        Bitmap source;
        try(InputStream stream=assets.open(District.MARKET.asset+".png")){
            source=BitmapFactory.decodeStream(stream);
        }
        Bitmap b=Bitmap.createBitmap(2208,736,Bitmap.Config.ARGB_8888);
        Canvas layer=new Canvas(b);
        layer.drawBitmap(source,null,new Rect(0,0,2208,736),paint);
        source.recycle();
        Paint tint=new Paint();
        tint.setShader(new LinearGradient(0,383,0,722,
            new int[]{0x0015163b,0x55141547,0x8a102359},new float[]{0,.44f,1},Shader.TileMode.CLAMP));
        layer.drawRect(0,383,2208,736,tint);
        b.setHasAlpha(false);b.prepareToDraw();
        return b;
    }
    private Frame[][] loadFoes(District d)throws IOException{
        switch(d.legacyRank()){
        case 1:return new Frame[][]{strip("rail",RelayArt.RAIL),strip("railstrike",RelayArt.RAILSTRIKE)};
        case 2:return new Frame[][]{strip("dock",RelayArt.DOCK),strip("dockstrike",RelayArt.DOCKSTRIKE)};
        default:return new Frame[][]{strip("palace",RelayArt.PALACE),strip("palacestrike",RelayArt.PALACESTRIKE)};
        }
    }
    private Frame[] strip(String name,int[][] cells)throws IOException{
        Bitmap page=bitmap("Relay/"+name);
        Frame[] result=new Frame[cells.length];
        for(int i=0;i<cells.length;i++){
            int[] r=cells[i];result[i]=new Frame(page,r[0],r[1],r[2],r[3]);
        }
        return result;
    }
    private Bitmap bitmap(String name)throws IOException{
        return bitmap(name,false);
    }
    private Bitmap bitmap(String name,boolean tintFloor)throws IOException{
        try(InputStream stream=assets.open(name+".png")){
            BitmapFactory.Options opts=new BitmapFactory.Options();opts.inMutable=tintFloor;
            Bitmap b=BitmapFactory.decodeStream(stream,null,opts);
            if(b==null)throw new IOException(name);
            if(!tintFloor)b.prepareToDraw();
            return b;
        }
    }
    private void draw(Canvas c,Frame frame,float x,float y,int direction,float size,float pivotX,float pivotY,int alpha){
        int save=c.save();c.translate(Math.round(x),Math.round(y));c.scale(direction,1);
        float width=size*frame.src.width()/frame.src.height();
        dest.set(-width*pivotX,-size*pivotY,width*(1-pivotX),size*(1-pivotY));
        paint.setAlpha(alpha);c.drawBitmap(frame.sheet,frame.src,dest,paint);paint.setAlpha(255);c.restoreToCount(save);
    }
    void shadow(Canvas c,float x,float y,float radius){
        dest.set(x-radius,y-12,x+radius,y+12); paint.setAlpha(114);c.drawBitmap(spark[4].sheet,spark[4].src,dest,paint);paint.setAlpha(255);
    }
    void reflection(Canvas c,Fight f,Fight.Enemy enemy){
        int save=c.save();
        float feet=enemy==null?f.y:enemy.y;
        c.clipRect(0,feet+2,1280,feet+90);
        c.translate(0,feet+3);c.scale(1,-.34f);c.translate(0,-feet);
        if(enemy==null)fighter(c,f,40);
        else enemy(c,enemy,f.clock,34);
        c.restoreToCount(save);
    }
    static void arc(Canvas c,Paint p,float ax,float ay,float bx,float by,int age){
        float x=ax,y=ay;int color=p.getColor();float width=p.getStrokeWidth();
        for(int i=1;i<=8;i++){
            float u=ax+(bx-ax)*i/8,v=ay+(by-ay)*i/8+(i==8?0:((age+i)%2==1?9:-9));
            p.setColor(0x6353c7ff);p.setStrokeWidth(9);c.drawLine(x,y,u,v,p);
            p.setColor(0xeafff6be);p.setStrokeWidth(2);c.drawLine(x,y,u,v,p);x=u;y=v;
        }
        p.setColor(color);p.setStrokeWidth(width);
    }
    static final ColorFilter[] KITS={null,hue(49),hue(158),hue(258)};
    private static ColorFilter hue(double degrees){
        float u=(float)Math.cos(Math.toRadians(degrees)),v=(float)Math.sin(Math.toRadians(degrees));
        ColorMatrix m=new ColorMatrix(new float[]{
            .213f+.787f*u-.213f*v,.715f-.715f*u-.715f*v,.072f-.072f*u+.928f*v,0,0,
            .213f-.213f*u+.143f*v,.715f+.285f*u+.140f*v,.072f-.072f*u-.283f*v,0,0,
            .213f-.213f*u-.787f*v,.715f-.715f*u+.715f*v,.072f+.928f*u+.072f*v,0,0,
            0,0,0,1,0});
        ColorMatrix saturation=new ColorMatrix();saturation.setSaturation(1.08f);m.postConcat(saturation);
        return new ColorMatrixColorFilter(m);
    }
    private final Paint tintKit=new Paint();
    void fabric(boolean enabled){family.fabric=enabled;}
    void fighter(Canvas c,Fight f){
        int opacity=f.invincible>0&&f.action!=Fight.BURST&&f.clock%9<3?166:255;
        fighter(c,f,opacity);
    }
    void afterimage(Canvas c,Fight f,int opacity){fighter(c,f,opacity);}
    private void fighter(Canvas c,Fight f,int opacity){
        if(f.lead.suit==0){pose(c,f,opacity);return;}
        // Draw above the collar normally. Tint only the suit at presentation time.
        float collar=f.y-f.z-139*f.hero.scale;
        int state=c.save();c.clipRect(0,0,1280,collar);pose(c,f,opacity);c.restoreToCount(state);
        tintKit.setColorFilter(KITS[f.lead.suit]);
        state=c.save();c.clipRect(0,collar,1280,720);
        c.saveLayer(f.x-260,collar,f.x+260,f.y+36,tintKit);pose(c,f,opacity);c.restoreToCount(state);
    }
    private void pose(Canvas c,Fight f,int opacity){
        if(encore.combat(c,f,opacity))return;
        if(f.hero!=Hero.ESSA){family.fighter(c,f,opacity);return;}
        redraw.fighter(c,f,opacity);
    }
    void enemy(Canvas c,Fight.Enemy e,int clock){
        enemy(c,e,clock,255);
    }
    private void enemy(Canvas c,Fight.Enemy e,int clock,int alpha){
        if(loaded==District.SUNDAE){sundae.draw(c,e,clock,alpha);return;}
        if(loaded==District.MARKET){
            c.save();c.translate(0,-e.z);
            if(e.state==Fight.THROWN)c.rotate(-360*e.age*e.face/29f,e.x,e.y-95);
            redraw.enemy(c,e,clock,alpha);c.restore();return;
        }
        // Floating drive units coast under thrust. Keep the contact pose
        // aligned with frame eight of the strike, independent of display Hz.
        float height=loaded.heights[e.type]*.91f;
        float lift=0,angle=0,dx=0,anchor=.5f;
        boolean punch=false;
        int facing=FACING[loaded.legacyRank()][e.type];
        int save=c.save();
        switch(e.state){
            case Fight.READY:
                if(e.moving){
                    lift=10+3*(float)Math.sin(e.walk*6.283);
                    angle=5;
                    if(alpha==255)draw(c,spark[3],e.x-e.face*height*.3f,e.y-13,
                        e.face,26+(clock%4)*2,.5f,.5f,171);
                }else lift=2+2*(float)Math.sin(clock*.106+e.type);
                break;
            case Fight.WINDUP:
                float wind=Math.min(1,e.age/(float)Math.max(1,e.wind));
                angle=-8*wind;dx=-8*wind;break;
            case Fight.STRIKE:
                float reach=Math.max(0,1-Math.abs(e.age-8)/9f);
                punch=e.age>=4&&e.age<=14;
                angle=e.age<4?-8+e.age*3:reach*3;
                dx=reach*11;
                if(punch){height*=.86f;anchor=.415f;facing=1;}
                break;
            case Fight.RECOIL:angle=-12*Math.max(0,1-e.age/14f);break;
            case Fight.THROWN:angle=-360*e.age/29f;break;
            case Fight.FALL:
                float slump=Math.min(1,e.age/21f);
                angle=-83*slump;lift=-height*.22f*slump;
                alpha=Math.min(alpha,Math.max(0,(56-e.age)*11));break;
        }
        float y=e.y-e.z-lift;
        c.translate(e.x+dx*e.face,y);
        c.rotate(angle*e.face,0,-height*(e.state==Fight.THROWN||e.state==Fight.FALL?.5f:.12f));
        draw(c,robots[punch?1:0][e.type],0,0,e.face*facing,height,anchor,.972f,alpha);
        c.restoreToCount(save);
    }
    void sparks(Canvas c,Fight f){
        if(f.fxTicks>0){
            int age=11-f.fxTicks;
            float size=(f.chargedHit?119:69)*(.62f+.48f*(float)Math.sin(Math.max(0,age)*.285f));
            draw(c,spark[f.chargedHit?2:f.material==1?1:0],f.fx,f.fy,f.face,size,.5f,.5f,Math.min(255,f.fxTicks*49));
        }
    }
}
