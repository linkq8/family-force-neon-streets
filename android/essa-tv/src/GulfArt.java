package com.familyforce.essa.tv;

import android.graphics.*;
import android.content.res.AssetManager;
import java.io.IOException;
import java.io.InputStream;
import static com.familyforce.essa.tv.Gulf.*;

/** All sprites sampled from unmodified source images on the art worker. */
final class GulfArt {
    private static final int INK=0xf409162e, GOLD=0xffffcb62, WHITE=0xfff4faff, MINT=0xff55ebc9;
    private static final int[] COLORS={0xffff836f,0xffffcd51,0xffff92d0,0xff69e3ef};
    private static final String[] PLAYER={"P1","P2","P3","P4"}, LEVEL={"","LV 1","LV 2","LV 3","LV 4"};
    private static final int[][] MACHINES={{79,92,468,478},{661,169,555,399},{20,760,555,408},{588,676,653,492}};
    private static final int[][] WHEELS={{365,459,44},{757,480,52,1102,477,53},
        {307,1092,34,444,1092,34,514,1092,33},{880,1091,31,957,1091,31,1038,1091,31,1107,1091,31,1171,1091,31}};
    private static final int[][] ICONS={{112,100,261,308},{452,87,343,331},{850,91,312,323},{80,476,313,315},
        {449,516,362,232},{857,484,315,298},{85,903,314,233},{448,895,363,255},{844,862,332,303}};
    private static final int[][] BULLETS={{48,249,296,134},{351,220,251,191},{622,230,277,167},{912,235,291,160},{48,845,294,178}};
    private static final int[] SIZE={35,25,39,33};
    private final Bitmap[] cars=new Bitmap[4];
    private final Bitmap coast,night,convoy,kits,ammo,crate,spark,roadside;
    private static final int[][] STREET={{359,284,489,192},{856,305,206,156},{1063,263,276,213},
        {1345,267,170,212},{1522,354,293,116}};
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect src=new Rect();
    private final RectF dst=new RectF();
    private final Path circle=new Path();
    private final char[] digits=new char[7];
    private final Shader road=new LinearGradient(0,316,0,680,0xff444155,0xff1c2340,Shader.TileMode.CLAMP);
    private final Shader tunnel=new LinearGradient(0,15,0,310,0xff080c25,0xff45216a,Shader.TileMode.CLAMP);
    private final int[] order=new int[36];
    private final float[] depths=new float[36];
    private Canvas c;
    private boolean full;

    GulfArt(AssetManager assets,Bitmap hits)throws IOException{
        for(Hero h:Hero.ALL){
            Car car=CARS[h.ordinal()];
            try(InputStream in=assets.open("Gulf/"+h.name().charAt(0)+h.name().substring(1).toLowerCase(java.util.Locale.US)+".png")){
                BitmapRegionDecoder decoder=BitmapRegionDecoder.newInstance(in,false);
                src.set(car.x,car.y,car.x+car.w,car.y+car.h);
                cars[h.ordinal()]=decoder.decodeRegion(src,null);
                decoder.recycle();cars[h.ordinal()].prepareToDraw();
            }
        }
        coast=read(assets,"stage_gulf");night=read(assets,"Districts/night");convoy=read(assets,"Gulf/convoy");
        kits=read(assets,"Gulf/kits");ammo=read(assets,"Gulf/ammo");crate=read(assets,"Gulf/crate");spark=hits;
        ink.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));
        roadside=read(assets,"Gulf/roadside");
        circle.addCircle(0,0,1,Path.Direction.CW);
    }
    private static Bitmap read(AssetManager assets,String name)throws IOException{
        try(InputStream in=assets.open(name+".png")){
            Bitmap image=BitmapFactory.decodeStream(in);image.prepareToDraw();return image;
        }
    }
    private void box(float x,float y,float w,float h,int color){
        p.setColor(color);c.drawRect(x,y,x+w,y+h,p);
    }
    private void oval(float x,float y,float w,float h,int color){
        p.setColor(color);c.drawOval(x-w,y-h,x+w,y+h,p);
    }
    private void line(float x,float y,float u,float v,int color,float stroke){
        p.setStrokeWidth(stroke);p.setColor(color);c.drawLine(x,y,u,v,p);
    }
    private void label(String s,float x,float y,int size,int color){
        ink.setColor(color);ink.setTextSize(size);c.drawText(s,x,y,ink);
    }
    private void sheet(Bitmap b,int[] r,float x,float y,float width){
        float half=width*r[3]/r[2]*.5f;
        src.set(r[0],r[1],r[0]+r[2],r[1]+r[3]);dst.set(x-width/2,y-half,x+width/2,y+half);
        p.setAlpha(255);c.drawBitmap(b,src,dst,p);
    }
    private void icon(int i,float x,float y,float w){sheet(kits,ICONS[i],x,y,w);}
    void target(Canvas canvas,float x,float y){
        c=canvas;p.setAlpha(255);sheet(convoy,MACHINES[BOSS],x,y,442);c=null;
    }
    void preview(Canvas canvas,int id){
        c=canvas;
        Bitmap b=cars[id];float h=177f*b.getHeight()/b.getWidth();
        p.setAlpha(255);dst.set(977,468-h*.5f,1154,468+h*.5f);c.drawBitmap(b,null,dst,p);
    }
    private void background(Gulf g){
        float s=g.scroll;
        if(g.section==2){
            p.setShader(tunnel);box(0,0,1280,317,WHITE);p.setShader(null);
            for(float x=-(s*.62f%274);x<1390;x+=274){
                box(x+15,0,49,172,0xff121332);line(x+40,157,x-28,303,0xff121332,48);
                box(x+68,85,206,12,0xff8d6ae7);box(x+68,88,206,4,WHITE);
                box(x+30,175,167,4,0xffc685eb);
                for(int i=0;i<3;i++){
                    float u=x+67+i*40;
                    line(u,216,u+25,236,0xaa7adde6,9);line(u,256,u+25,236,0xaa7adde6,9);
                }
            }
            box(0,294,1280,8,0xffd76acb);
        }else{
            float left=640-1560*.524f-Math.min(1,s/42200)*95;
            float sky=g.section==3?-65:-101;dst.set(left,sky,left+1560,sky+520);p.setAlpha(255);
            c.save();c.clipRect(0,0,1280,316);c.drawBitmap(g.section==3?night:coast,null,dst,p);c.restore();
            if(full)for(int i=0;i<33;i++)box(1280-(i*181+s*.016f)%1280,264+i%12*3,8+i%9*4,1.5f,0x49fff6cf);
            for(float x=-(s*.43f%727);x<1280;x+=727){
                box(x,182,6,123,0xff382949);line(x+3,187,x+16,161,0xff392748,6);
                box(x+14,158,44,7,0xff382949);box(x+19,165,34,3,0xffffe393);
                oval(x+34,166,27,7,0x36ffe572);
            }
            box(0,290,1280,5,0xff272239);box(0,289,1280,2,0xffffc8ac);
            for(float x=-s*.72f%76;x<1280;x+=76)box(x,290,6,18,0xff292843);
            if(g.section==1)for(float x=-s*.34f%851;x<1660;x+=851){
                for(int i=1;i<6;i++){
                    line(x,20+i*12,x+i*74,305,0xb346385d,3);
                    line(x,20+i*12,x-i*74,305,0xb346385d,3);
                }
                box(x-14,0,28,312,0xff28203c);box(x-11,0,6,312,0xff9c647b);
            }
        }
        box(0,302,1280,14,0xff19213d);box(0,305,1280,3,0xff866070);
        p.setShader(road);box(0,316,1280,404,WHITE);p.setShader(null);
        box(0,321,1280,3,GOLD);box(0,663,1280,4,GOLD);
        if(full)for(int i=0;i<68;i++)box(1280-(i*337+s*(.93f+i%7*.01f))%1440,325+i*113%333,10+i%17*7,1+i%2,0x330d1228);
        for(int i=0;i<g.lanes.length-1;i++){
            int y=g.lanes[i]+(g.team.length>2?30:43);
            for(float x=-(s+100)%206;x<1280;x+=206){
                box(x,y,94,5,0xa1ccc6d5);box(x+3,y+1,8,3,0xfffff5c8);
            }
        }
        for(float x=-s%129;x<1280;x+=129){
            box(x,310,44,4,0xffffc579);box(x,668,58,9,0xffbf7051);box(x+1,669,57,3,0xffffeea7);
        }
        box(0,679,1280,41,0xff0c152b);
    }
    private void wheel(Bitmap b,int x,int y,int r,float dist){
        c.save();c.translate(x,y);c.scale(r,r);c.clipPath(circle);
        c.rotate(dist/r*57.29578f%360);src.set(x-r,y-r,x+r,y+r);dst.set(-1,-1,1,1);
        c.drawBitmap(b,src,dst,p);c.restore();
    }
    private void player(Gulf g,Driver d){
        Car a=d.car;float k=d.scale;
        oval(d.x,d.y,g.rail*(.92f-d.z*.002f),8,0x99070d27);
        if(d.shield>0||g.burst>0){
            float y=d.y-d.z-g.rail*.7f;
            oval(d.x,y,g.rail*1.35f,g.rail,d.shield>0?0x3737eaff:0x37ffc361);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);
            oval(d.x,y,g.rail*1.35f,g.rail,d.shield>0?0xad37eaff:0xadffc361);
            p.setStyle(Paint.Style.FILL);
        }
        c.save();c.translate(d.x,d.y-d.z+d.bounce);
        c.rotate((float)Math.toDegrees(d.angle));
        c.translate(-a.w*k*.5f,-(a.base-a.y)*k);c.scale(k,k);
        Bitmap car=cars[d.id];
        p.setAlpha(d.inv%9<3&&d.inv>0?165:255);
        c.drawBitmap(car,0,0,p);
        if(g.encounter.suit!=0){
            c.save();c.clipRect(0,a.h*.42f,a.w,a.h);p.setColorFilter(Art.KITS[g.encounter.suit]);
            c.drawBitmap(car,0,0,p);p.setColorFilter(null);c.restore();
        }
        if(full){
            wheel(car,a.ax-a.x,a.ay-a.y,a.r,g.scroll/k);
            wheel(car,a.bx-a.x,a.ay-a.y,a.r,g.scroll/k);
        }
        for(int j=1;j<g.level;j++){
            float x=a.u-a.x-12*j;
            box(x,a.v-a.y-8,6,16,j==3?GOLD:COLORS[d.id]);
            if(a.v2!=a.v)box(x,a.v2-a.y-8,6,16,j==3?GOLD:COLORS[d.id]);
        }
        c.restore();p.setAlpha(255);
        if(d.shortcut>0)for(int j=0;j<3;j++)line(d.x-72,d.y-12-j*9,d.x-99-(d.shortcut+j*12)%42,d.y-12-j*9,0x94ffeab0,3);
        if(d.hurt>0)oval(d.x,d.y-g.rail*.57f,g.rail,32,0x3bff663c);
        if(d.flash>0)oval(d.muzzleX()+7,d.muzzleY(false),6*d.flash,5,0xdafff7bb);
        if(d.flash2>0)oval(d.muzzleX(true)+7,d.muzzleY(true),6*d.flash2,5,0xdafff7bb);
        if(g.team.length>1){
            box(d.x-18,d.y,36,20,INK);label(PLAYER[d.seat],d.x-11,d.y+16,16,COLORS[d.id]);
        }
    }
    private void robot(Gulf g,Bot b){
        boolean big=b==g.boss;
        int[] r=MACHINES[b.k];
        float h=big?g.rail*1.93f:g.rail*(b.k==0?1.23f:1.18f),k=h/r[3],w=r[2]*k;
        oval(b.x,b.y,w*.43f,9,0x8007091c);
        src.set(r[0],r[1],r[0]+r[2],r[1]+r[3]);
        c.save();
        if(b.rear)c.scale(-1,1,b.x,b.y);
        c.translate(b.x-w*.5f,b.y-h);c.scale(k,k);c.translate(-r[0],-r[1]);
        p.setAlpha(b.hit>3?176:255);c.drawBitmap(convoy,src,src,p);
        if(full){
            int[] wheel=WHEELS[b.k];
            for(int i=0;i<wheel.length;i+=3)wheel(convoy,wheel[i],wheel[i+1],wheel[i+2],-g.scroll/k);
        }
        c.restore();p.setAlpha(255);
        if(b.chill>0)oval(b.x,b.y-h/2,w*.52f,h*.48f,0x4296faff);
        if(big){
            float x=b.phase==0?g.gunX(b,b.leftGun>0):b.x-(b.phase==2?5:0);
            float y=b.phase==0?b.y-g.rail*1.4f:b.cy-(b.phase==2?106:0);
            int col=b.phase==2?MINT:GOLD;
            float radius=20+3*(float)Math.cos(g.tick*.13);
            oval(x,y,radius,radius,0x45ffe7a8);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);
            oval(x,y,radius,radius,col);p.setStyle(Paint.Style.FILL);
            for(int j=-1;j<=1;j+=2)line(x+13*j,y,x+28*j,y,col,3);
            if(g.beam>0){line(0,g.beamY,b.x,g.beamY,0x75ff866a,19);line(0,g.beamY,b.x,g.beamY,0xbaffedc2,4);}
        }
        else{
            if(b.rear&&b.x<90){
                oval(55,b.cy,43,17,0x99070d27);label(">>>",35,b.cy+6,20,GOLD);
            }
            box(b.x-27,b.y-h-10,54,7,INK);
            box(b.x-25,b.y-h-8,50*b.hp/b.max,3,b.chill>0?MINT:0xffff956f);
        }
        if(b.tell>0){
            int color=b.tell<11?0xafffdda6:0x69ffe7b9;
            if(b.pattern==0){
                float dx=b.tx-b.x+38,dy=b.tc-b.cy;
                for(int j=0;j<22;j++){
                    float t=j/22f,u=t+.024f;
                    line(b.x-38+t*dx,b.cy+t*dy,b.x-38+u*dx,b.cy+u*dy,color,2.5f);
                }
                oval(b.x-38,b.cy,8,8,GOLD);
            }else{
                oval(b.x-80,b.ty-15,91,11,color);icon(b.pattern==1?6:8,b.x-83,b.ty-42,35);
            }
        }
    }
    private void props(Gulf g){
        for(Prop h:g.traps)if(h.hp>0){
            float x=h.x,y=h.y;
            oval(x,y,50,9,0x7d0b0f25);
            switch(h.kind){
                case MINE:sheet(roadside,STREET[1],x,y-20,73);break;
                case BAR:icon(7,x,y-29,98);break;
                case OIL:sheet(roadside,STREET[4],x,y-11,135);break;
                case RAMP:sheet(roadside,STREET[0],x,y-30,201);break;
                case GATE:
                    float height=rise(h);
                    box(x-57,y-4,114,8,height<.4f?MINT:GOLD);
                    c.save();c.clipRect(x-60,y-100,x+60,y+4);
                    sheet(roadside,STREET[2],x,y+43-height*86,113);c.restore();break;
                case BARREL:sheet(roadside,STREET[3],x,y-46,82);break;
                case WRECK:
                    sheet(convoy,MACHINES[1],x,y-33,116);
                    sheet(roadside,STREET[4],x-20,y-4,139);break;
                case GAP:
                    box(x-67,y-37,134,74,0xff080e24);
                    for(int j=-1;j<=1;j+=2){
                        box(x+67*j-5,y-37,10,74,0xff52476b);
                        for(int v=-34;v<=22;v+=18)line(x+67*j-5,y+v+6,x+67*j+5,y+v,0xffe8ac5b,6);
                    }
                    break;
                case CRATE:
                    dst.set(x-56,y-g.rail-28,x+56,y+2);p.setAlpha(255);
                    c.drawBitmap(crate,null,dst,p);box(x-31,y-g.rail-24,62*h.hp/32,4,GOLD);break;
            }
        }
        for(Prop i:g.items)if(i.hp>0){
            float y=i.y-i.z-45+(float)Math.sin((g.tick+i.serial)*.094)*4;
            if(i.kind!=COIN)oval(i.x,y,30,30,0xbe091125);
            icon(i.kind<4?i.kind:i.kind==MAGNET?5:i.kind==ROCKET?8:4,i.x,y,i.kind==COIN?25:43);
            if(i.kind>=RAPID)label(WEAPONS[i.kind],i.x-29,y+46,16,WHITE);
        }
    }
    private void ammo(Gulf g,boolean hostile){
        for(int i=0;i<g.shotLimit;i++){
            Shot s=g.shots[i];
            if(s.power==0||(s.owner<0)!=hostile)continue;
            if(hostile){
                oval(s.x,s.y,16,10,0x60ff7d45);oval(s.x,s.y,9,9,0xffff7434);oval(s.x,s.y,5,5,WHITE);
            }else{
                int id=g.team[s.owner].id;
                float w=SIZE[id]*(s.charged||s.kind==MEGA?1.55f:1)*(g.team.length>2?.83f:1);
                if(s.kind==LASER){
                    float len=s.age==1?Math.min(w*.42f,s.vx):Math.min((s.age-1)*s.vx,195);
                    float x=s.age==1?s.x:s.x-len;
                    box(x,s.y-4,len,8,COLORS[id]);box(x,s.y-1,len,2,WHITE);
                }else{
                    if(s.age==1)w=Math.min(w*.42f,s.vx);
                    sheet(ammo,BULLETS[s.kind==ROCKET?4:id],s.x+(s.age==1?w/2:0),s.y,w);
                }
            }
        }
    }
    private void effects(Gulf g){
        int w=spark.getWidth()/4,h=spark.getHeight()/4;
        for(Flash f:g.effects)if(f.age<19){
            int n=f.age*8/19+(f.blast?8:0),x=n%4*w,y=n/4*h;
            float r=f.size*(.32f+f.age*.019f);
            src.set(x,y,x+w,y+h);dst.set(f.x-r,f.y-r,f.x+r,f.y+r);
            p.setAlpha(Math.min(255,(19-f.age)*34));c.drawBitmap(spark,src,dst,p);
        }
    }
    private void number(int n,int count,float x,float y,int size){
        for(int i=count-1;i>=0;i--){digits[i]=(char)('0'+n%10);n/=10;}
        ink.setTextSize(size);ink.setColor(GOLD);c.drawText(digits,0,count,x,y,ink);
    }
    private void hud(Gulf g){
        for(Driver d:g.team){
            // Leave a thumb-width slot for the inline pause control between P2 and P3.
            float x=34+d.seat*246+(touch&&d.seat>=2?72:0);
            int accent=COLORS[d.id];
            box(x,27,233,73,INK);box(x,27,233,3,accent);
            dst.set(x+6,34,x+65,93);art.portrait(c,Hero.ALL[d.id],dst);
            label(PLAYER[d.seat],x+73,53,18,accent);
            label(d.hp==0?"REBOOT":d.time>0?WEAPONS[d.weapon]:GUNS[d.id],x+110,53,18,WHITE);
            box(x+73,61,149,13,0xff3e4158);box(x+73,61,1.49f*d.hp,13,d.hp>27?MINT:0xffff6e5a);
            if(d.hp==0)box(x+73,80,149*(390-d.revive)/390,6,GOLD);
            else if(d.time>0)box(x+73,80,149f*d.time/TIME[d.weapon],6,accent);
            else if(d.shield>0||d.magnet>0)label(d.shield>0?"SHIELD":"MAGNET",x+73,93,15,GOLD);
        }
        int scoreLeft=touch&&g.team.length==4?1095:1023;
        box(scoreLeft,27,151,73,INK);number(g.score,7,scoreLeft+13,75,30);
        if(g.hintTime>0||g.tick<290&&g.tick>100){
            box(358,111,564,42,INK);
            ink.setTextAlign(Paint.Align.CENTER);
            label(g.hintTime>0?g.hint:touch?"DRAG LEFT TO STEER   /   HOLD RIGHT AND FLICK UP":"HOLD R2 TO FIRE   /   SQUARE TO JUMP",640,140,21,WHITE);
            ink.setTextAlign(Paint.Align.LEFT);
        }
        if(g.boss!=null&&g.boss.hp>0){
            box(328,161,624,24,INK);box(334,167,612*g.boss.hp/g.boss.max,12,0xffff7354);
            label(g.boss.phase==0?"TITAN   /   CANNONS":g.boss.phase==1?"TITAN   /   CORE":"TITAN   /   JUMP SHOT",961,181,20,WHITE);
        }
        box(33,665,1190,46,INK);
        label(LEVEL[g.level],52,696,22,WHITE);
        for(int i=0;i<3;i++)box(112+i*30,680,24,12,i<g.gears||g.level==4?GOLD:0xff36445c);
        label(AREAS[g.section],227,696,20,WHITE);
        box(398,681,555,10,0xff263250);box(398,681,555f*Math.min(g.tick,DURATION)/DURATION,10,MINT);
        label(g.burst>0?"BOOST":"TEAM",984,696,18,GOLD);
        box(1054,681,142,10,0xff364663);
        box(1054,681,142f*(g.burst>0?g.burst/405f:g.charge/(7f+g.team.length)),10,GOLD);
    }
    private Art art;
    private boolean touch;
    private int insert(int size,int key,float y){
        int j=size;
        while(j>0&&depths[j-1]>y){depths[j]=depths[j-1];order[j]=order[j-1];j--;}
        depths[j]=y;order[j]=key;return size+1;
    }
    private void routes(Gulf g){
        if(g.fork<0)return;
        float x=g.forkX,upper=g.lanes[0],lower=g.lanes[g.lanes.length-1];
        for(int i=0;i<2;i++){
            float y=i==0?upper:lower;int tint=i==0?GOLD:MINT;
            oval(x,y,73,15,i==0?0x47ffd264:0x444cefc2);
            for(int j=0;j<3;j++){
                float u=x-102+j*24;
                line(u,y-7,u+10,y,tint,3);line(u,y+7,u+10,y,tint,3);
            }
            float lift=i==0?92:35;
            box(x-51,y-lift-62,102,29,INK);label(i==0?"JUMP":"SUPPLY",x-(i==0?24:34),y-lift-41,18,tint);
            icon(i==0?0:2,x,y-lift,42);
        }
        box(x-41,upper-18,82,13,INK);
        for(int i=0;i<6;i++)line(x-38+i*13,upper-7,x-31+i*13,upper-17,GOLD,5);
    }
    void draw(Canvas canvas,Gulf g,boolean motion,boolean playing,Art graphics,boolean touchscreen){
        c=canvas;art=graphics;touch=touchscreen;full=motion;
        background(g);routes(g);props(g);ammo(g,false);
        int n=0;
        for(int i=0;i<g.bots.length;i++){
            Bot b=g.bots[i];if(b.hp>0&&b.x<1490)n=insert(n,i,b.y);
        }
        for(Driver d:g.team)if(d.hp>0)n=insert(n,32+d.seat,d.y);
        for(int i=0;i<n;i++){
            if(order[i]<32)robot(g,g.bots[order[i]]);
            else player(g,g.team[order[i]-32]);
        }
        ammo(g,true);effects(g);
        if(g.arc>0)Art.arc(c,p,g.zx,g.zy,g.tx,g.ty,g.arc);
        if(playing)hud(g);
        if(g.finish>48){
            Hero h=Hero.ALL[g.team[g.finisher].id];
            float t=Fight.clamp((g.finish-48)/18f,0,1);
            box(0,177,1280*t,102,0xe10a0b19);box(0,177,1280*t,4,GOLD);
            if(t==1){
                label("TITAN DOWN",437,244,52,GOLD);
                int pair=g.encounter.pairMask;
                if(pair==0)art.cast.figure(c,h,Cast.WIN,310,368,255,255);
                else for(Driver d:g.team)if((pair&(1<<d.seat))!=0){
                    art.cast.figure(c,Hero.ALL[d.id],Cast.WIN,d.seat==Integer.numberOfTrailingZeros(pair)?310:965,368,255,255);
                }
            }
        }
        c=null;
    }
}
