package com.familyforce.essa.tv;

import android.graphics.*;
import static java.lang.Math.*;

/** Short-lived light and motion drawn at the actor anchors. No changes to the simulation. */
final class EnergyArt {
    private static final int ICE=0x8aedff, SNOW=0xf5ffff, GOLD=0xffcb67, BLUE=0x3e99ff;
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final Shader cool=falloff(0x56dbff),hot=falloff(0xffab44),rose=falloff(0xff78bc);
    private static Shader falloff(int color){
        return new RadialGradient(0,0,1,new int[]{0xff000000|color,0x65000000|color,color},new float[]{0,.38f,1},Shader.TileMode.CLAMP);
    }
    private static float sinf(double t){return (float)sin(t);}
    private static float cosf(double t){return (float)cos(t);}
    private void color(int rgb,float alpha){
        ink.setColor(rgb|0xff000000);
        ink.setAlpha(max(0,min(255,(int)alpha)));
    }
    private void glow(Canvas c,float x,float y,float w,float h,Shader field,float a){
        if(a<=0||w<=0||h<=0)return;
        c.save();c.translate(x,y);c.scale(w,h);
        ink.setShader(field);ink.setAlpha(min(255,(int)a));c.drawCircle(0,0,1,ink);
        ink.setShader(null);c.restore();
    }
    private void fill(Canvas c,int rgb,float a){
        path.close();color(rgb,a);c.drawPath(path,ink);
    }
    // Tapered bezier with a point at both ends.
    private void blade(Canvas c,float x,float y,float u,float v,float ex,float ey,float thickness,int rgb,float a){
        path.rewind();path.moveTo(x,y);path.quadTo(u,v,ex,ey);
        path.quadTo(u,v+thickness,x,y);fill(c,rgb,a);
    }
    private void facet(Canvas c,float x,float y,float w,float h,int rgb,float a){
        path.rewind();path.moveTo(x-w,y);path.lineTo(x,y-h);path.lineTo(x+w,y);path.lineTo(x,y+h);fill(c,rgb,a);
    }
    private void glint(Canvas c,float x,float y,float r,float a){
        facet(c,x,y,r,r*.2f,SNOW,a);facet(c,x,y,r*.19f,r*.8f,SNOW,a);
    }
    // Soft broken foam grows outwards from the stern. It never follows a boat into the air.
    void surf(Canvas c,float x,float y,float width,int t,float bank,int land){
        c.save();c.translate(x,y);c.scale(width/190f,width/190f);
        float plume=3+min(10,abs(bank))+land*1.6f;
        glow(c,-34,1,104,21,cool,96);
        for(int side=-1;side<=1;side+=2){
            float end=side*(10+plume)+bank*1.6f;
            blade(c,36,-1,-50,side*4,-130,end,side*17,0x58c9ee,105);
            for(int j=0;j<16;j++){
                float u=((t*3+j*17+(side+1)*7)%61)/61f;
                float x0=17-u*143;
                float y0=u*end+side*(j%5)*1.45f;
                float size=(2.8f+j%5)*(1-u*.57f);
                color(j%3==0?SNOW:ICE,170*(1-u));c.drawOval(x0-size*1.65f,y0-size*.42f,x0+size*1.65f,y0+size*.42f,ink);
                if(j%2==0){
                    color(SNOW,202*(1-u));c.drawCircle(x0,y0-(j%7+plume)*u*(1-u)*4,1.8f-u,ink);
                }
            }
        }
        c.restore();
    }
    void jet(Canvas c,float x,float y,float size,int t,boolean amber){
        float heat=.86f+.08f*sinf(t*.52)+.06f*sinf(t*.31);
        c.save();c.translate(x,y);c.scale(size*heat,size);
        glow(c,-9,0,44,14,amber?hot:cool,170);
        blade(c,4,-3,-11,-10,-42,0,18,amber?GOLD:ICE,144);
        blade(c,2,-2,-5,-4,-22,0,9,SNOW,219);
        c.restore();
    }
    void muzzle(Canvas c,Gulf.Driver d,int level){
        int strength=max(0,level-1);
        if(strength==0||d.flash==0)return;
        float x=d.muzzleX(),y=d.muzzleY(false);
        glow(c,x+4,y,14+4*strength,9+strength,level==4?hot:cool,33*d.flash);
        glint(c,x+3,y,5+strength*2,d.flash*34);
    }
    // Ten bevelled scales curve around the hull. Leave the nose open for gunfire.
    void shield(Canvas c,Gulf g,Gulf.Driver d,boolean full){
        int time=d.shield>0?d.shield:g.burst;
        boolean powered=d.shield==0;
        float pulse=.87f+.13f*sinf(g.tick*(time<75?.34:.085)+d.seat);
        float k=min(1,time/18f)*pulse;
        int edge=powered?GOLD:ICE,inside=powered?0xf48a32:0x229ae6;
        int color=powered?0xffe7a7:0xc5fbff;
        float w=d.car.w*d.scale*.503f,h=d.car.h*d.scale*(d.model==9?.408f:.49f)+4;
        float center=(d.car.y+d.car.h*.5f-d.car.base)*d.scale;
        c.save();c.translate(d.x,d.y-d.z+d.bounce);c.rotate((float)toDegrees(d.angle));c.translate(0,center);
        for(int side=-1;side<=1;side+=2){
            c.save();c.scale(1,side);
            if(full)glow(c,0,-h*.88f,w*.96f,h*.51f,powered?hot:cool,k*108);
            for(int i=-2;i<=2;i++){
                float u=i*.414f;
                float a=w*(u-.195f),b=w*(u+.195f),mid=w*u;
                float ya=-h*(1-.55f*(u-.195f)*(u-.195f));
                float yb=-h*(1-.55f*(u+.195f)*(u+.195f));
                float ym=-h*(1-.55f*u*u);
                float sparkle=max(0,cosf(g.tick*.055-i*.68+side));
                float band=k*(.58f+.42f*sparkle);
                path.rewind();path.moveTo(a,ya);path.lineTo(mid,ym);path.lineTo(b,yb);
                path.lineTo(b*.955f,yb+6);path.lineTo(mid*.93f,ym+16);path.lineTo(a*.955f,ya+6);fill(c,inside,127*band);
                blade(c,a,ya,mid,ym-3,b,yb,9,edge,249*band);
                blade(c,a,ya,mid,ym-3,mid,ym,3,color,209*band);
            }
            // The field refracts into a few honeycomb plates where it curves round the hull.
            for(int end=-1;end<=1;end+=2){
                for(int i=0;i<3;i++){
                    float r=min(12,h*.18f),x=(w-r*(.65f+1.5f*(i%2)))*end;
                    float y=-h*.39f+(i-1)*r*.87f;
                    float sheen=.5f+.5f*cosf(g.tick*.076+i+end*side);
                    path.rewind();path.moveTo(x-r,y);
                    path.lineTo(x-r*.5f,y-r*.83f);path.lineTo(x+r*.5f,y-r*.83f);
                    path.lineTo(x+r,y);path.lineTo(x+r*.5f,y+r*.83f);path.lineTo(x-r*.5f,y+r*.83f);
                    fill(c,edge,k*(29+63*sheen));
                    ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(1.25f);
                    color(color,k*(48+89*sheen));c.drawPath(path,ink);ink.setStyle(Paint.Style.FILL);
                }
            }
            c.restore();
        }
        if(full){
            float q=((g.tick+d.seat*19)%83)/83f;
            float u=2*q-1;
            glint(c,w*u,-h*(1-.55f*u*u),8,220*k*sinf(q*PI));
        }
        c.restore();
    }
    private void arrow(Canvas c,float x,float y,float s,int rgb,float a){
        c.save();c.translate(x,y);c.scale(s,s);
        path.rewind();path.moveTo(-16,6);path.lineTo(0,-7);path.lineTo(16,6);path.lineTo(9,6);
        path.lineTo(0,0);path.lineTo(-9,6);fill(c,rgb,a);
        c.restore();
    }
    void launch(Canvas c,float x,float y,int route,int t,boolean compact){
        int rgb=route==1?ICE:GOLD;
        float pulse=(t%48)/48f;
        if(!compact&&route!=0){
            c.save();c.translate(x,y);
            if(route==1){
                // A curling wave breaks at the simulated crest.
                path.rewind();path.moveTo(-92,29);path.cubicTo(-5,29,21,-43,92,-24);
                path.quadTo(55,-20,68,17);path.quadTo(-5,46,-92,29);fill(c,0x07719c,158);
                blade(c,-91,30,-4,14,73,-25,42,0x39d6eb,155);
                blade(c,-72,28,45,-37,91,-23,12,SNOW,222);
                for(int j=0;j<16;j++){
                    float u=((t+j*17)%41)/41f;
                    color(j%3==1?ICE:SNOW,196*(1-u));
                    c.drawCircle(81-u*(45+j*6),-21-13*sinf(PI*u)+u*u*41+j%4,1.3f+j%3,ink);
                }
            }else{
                // A visible stream of rising air, open on both sides.
                for(int i=0;i<4;i++){
                    float u=((t+i*13)%52)/52f;
                    float v=51-79*u,spread=54+29*u;
                    blade(c,-spread,v,0,v+20,spread,v-21,18,0xb9efff,136*sinf(PI*u));
                    blade(c,-spread,v,5,v+20,spread,v-21,4,SNOW,240*sinf(PI*u));
                }
            }
            c.restore();
        }
        float lift=compact?0:route==0?73:42;
        float cy=y-lift-4*sinf(2*PI*pulse);
        glow(c,x,cy,39,35,route==1?cool:hot,126);
        c.save();c.translate(x,cy);
        for(int layer=0;layer<2;layer++){
            float r=layer==0?1:.88f;
            path.rewind();path.moveTo(-25*r,4*r);path.lineTo(-17*r,-13*r);path.lineTo(0,-21*r);
            path.lineTo(17*r,-13*r);path.lineTo(25*r,4*r);path.lineTo(0,17*r);
            fill(c,layer==0?rgb:0x0d2545,layer==0?206:225);
        }
        arrow(c,0,-6,1,rgb,248);arrow(c,0,3,.69f,SNOW,215);
        arrow(c,0,-21-13*pulse,.55f,rgb,173*(1-pulse));
        c.restore();
    }
    // Projectors stay at the collision plane. The ribbon retracts as it becomes safe.
    void gate(Canvas c,float x,float y,float rise,int route,int tick){
        float h=rise*(route==0?75:63),w=route==0?58:52;
        int rgb=rise<.4f?0x71f2c9:0xff9262;
        c.save();c.translate(x,y);
        glow(c,0,0,w*1.6f,15,rise<.4f?cool:hot,90);
        if(h>1){
            color(rgb,33);c.drawRect(-w,-h,w,0,ink);
            c.save();c.clipRect(-w,-h,w,0);
            for(int i=0;i<9;i++){
                float u=-w-36+i*20+(tick%40)*.5f;
                path.rewind();path.moveTo(u,0);path.lineTo(u+6,0);path.lineTo(u+34,-h);
                path.lineTo(u+28,-h);fill(c,rgb,54);
            }
            c.restore();
            blade(c,-w,-h,0,-h-5,w,-h,11,rgb,221);
            blade(c,-w,-h,0,-h-3,w,-h,4,SNOW,244);
        }
        for(int i=-1;i<=1;i+=2){
            float u=i*w;
            color(0x10192f,244);c.drawRoundRect(u-6,-h-6,u+6,6,3,3,ink);
            color(0x8296b8,255);c.drawRoundRect(u-4,-h-5,u+4,3,2,2,ink);
            color(0x273456,255);c.drawRect(u-3,-h+1,u+3,3,ink);
            color(rgb,255);c.drawRect(u-2,-h,u+2,1,ink);
            glow(c,u,-h,15,13,rise<.4f?cool:hot,165);glint(c,u,-h,8,241);
        }
        c.restore();
    }
    private static float boltHeight(int k,int tick,int side){
        if(k==10)return -65;
        return -61+23*sinf(k*2.26+tick/3+side)+15*cosf(k*4.93-side*tick/4);
    }
    // The leading edge reaches the target on the simulation contact tick.
    void attack(Canvas c,Fight f,boolean full){
        if(f.grab!=null&&!f.linked)return;
        int t=f.age;
        float q=MarketMotion.ease((t-5f)/(f.linked?11:7));
        float life=MarketMotion.ease((t-5f)/4)*(1-MarketMotion.ease((t-(f.linked?20:13))/12f));
        int family=f.hero.ordinal();
        boolean team=f.lead.street!=null&&f.lead.players>=3;
        if(team)life*=f.linked?.56f:.74f;
        float w=(f.linked?390:f.hero.reach)*q;
        int rgb=family==0?0xff694d:family==1?GOLD:family==2?0xffa2df:0x66f1ff;
        Shader flare=family==2?rose:family==3?cool:hot;
        c.save();c.translate(f.x,f.y-f.z);c.scale(f.face,1);
        for(int side=1;side>=-1;side-=2){
            if(side<0&&family==3&&!f.linked)break;
            c.save();c.scale(side,1);
            float j=side<0?.78f:1;
            float a=life*j;
            float drift=max(0,t-12);
            glow(c,w*.58f,-47,w*.68f,73,flare,81*a);
            if(f.linked&&!team||family==0){
                // Impact splits the pavement into staggered flares.
                for(int i=0;i<6;i++){
                    float z=(i+.45f)/6;
                    float x=w*z+14*sinf(side+i*9.22);
                    float y=-8+12*sinf(i*4.3+side);
                    float high=(38+79*(1-z)+23*sinf(1.8*i+side))*max(.05f,1-drift*.042f);
                    float tip=x+13+22*sinf(i*2.63+side+drift*.12);
                    glow(c,x,y-7,45,44,hot,153*a);
                    path.rewind();path.moveTo(x-29,y);path.quadTo(x+2,y-9,x-13,y-high*.58f);
                    path.lineTo(x+4,y-high*.42f);path.quadTo(x-3,y-high*.81f,tip,y-high);
                    path.quadTo(x+4,y-high*.39f,x+27,y-high*.49f);
                    path.quadTo(x+29,y-11,x+4,y);fill(c,0xff5128,159*a);
                    blade(c,x-30,y,x+14,y-15,tip,y-high*.92f,21,0xffe892,223*a);
                }
                blade(c,8,-8,w*.6f,14,w,-11,-19,GOLD,233*a);
                blade(c,20,-10,w*.65f,7,w,-11,-5,SNOW,251*a);
            }
            if(f.linked&&!team||family==1){
                // Forked arcs with a cobalt corona and a warm core.
                float origin=-54;
                for(int i=0;i<(full?4:team?1:3);i++){
                    float u0=i==0?0:i*.2f;
                    float v0=i==0?origin:boltHeight(i*2,t,side);
                    path.rewind();path.moveTo(w*u0,v0);
                    int steps=i==0?10:5;
                    for(int k=1;k<=steps;k++){
                        float u=k/(float)steps;
                        float x=i==0?w*u:w*(u0+u*(i==2?.32f:.26f)+.039f*sinf(k*2.6+i));
                        float y=i==0?boltHeight(k,t,side):v0+u*(i==2?62:-58)+12*sinf(k*2.4+t/3+i*side);
                        path.lineTo(x,y);
                    }
                    ink.setStyle(Paint.Style.STROKE);ink.setStrokeJoin(Paint.Join.ROUND);
                    for(int m=0;m<3;m++){
                        ink.setStrokeWidth((m==0?17:m==1?6:2)*(i==0?1:.6f));
                        color(m==0?BLUE:m==1?GOLD:SNOW,(m==0?87:m==1?186:250)*a);
                        c.drawPath(path,ink);
                    }
                    ink.setStyle(Paint.Style.FILL);ink.setStrokeJoin(Paint.Join.MITER);
                    if(i>0)glint(c,w*u0,v0,7+4*sinf(t+i),212*a);
                }
                glow(c,w,-65,43,67,cool,164*a);
            }else if(family==2){
                // Ice fans outward in individual faceted shards.
                for(int i=0;i<7;i++){
                    float u=(i+1)/7f;
                    float x=w*u,base=4+15*sinf(i*2.47+side);
                    float h=(63+88*(1-u)+sinf(i*4.3)*32)*(.62f+.38f*q);
                    float lean=22+25*u;
                    path.rewind();path.moveTo(x-29,base);path.lineTo(x-14,base-h*.44f);
                    path.lineTo(x+lean,base-h);path.lineTo(x+13,base-h*.3f);path.lineTo(x+5,base);fill(c,0x608fff,164*a);
                    path.rewind();path.moveTo(x-29,base);path.lineTo(x+lean,base-h);path.lineTo(x-6,base-h*.36f);fill(c,ICE,205*a);
                    blade(c,x+3,base,x+6,base-h*.4f,x+lean,base-h,24,rgb,222*a);
                    glint(c,x+lean,base-h,6+i%3*3,206*a);
                }
            }else if(family==3){
                // Sulaiman cuts through the lane in the facing direction only.
                for(int i=0;i<3;i++){
                    float h=39+i*44;
                    blade(c,-40-i*18,-h+9,w*.58f,-h+94-i*67,w-i*39,-82+i*12,-53,BLUE,157*a);
                    blade(c,-40-i*18,-h,w*.58f,-h+85-i*67,w-i*39,-82+i*12,-19,ICE,249*a);
                }
                blade(c,w-82,-162,w+41,-108,w-22,-8,-56,SNOW,211*a);
            }
            if(full)for(int n=0;n<13;n++){
                float u=(n*.38197f+t*.023f)%1;
                float px=u*w,py=-23-((n*41)%115)*sinf(PI*u)-drift*1.5f;
                facet(c,px,py,2+n%5,1+n%3,n%3==0?SNOW:rgb,210*a*sinf(PI*u));
            }
            c.restore();
        }
        c.restore();
    }
}
