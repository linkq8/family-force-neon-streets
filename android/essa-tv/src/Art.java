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
    final Bitmap market,shadow;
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
    // The two rail districts share the same three atlases and frame windows.
    private final Frame[][][][] lineups=new Frame[4][][][];
    private Frame[][][] robots;
    // Source windows within the first idle cell, in original sheet pixels.
    private static final Rect[][] HEADS={
        null,
        {new Rect(37,11,115,89),new Rect(42,9,110,77),new Rect(56,42,120,106)},
        {new Rect(65,50,135,120),new Rect(39,51,103,115),new Rect(48,41,116,109)},
        {new Rect(41,14,109,82),new Rect(45,27,119,101),new Rect(46,33,124,111)}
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
        c.drawBitmap(robots[type][0][0].sheet,HEADS[loaded.legacyRank()][type],bounds,paint);
        c.restoreToCount(save);
    }
    final Bitmap padSkin;
    private final Frame[] spark;
    Art(AssetManager files) throws IOException {
        assets=files;padSkin=bitmap("Districts/pad");cast=new Cast(files); encore=new Encore(files);family=new HeroArt(files); market=bitmap("market");shadow=bitmap("shadow");spark=grid("hit",4,4);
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
            streets[route.ordinal()]=route==District.MARKET?marketStreet():bitmap(route.panorama());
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
    private Frame[][][] loadFoes(District district)throws IOException{
        Frame[][][] pages=new Frame[3][5][6];
        for(int actor=0;actor<pages.length;actor++){
            Frame[] atlas=grid(district.grids[actor]+"_anim",6,6);
            for(int i=0;i<5;i++){
                System.arraycopy(atlas,(i>=3?i+1:i)*6,pages[actor][i],0,6);
            }
        }
        return pages;
    }
    private Bitmap bitmap(String name)throws IOException{
        try(InputStream stream=assets.open(name+".png")){
            Bitmap b=BitmapFactory.decodeStream(stream);
            if(b==null)throw new IOException(name);
            b.prepareToDraw();
            return b;
        }
    }
    private Frame[] grid(String path,int columns,int rows)throws IOException{
        Bitmap sheet=bitmap(path);
        int w=sheet.getWidth()/columns,h=sheet.getHeight()/rows;
        Frame[] result=new Frame[columns*rows];
        for(int i=0;i<result.length;i++)result[i]=new Frame(sheet,i%columns*w,i/columns*h,w,h);
        return result;
    }
    private void draw(Canvas c,Frame frame,float x,float y,int direction,float size,float pivotX,float pivotY,int alpha){
        int save=c.save();c.translate(Math.round(x),Math.round(y));c.scale(direction,1);
        float width=size*frame.src.width()/frame.src.height();
        dest.set(-width*pivotX,-size*pivotY,width*(1-pivotX),size*(1-pivotY));
        paint.setAlpha(alpha);c.drawBitmap(frame.sheet,frame.src,dest,paint);paint.setAlpha(255);c.restoreToCount(save);
    }
    void shadow(Canvas c,float x,float y,float radius){
        dest.set(x-radius,y-12,x+radius,y+12); c.drawBitmap(shadow,null,dest,paint);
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
        int row=0;float phase=(clock%51)/51f;
        switch(e.state){
            case Fight.READY:if(e.moving){row=1;phase=e.walk;}break;
            case Fight.WINDUP:row=2;phase=.30f*e.age/e.wind;break;
            case Fight.STRIKE:row=2;phase=.34f+.66f*e.age/23;break;
            case Fight.RECOIL:row=3;phase=e.age/15f;break;
            case Fight.FALL:row=4;phase=Math.min(.99f,e.age/37f);break;
        }
        Frame[] strip=robots[e.type][row];
        Frame frame=strip[Math.min(strip.length-1,(int)(phase*strip.length))];
        float height=loaded.heights[e.type];
        draw(c,frame,e.x,e.y,e.face,height,.5f,.94f,e.hp==0?Math.min(alpha,(56-e.age)*12):alpha);
    }
    void sparks(Canvas c,Fight f){
        if(f.fxTicks>0){
            int frame=(11-f.fxTicks)*8/11;
            draw(c,spark[frame+(f.chargedHit?8:0)],f.fx,f.fy,f.face,f.chargedHit?135:76,.5f,.5f,255);
        }
    }
}
