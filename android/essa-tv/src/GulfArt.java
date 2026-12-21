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
    private static final int[] SIZE={35,25,39,33,44,45,39,28,51,52,29,32};
    private static final int[][][] ENEMIES={MACHINES,FleetPose.SEA,FleetPose.SKY};
    private final FleetRig[] rigs=new FleetRig[4];
    private final Squadron[][] squadron=new Squadron[3][4];
    private final Bitmap horizon,raiders,water;
    private final Bitmap[] cars=new Bitmap[12];
    private final Bitmap coast,night,convoy,kits,ammo,weapons,spark,roadside,street;

    private final BlastArt fireballs=new BlastArt();
    private final EnergyArt energy=new EnergyArt();
    private final float[] dashLines=new float[3*8*4],dashCaps=new float[dashLines.length];
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect src=new Rect();
    private final RectF dst=new RectF();
    // Sample the wheel directly in the vehicle's local coordinates. No stencil
    // clip or separate textured square for each spinning wheel.
    private final BitmapShader[] rims=new BitmapShader[5];
    private final Paint tire=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Paint sky=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final ColorFilter daylight=new PorterDuffColorFilter(0x240e1741,PorterDuff.Mode.SRC_OVER);
    private final ColorFilter storm=new PorterDuffColorFilter(0x78362866,PorterDuff.Mode.SRC_OVER);
    // Fixed groups keep the original parallax and stripe heights.
    private final float[] cityLights=new float[33*4],grit=new float[68*4];
    private final char[] digits=new char[7];
    private final Shader road=new LinearGradient(0,316,0,680,0xff444155,0xff1c2340,Shader.TileMode.CLAMP);
    private final Shader tunnel=new LinearGradient(0,15,0,310,0xff080c25,0xff45216a,Shader.TileMode.CLAMP);
    private final int[] order=new int[60];
    private final float[] depths=new float[60];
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
        String[] sheets={"breakwater-v3","lagoon-v2","vector-v6","aurora-v3"};
        for(int i=0;i<sheets.length;i++){
            try(InputStream in=assets.open("Fleet/"+sheets[i]+".png")){
                BitmapRegionDecoder decoder=BitmapRegionDecoder.newInstance(in,false);
                for(int j=4+i*2;j<6+i*2;j++){
                    Car a=CARS[j];src.set(a.x,a.y,a.x+a.w,a.y+a.h);
                    cars[j]=decoder.decodeRegion(src,null);cars[j].prepareToDraw();
                }
                decoder.recycle();
            }
        }
        horizon=read(assets,"stage_ocean");raiders=read(assets,"Fleet/fort03");
        // Prepare the water perspective and its tint once on the art worker.
        water=Bitmap.createBitmap(2048,720,Bitmap.Config.ARGB_8888);
        Canvas sea=new Canvas(water);
        src.set(0,0,2172,446);dst.set(0,0,2048,279);
        sea.drawBitmap(horizon,src,dst,p);
        src.set(0,445,2172,724);dst.set(0,278,2048,720);
        sea.drawBitmap(horizon,src,dst,seaPaint);
        water.setHasAlpha(false);water.prepareToDraw();
        coast=read(assets,"stage_gulf");night=read(assets,"Districts/night");convoy=read(assets,"Gulf/convoy");
        for(int i=0;i<4;i++)rigs[i]=new FleetRig(convoy,MACHINES[i],i);
        for(int r=1;r<=2;r++){
            // The two behaviours share a rig. Per-enemy state lives in Bot.
            try(InputStream in=assets.open("Fleet/"+(r==1?"sea04":"gust02")+".png")){
                Bitmap page=BitmapFactory.decodeStream(in);
                if(page==null||!page.hasAlpha()||page.getWidth()!=2172||page.getHeight()!=724)throw new IOException("Fleet "+r);
                squadron[r][0]=new Squadron(page,r,0);
                squadron[r][1]=squadron[r][2]=new Squadron(page,r,1);
                squadron[r][3]=new Squadron(raiders,r,3);
                page.recycle();
            }
        }
        // Decode each action page once and retain only the 24 source windows.
        for(int i=0;i<FleetKeys.FILES.length;i++){
            try(InputStream stream=assets.open("Fleet/"+FleetKeys.FILES[i]+".png")){
                Bitmap page=BitmapFactory.decodeStream(stream);
                if(page==null||!page.hasAlpha()||page.getWidth()!=2172||page.getHeight()!=724)
                    throw new IOException("Bad fleet keys "+i);
                for(int r=1;r<=2;r++)for(int k=0;k<4;k++)if(k!=2)squadron[r][k].load(page,i);
                page.recycle();
            }
        }
        kits=Art.window(assets,"Relay/kits",RelayArt.ICONS);ammo=read(assets,"Relay/ammo");weapons=read(assets,"Relay/weapons");spark=hits;
        ink.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));
        roadside=read(assets,"Relay/cargo");street=read(assets,"Relay/side");
        for(int i=0;i<rims.length;i++)
            rims[i]=new BitmapShader(i==4?convoy:cars[i],Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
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
    private void icon(int i,float x,float y,float w){
        int[] r=RelayArt.KITS[i];
        float half=w*r[3]/r[2]*.5f;
        src.set(r[0],r[1],r[0]+r[2],r[1]+r[3]);
        src.offset(-RelayArt.ICONS.left,-RelayArt.ICONS.top);
        dst.set(x-w/2,y-half,x+w/2,y+half);
        p.setAlpha(255);c.drawBitmap(kits,src,dst,p);
    }
    void pickup(Canvas canvas,int i,float x,float y,float w){
        c=canvas;
        if(i<=MAGNET)icon(i,x,y,w);
        else if(i==PLASMA||i==BOLT)sheet(ammo,RelayArt.AMMO[i==PLASMA?1:3],x,y,w);
        else sheet(weapons,RelayArt.WEAPONS[i-RAPID],x,y,w);
        c=null;
    }
    void module(Canvas canvas,int kind,float x,float y,float width){
        c=canvas;
        if(kind==Fight.COOL)sheet(weapons,RelayArt.WEAPONS[5],x,y,width);
        else if(kind==Fight.LANCE)sheet(ammo,RelayArt.AMMO[1],x,y,width);
        else icon(kind==Fight.POWER?5:kind==Fight.PULL?MAGNET:SHIELD,x,y,width);
        c=null;
    }
    private void hazard(int n,float x,float ground,float width){
        int[] cell=RelayArt.SIDE[n];
        sheet(street,cell,x,ground-width*cell[3]/cell[2]*.5f,width);
    }
    private void ramp(float x,float y){
        // The painted rail runs between (585,372) and (777,331). Place those
        // two points directly on the simulated toe and crest. Hide the footing
        // below the pavement. All source windows refer to the untouched PNG.
        float scaleX=RISE/(GRADE*192),scaleY=RISE/41;
        float left=x+TOE-13*scaleX;
        src.set(572,326,811,407);
        dst.set(left,y-46*scaleY,left+239*scaleX,y+35*scaleY);
        int save=c.save();c.clipRect(left,y-68,left+239*scaleX,y+9);
        p.setAlpha(255);c.drawBitmap(street,src,dst,p);c.restoreToCount(save);
        src.set(579,390,805,404);dst.set(x-96,y+7,x+101,y+15);
        c.drawBitmap(street,src,dst,p);
    }
    void target(Canvas canvas,float x,float y,int route){
        c=canvas;p.setAlpha(255);sheet(route==0?convoy:raiders,ENEMIES[route][BOSS],x,y,442);c=null;
    }
    void preview(Canvas canvas,int id){
        c=canvas;
        Bitmap b=cars[id];float h=177f*b.getHeight()/b.getWidth();
        p.setAlpha(255);dst.set(977,468-h*.5f,1154,468+h*.5f);c.drawBitmap(b,null,dst,p);
    }
    private final Paint seaPaint=new Paint(Paint.FILTER_BITMAP_FLAG);
    {
        // Fold the water tint into the texture draw, skipping another full-width blend.
        seaPaint.setColorFilter(new PorterDuffColorFilter(0x3013234a,PorterDuff.Mode.SRC_ATOP));
    }
    private void horizon(Gulf g){
        boolean air=g.route==2;
        float t=Math.min(1,g.tick/(float)g.duration);
        float left=-(air?1170:735)*t;
        p.setAlpha(255);
        if(air){
            // Low cloud pass, then bank up out of view of the shoreline.
            float lift=134*(float)Math.sin(t*Math.PI);
            dst.set(left,-lift,left+3360,1120-lift);
            // Fuse the translucent sky overlay with the opaque horizon sample.
            sky.setColorFilter(g.section==2?storm:daylight);
            c.drawBitmap(horizon,null,dst,sky);
        }else{
            c.drawBitmap(water,left,0,p);
        }
    }
    private void background(Gulf g){
        if(g.route!=0){horizon(g);return;}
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
            if(full){
                for(int i=0;i<33;i++){
                    int j=i*4;
                    float x=1280-(i*181+s*.016f)%1280;
                    cityLights[j]=x;cityLights[j+2]=x+8+i%9*4;
                    cityLights[j+1]=cityLights[j+3]=264.75f+i%12*3;
                }
                p.setColor(0x49fff6cf);p.setStrokeWidth(1.5f);c.drawLines(cityLights,p);
            }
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
        if(full){
            p.setColor(0x330d1228);
            for(int parity=0;parity<2;parity++){
                int offset=parity*34*4;
                for(int i=parity,j=offset;i<68;i+=2,j+=4){
                    float x=1280-(i*337+s*(.93f+i%7*.01f))%1440;
                    grit[j]=x;grit[j+2]=x+10+i%17*7;
                    grit[j+1]=grit[j+3]=325+i*113%333+(1+parity)*.5f;
                }
                p.setStrokeWidth(1+parity);c.drawLines(grit,offset,34*4,p);
            }
        }
        int count=0;
        for(int i=0;i<g.lanes.length-1;i++){
            float y=g.lanes[i]+(g.team.length>2?30:43)+2.5f;
            for(float x=-(s+100)%206;x<1280;x+=206){
                if(x+94<0)continue;
                dashLines[count]=x;dashCaps[count++]=x+3;
                dashLines[count]=dashCaps[count]=y;count++;
                dashLines[count]=x+94;dashCaps[count++]=x+11;
                dashLines[count]=dashCaps[count]=y;count++;
            }
        }
        p.setStrokeWidth(5);p.setColor(0xa1ccc6d5);c.drawLines(dashLines,0,count,p);
        p.setStrokeWidth(3);p.setColor(0xfffff5c8);c.drawLines(dashCaps,0,count,p);
        for(float x=-s%129;x<1280;x+=129){
            box(x,310,44,4,0xffffc579);box(x,668,58,9,0xffbf7051);box(x+1,669,57,3,0xffffeea7);
        }
        box(0,679,1280,41,0xff0c152b);
    }
    private void wheel(int model,int x,int y,int r,float dist){
        tire.setAlpha(p.getAlpha());tire.setShader(rims[model]);
        c.save();c.rotate(dist/r*57.29578f%360,x,y);
        c.drawCircle(x,y,r,tire);c.restore();
    }
    private void player(Gulf g,Driver d){
        Car a=d.car;float k=d.scale;
        int now=g.tick+g.finish;
        if(g.route==0)oval(d.x,d.y,g.rail*(.92f-d.z*.002f),8,0x99070d27);
        else if(full&&g.route==1&&d.z<8){
            energy.surf(c,d.x-a.w*k*.34f,d.y+d.bounce+(a.y+a.h-25-a.base)*k,a.w*k,now,d.vy,d.land);
        }else if(full&&g.route==2){
            // Only engine nozzles, never the underside of a wing or a propeller.
            c.save();c.translate(d.x,d.y-d.z+d.bounce);c.rotate((float)Math.toDegrees(d.angle));
            if(d.id==1)energy.jet(c,-a.w*k*.46f,(378-a.base)*k,k*2.4f,now,true);
            if(d.id==2)energy.jet(c,-a.w*k*.33f,(366-a.base)*k,k*1.65f,now,false);
            c.restore();
        }
        if(g.boss!=null&&g.boss.hp>0&&g.boss.x<1290&&d.seat==0){
            float py=d.muzzleY(false),goal=g.boss.cy-(g.boss.phase==2?106:g.boss.phase==0?g.rail*.4f:0);
            boolean clear=Math.abs(py-goal)<(g.boss.phase==2?54:75)&&(g.boss.phase!=2||d.z>38);
            if(!clear&&g.boss.phase==2&&d.jump==0&&d.lock==0){
                energy.launch(c,d.x,Math.max(163,d.y-g.rail-102),g.route,now,true);
            }
        }
        if(full&&g.route==0&&d.z<5){
            for(int j=0;j<5;j++){
                int t=(now*2+7*j)%31;
                oval(d.x-g.rail*.67f-2*t,d.y-t*(j*.08f+.3f),4+t*.33f,3+t*.19f,
                    (int)((31-t)*(d.land>1?4:2))<<24|0xe7caae);
            }
        }
        if(d.cover>0)oval(d.x,d.y-g.rail,112,38,0x39d8f5ff);
        c.save();c.translate(d.x,d.y-d.z+d.bounce);
        c.rotate((float)Math.toDegrees(d.angle));
        c.translate(-a.w*k*.5f,-(a.base-a.y)*k);c.scale(k,k);
        Bitmap car=cars[d.model];
        p.setAlpha(d.inv%9<3&&d.inv>0?165:255);
        c.drawBitmap(car,0,0,p);
        if(g.encounter.suit!=0){
            c.save();c.clipRect(0,a.h*.42f,a.w,a.h);p.setColorFilter(Art.KITS[g.encounter.suit]);
            c.drawBitmap(car,0,0,p);p.setColorFilter(null);c.restore();
        }
        if(full&&g.route==0){
            wheel(d.model,a.ax-a.x,a.ay-a.y,a.r,g.scroll/k);
            wheel(d.model,a.bx-a.x,a.ay-a.y,a.r,g.scroll/k);
        }
        c.restore();p.setAlpha(255);
        if(d.shield>0||g.burst>0)energy.shield(c,g,d,full);
        if(full)energy.muzzle(c,d,Math.max(g.level,d.shortcut>0?3:1));
        if(d.hp<70)fireballs.damage(c,d.x-g.rail*.45f,d.y-d.z-g.rail*(g.route==0?.52f:1),150,d.hp*.01f,g.tick,full);
        if(full&&d.flash>0)fireballs.glow(c,d.muzzleX(),d.muzzleY(false),48,51*d.flash);
        if(d.hurt>0)oval(d.x,d.y-g.rail*(g.route==0?.57f:1),g.rail,32,0x3bff663c);
        if(d.flash>0)oval(d.muzzleX()+7,d.muzzleY(false),6*d.flash,5,0xdafff7bb);
        if(d.flash2>0)oval(d.muzzleX(true)+7,d.muzzleY(true),6*d.flash2,5,0xdafff7bb);
        if(g.team.length>1){
            box(d.x-18,d.y,36,20,INK);label(PLAYER[d.seat],d.x-11,d.y+16,16,COLORS[d.id]);
        }
    }
    private void robot(Gulf g,Bot b){
        boolean big=b==g.boss;
        int[] r=ENEMIES[g.route][b.k];
        float h=FleetPose.height(g,b),k=h/r[3],w=r[2]*k;
        if(g.route==0)oval(b.x,b.y,w*.43f,9,0x7007091c);
        float sink=!big&&g.route!=0?g.rail-h*.5f:0;
        if(b.carrier&&b.age<92){
            float y=b.y-h-19;
            box(b.x-43,y,86,6,INK);box(b.x-42,y+1,84*(92-b.age)/92f,4,GOLD);
            if(b.age>52)line(b.x+35,b.y-39,b.x+93,b.y-23,0xb5ffcf80,5);
        }
        if(b.sub>0){
            sink-=b.cy-b.y+g.rail;
            oval(b.x,b.y-6,w*.72f,9,0x6ed2fffc);
        }
        float waterline=b.y-sink-k*(big?20:10);
        if(g.route==1&&b.sub==0)oval(b.x,waterline,w*.385f,6,0x54072138);
        if(full&&b.sub==0){
            if(g.route==1){
                c.save();c.translate(b.x,waterline-3);c.scale(b.rear?1:-1,1);
                energy.surf(c,-w*.29f,0,w*.70f,b.age,0,0);c.restore();
            }
            else if(g.route==2&&(b.k==0||big)){
                c.save();c.translate(b.x,b.y-h-sink);c.scale(b.rear?1:-1,1);
                if(big){
                    energy.jet(c,-w*.45f,k*(370-r[1]),1.27f,b.age,true);
                    energy.jet(c,-w*.45f,k*(406-r[1]),1.27f,b.age+2,true);
                }else energy.jet(c,-w*.465f,k*(387-r[1]),w*.0049f,b.age,false);
                c.restore();
            }
        }
        c.save();
        if(b.carrier&&b.freeze>0){
            oval(b.x,b.cy+32,96,27,0x6355dfff);
            sheet(weapons,RelayArt.WEAPONS[5],b.x,b.cy-102,54);
        }
        if(full&&b.hit>0&&b.tell==0&&b.shotTick!=g.tick)c.rotate((b.rear?-1:1)*b.hit*.51f,b.x,b.cy);
        if(b.rear)c.scale(-1,1,b.x,b.y);
        c.translate(b.x-w*.5f,b.y-h-sink);c.scale(k,k);c.translate(-r[0],-r[1]);
        p.setAlpha(b.sub>0?Math.max(32,255-8*b.sub):b.hit>3?176:255);
        if(g.route==0)rigs[b.k].draw(c,p,g,b);
        else squadron[g.route][b.k].draw(c,p,g,b);
        if(full&&g.route==0){
            int[] wheel=WHEELS[b.k];
            for(int i=0;i<wheel.length;i+=3)wheel(4,wheel[i],wheel[i+1],wheel[i+2],-g.scroll/k);
        }
        c.restore();p.setAlpha(255);
        if(big&&b.hp>0&&b.hp<=b.max*.7f)
            fireballs.core(c,b.x,b.cy-(b.phase==2?106:0),g.rail*.19f,b.hp/b.max,g.tick,full);
        if(b.hp<b.max*.7f)fireballs.damage(c,b.x+w*.17f,b.cy,h*.7f,b.hp/b.max,g.tick,full);
        if(big&&b.hp>0&&b.rightGun<=0)fireballs.damage(c,g.gunX(b,false),b.y-g.rail*1.4f,153,.12f,g.tick,full);
        if(big&&b.hp>0&&b.leftGun<=0)fireballs.damage(c,g.gunX(b,true),b.y-g.rail*1.4f,153,.12f,g.tick+23,full);
        if(b.hp<b.max*.4f&&full){
            for(int i=0;i<4;i++){
                int q=(i*9+g.tick)%36;
                oval(b.x+w*.21f+q,b.cy-q*1.7f,4+q*.24f,4+q*.25f,0x6225233e);
            }
        }
        if(b.chill>0||b.freeze>0)oval(b.x,b.y-h/2-sink,w*.52f,h*.48f,0x4296faff);
        if(big){
            float x=b.phase==0?g.gunX(b,b.leftGun>0):b.x-(b.phase==2?5:0);
            float y=b.phase==0?b.y-g.rail*1.4f:b.cy-(b.phase==2?106:0);
            int col=b.phase==2?MINT:GOLD;
            float radius=20+3*(float)Math.cos(g.tick*.13);
            if(g.route!=0){
                // Keep the aiming cue inside the accepted hit region and on the hardware.
                if(b.phase==0){
                    if(b.leftGun>0){x=b.x-.77f*g.rail;y=b.y-1.07f*g.rail;}
                    else{x=b.x+.24f*g.rail;y=b.y-1.39f*g.rail;}
                }else if(b.phase==1){
                    x=b.x+(g.route==1?48:27)*k;y=b.y-(r[1]+r[3]-386)*k;
                }
                p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);
                for(int stroke=0;stroke<2;stroke++){
                    p.setStrokeWidth(stroke==0?5:2.5f);
                    p.setColor(stroke==0?0x8c101623:b.phase==2?0xdc92fff2:0xebfff1bc);
                    for(int j=0;j<4;j++)c.drawArc(x-radius,y-radius,x+radius,y+radius,26+90*j,38,false,p);
                }
                p.setStyle(Paint.Style.FILL);p.setStrokeCap(Paint.Cap.BUTT);
            }else{
                oval(x,y,radius,radius,0x45ffe7a8);
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);
                oval(x,y,radius,radius,col);p.setStyle(Paint.Style.FILL);
                for(int j=-1;j<=1;j+=2)line(x+13*j,y,x+28*j,y,col,3);
            }
            if(g.beam>0){line(0,g.beamY,b.x,g.beamY,0x75ff866a,19);line(0,g.beamY,b.x,g.beamY,0xbaffedc2,4);}
        }
        else{
            if(b.rear&&b.x<90){
                oval(55,b.cy,43,17,0x99070d27);label(">>>",35,b.cy+6,20,GOLD);
            }
            box(b.x-27,b.y-h-sink-10,54,7,INK);
            box(b.x-25,b.y-h-sink-8,50*b.hp/b.max,3,b.chill>0?MINT:0xffff956f);
        }
        if(b.tell>0){
            int color=b.tell<11?0xafffdda6:0x69ffe7b9;
            if(b.pattern==0){
                float ox=g.barrelX(b),oy=g.barrelY(b);
                float dx=b.tx-ox,dy=b.tc-oy;
                for(int j=0;j<22;j++){
                    float t=j/22f,u=t+.024f;
                    line(ox+t*dx,oy+t*dy,ox+u*dx,oy+u*dy,color,2.5f);
                }
                oval(ox,oy,8,8,GOLD);
            }else{
                oval(b.x-80,b.ty-15,91,11,color);sheet(b.pattern==1?roadside:weapons,b.pattern==1?RelayArt.CARGO[1]:RelayArt.WEAPONS[4],b.x-83,b.ty-42,41);
            }
        }
    }
    private void hazard(Gulf g,Prop h){
            float x=h.x,y=h.y;
            if(g.route!=0){
                float cy=y-g.rail;
                if(h.kind==RAMP){
                    energy.launch(c,x,cy,g.route,g.tick,false);
                }else if(h.kind==GATE){
                    energy.gate(c,x,cy+32,rise(h),g.route,g.tick);
                }else if(h.kind==CRATE||h.kind==BARREL){
                    sheet(roadside,RelayArt.CARGO[h.kind==CRATE?4:3],x,cy,h.kind==CRATE?86:66);
                    box(x-32,cy-48,64*h.hp/(h.kind==CRATE?32:18),4,GOLD);
                }else if(h.kind==OIL){
                    if(g.route==1){
                        oval(x,cy,85,43,0x68364881);
                        for(int i=0;i<9;i++){
                            float t=i*.7f+g.tick*.062f,radius=73-4*i;
                            line(x+radius*(float)Math.cos(t),cy+radius*.52f*(float)Math.sin(t),
                                 x+radius*(float)Math.cos(t+.48f),cy+radius*.52f*(float)Math.sin(t+.48f),0x9abeffef,4);
                        }
                    }else{
                        oval(x,cy,102,42,0x69d1e7f8);
                        oval(x-31,cy-8,63,39,0x5aeafaff);oval(x+30,cy-22,54,34,0x5aeafaff);
                        label("COVER",x-29,cy+6,15,WHITE);
                    }
                }else{
                    oval(x,cy,41,37,0x51ffb272);sheet(roadside,RelayArt.CARGO[1],x,cy,73);
                }
                return;
            }
            if(h.kind!=OIL&&h.kind!=GAP)oval(x,y,h.kind==RAMP?94:h.kind==MINE?37:50,7,0x620b0f25);
            switch(h.kind){
                case MINE:hazard(1,x,y+4,86);break;
                case BAR:hazard(2,x,y+4,98);break;
                case OIL:sheet(street,RelayArt.SIDE[5],x,y,155);break;
                case RAMP:ramp(x,y);energy.launch(c,x,y,0,g.tick,false);break;
                case GATE:energy.gate(c,x,y,rise(h),0,g.tick);break;
                case BARREL:hazard(3,x,y+4,Math.max(91,g.rail*.99f));break;
                case WRECK:
                    sheet(convoy,MACHINES[1],x,y-33,116);
                    sheet(street,RelayArt.SIDE[5],x-20,y,139);break;
                case GAP:
                    box(x-67,y-37,134,74,0xff080e24);
                    for(int j=-1;j<=1;j+=2){
                        box(x+67*j-5,y-37,10,74,0xff52476b);
                        for(int v=-34;v<=22;v+=18)line(x+67*j-5,y+v+6,x+67*j+5,y+v,0xffe8ac5b,6);
                    }
                    break;
                case CRATE:
                    float extent=g.rail+16;
                    hazard(4,x,y+4,extent*107/88);box(x-31,y-extent-3,62*h.hp/32,4,GOLD);break;
            }
    }
    private void pickups(Gulf g){
        for(Prop i:g.items)if(i.hp>0&&i.x<1360&&i.x> -85){
            float y=i.y-i.z-(g.route==0?45:g.rail)+(float)Math.sin((g.tick+i.serial)*.094)*4;
            if(i.kind!=COIN)oval(i.x,y,30,30,0xbe091125);
            if(i.priority>=0){
                oval(i.x,y-39,13,12,0xce0c1634);
                number(i.priority+1,1,i.x-5,y-33,17);
            }
            if(i.kind>=RAPID){
                if(i.kind==PLASMA||i.kind==BOLT)sheet(ammo,RelayArt.AMMO[i.kind==PLASMA?1:3],i.x,y,48);
                else sheet(weapons,RelayArt.WEAPONS[i.kind-RAPID],i.x,y,56);
            }else icon(i.kind,i.x,y,i.kind==COIN?29:45);
            if(i.kind>=RAPID)label(WEAPONS[i.kind],i.x-29,y+46,16,WHITE);
        }
    }
    private void ammo(Gulf g,boolean hostile){
        for(int i=0;i<g.shotLimit;i++){
            Shot s=g.shots[i];
            if(s.power==0||(s.owner<0)!=hostile||s.x< -230||s.x>1510)continue;
            if(hostile){
                if(s.tracker>=0){
                    line(s.x,s.y,s.x-s.vx*6,s.y-s.vy*6,0x73ffe3b6,8);
                    line(s.x,s.y,s.x-s.vx*2,s.y-s.vy*2,0xd9fff3cf,6);
                }
                c.save();c.rotate((float)Math.toDegrees(Math.atan2(s.vy,s.vx)),s.x,s.y);
                sheet(ammo,RelayArt.AMMO[5],s.x,s.y,s.tracker>=0?50:35);c.restore();
            }else{
                int id=g.team[s.owner].id;
                float w=SIZE[g.team[s.owner].model]*(s.charged||s.kind==MEGA?1.55f:1)*(g.team.length>2?.83f:1);
                if(s.kind==LASER){
                    float len=s.age==1?Math.min(w*.42f,s.vx):Math.min((s.age-1)*s.vx,195);
                    float x=s.age==1?s.x:s.x-len;
                    box(x,s.y-4,len,8,COLORS[id]);box(x,s.y-1,len,2,WHITE);
                }else{
                    if(s.age==1)w=Math.min(w*.42f,s.vx);
                    // A spread exits at the muzzle, then turns along its actual displacement.
                    boolean spread=s.age==2&&s.offset!=0;
                    if(spread){c.save();c.rotate((float)Math.toDegrees(Math.atan2(s.offset,s.vx)),s.x,s.y);}
                    sheet(ammo,RelayArt.AMMO[g.coolant?2:s.kind==ROCKET?0:s.kind==MEGA||g.team[s.owner].model==8?4:s.kind==PLASMA?1:s.kind==BOLT?3:id],s.x+(s.age==1?w/2:0),s.y,w);
                    if(spread)c.restore();
                }
            }
        }
    }
    private void destroy(Gulf g){
        Breakup b=g.encounter.breakup;
        if(b.age<Breakup.CORE+5){
            Bot m=g.boss;
            int[] frame=ENEMIES[g.route][BOSS];
            float width=g.rail*1.93f*frame[2]/frame[3];
            c.save();
            if(g.route==1)c.clipRect(0,0,1280,m.y+2);
            fireballs.wreckPose(c,b,full);
            sheet(g.route==0?convoy:raiders,frame,m.x,m.y-g.rail*.965f,width);
            if(b.age>19)fireballs.damage(c,b.x+38,b.y-42,185,.09f,b.age,full);
            if(b.age>39)fireballs.damage(c,b.x-73,b.y+23,150,.09f,b.age,full);
            c.restore();
            if(g.route==1){
                for(int i=0;i<24;i++){
                    int t=(b.age+i*11)%26;
                    float x=m.x+width*(i/24f-.5f);
                    oval(x,m.y-1,20,4,0x8bd9f6ff);
                    if(full)oval(x+t*(i%2==0?1:-1),m.y-t*(5-t*.2f),4,5,0xb0dcf5ff);
                }
            }
        }
        fireballs.aftermath(c,b,full);
    }
    private void effects(Gulf g){
        int plumes=0;
        for(Flash f:g.effects)if(f.age<(f.blast?29:19)&&f.x> -140&&f.x<1420){
            if(f.blast){
                fireballs.fire(c,f.x,f.y,f.size*.54f,f.age,((int)f.x)&15,full&&plumes++<3,false);
                continue;
            }
            int[] frame=RelayArt.IMPACT[g.coolant?1:f.size>68?2:0];
            int x=frame[0],y=frame[1],w=frame[2],h=frame[3];
            float r=f.size*(.32f+f.age*.019f);
            src.set(x,y,x+w,y+h);src.offset(-RelayArt.HITS.left,-RelayArt.HITS.top);dst.set(f.x-r,f.y-r,f.x+r,f.y+r);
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
            label(d.hp==0?"REBOOT":d.time>0?WEAPONS[d.weapon]:GUNS[d.model],x+110,53,18,WHITE);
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
            box(952,161,260,26,INK);label(OBJECTIVES[g.route][g.boss.phase],961,181,19,WHITE);
        }
        box(33,665,1190,46,INK);
        label(LEVEL[g.level],52,696,22,WHITE);
        for(int i=0;i<3;i++)box(112+i*30,680,24,12,i<g.gears||g.level==4?GOLD:0xff36445c);
        label(ZONES[g.route][g.section],227,696,20,WHITE);
        box(398,681,555,10,0xff263250);box(398,681,555f*Math.min(g.tick,g.duration)/g.duration,10,MINT);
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
            float y=i==0?upper:lower;
            if(i==0){
                energy.gate(c,x,y,0.52f,g.route,g.tick);
                energy.launch(c,x,y-69,g.route,g.tick,true);
                icon(0,x+41,y-65,30);
            }
            else icon(2,x,y-35,46);
        }
    }
    void draw(Canvas canvas,Gulf g,boolean motion,boolean playing,Art graphics,boolean touchscreen){
        c=canvas;art=graphics;touch=touchscreen;full=motion;
        background(g);routes(g);
        int n=0;
        // Floor markings stay below everyone. Tall props occlude only traffic behind them.
        for(int i=0;i<g.traps.length;i++){
            Prop h=g.traps[i];
            if(h.hp<=0||h.x< -163||h.x>1443)continue;
            if(g.route!=0||h.kind==OIL||h.kind==GAP||h.kind==RAMP)hazard(g,h);
            else n=insert(n,36+i,h.y);
        }
        pickups(g);ammo(g,false);
        for(int i=0;i<g.bots.length;i++){
            Bot b=g.bots[i];if(b.hp>0&&b.x<1490)n=insert(n,i,b.y);
        }
        for(Driver d:g.team)if(d.hp>0)n=insert(n,32+d.seat,d.y);
        for(int i=0;i<n;i++){
            if(order[i]<32)robot(g,g.bots[order[i]]);
            else if(order[i]<36)player(g,g.team[order[i]-32]);
            else hazard(g,g.traps[order[i]-36]);
        }
        if(g.finish>0){
            Breakup end=g.encounter.breakup;
            if(full&&end.elapsed()<14){
                float light=1-end.elapsed()/14f,x=end.cx(end.index);
                if(g.route!=2)fireballs.pool(c,x,Math.min(628,g.boss.y),202,(int)(190*light));
                for(Driver d:g.team)if(d.hp>0&&Math.abs(d.x-x)<630)
                    fireballs.glow(c,d.x+70,d.y-d.z-g.rail*.55f,133,(int)(light*88));
            }
            destroy(g);
        }
        if(full)for(Driver d:g.team)if(d.hp>0&&d.flash>0){
            fireballs.glow(c,d.muzzleX(false),d.muzzleY(false),50,83);
            if(g.route!=2)fireballs.pool(c,d.x+69,d.y,88,63);
        }
        ammo(g,true);effects(g);
        if(g.encounter.carry!=0&&g.tick<120){
            Driver d=g.team[g.encounter.sourceSeat];
            float u=Math.min(1,g.tick/40f);
            float x=d.muzzleX()-20,y=d.muzzleY(false)-40-(1-u)*(1-u)*75;
            oval(x,y,26,24,0xc5111a38);
            oval(x,y+22,17,2,g.encounter.team[d.seat].hero.color);
            module(canvas,g.encounter.carry,x,y,42);c=canvas;
        }
        if(g.arc>0)Art.arc(c,p,g.zx,g.zy,g.tx,g.ty,g.arc);
        if(playing)hud(g);
        if(playing&&g.finish>99){
            Hero h=Hero.ALL[g.team[g.finisher].id];
            float t=Fight.clamp((g.finish-99)/14f,0,1);
            box(0,177,1280*t,102,0xe10a0b19);box(0,177,1280*t,4,GOLD);
            if(t==1){
                label(g.route==0?"TITAN DOWN":g.route==1?"ABYSS DOWN":"FORTRESS DOWN",437,244,52,GOLD);
                int pair=g.encounter.bestDuo();
                if(pair==0)art.cast.figure(c,h,Cast.WIN,310,368,255,255);
                else for(Driver d:g.team)if((pair&(1<<d.seat))!=0){
                    art.cast.figure(c,Hero.ALL[d.id],Cast.WIN,d.seat==Integer.numberOfTrailingZeros(pair)?310:965,368,255,255);
                }
            }
        }
        c=null;
    }
}
