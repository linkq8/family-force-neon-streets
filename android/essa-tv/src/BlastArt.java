package com.familyforce.essa.tv;

import android.graphics.*;
import static java.lang.Math.*;

/** Deterministic fireballs, embers and falling steel. The simulation owns every clock.
 * Reuses one path, gradient and painter even if several warheads go off together. */
final class BlastArt {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path crown=new Path();
    private final Path[] plumes={new Path(),new Path(),new Path()};
    private final RadialGradient light=new RadialGradient(0,0,1,
        new int[]{0xaafff3b5,0x86ff912c,0x00fc391d},new float[]{0,.38f,1},Shader.TileMode.CLAMP);
    private final float[] dx=new float[32],dy=new float[32];
    private final float[] rays=new float[64];
    BlastArt(){
        for(int i=0;i<32;i++){
            dx[i]=(float)cos(i*PI/16);dy[i]=(float)sin(i*PI/16);
            float r=(i&1)==1?.48f:.75f+(i*13%7)*.052f;
            if(i==0)crown.moveTo(dx[i]*r,dy[i]*r);else crown.lineTo(dx[i]*r,dy[i]*r);
        }
        crown.close();
        // Lobed silhouettes and broken rims keep the smoke from reading as bubbles.
        for(int j=0;j<plumes.length;j++){
            Path cloud=plumes[j];
            for(int k=0;k<32;k++){
                float r=.73f+((k*17+j*23+k*k*7)%29)*.011f;
                float x=dx[k]*r,y=dy[k]*r;
                if(k==0)cloud.moveTo(x,y);else cloud.lineTo(x,y);
            }
            cloud.close();
        }
    }
    private void disc(Canvas c,float x,float y,float r,int color){
        p.setColor(color);c.drawCircle(x,y,r,p);
    }
    void glow(Canvas c,float x,float y,float size,int alpha){
        c.save();c.translate(x,y);c.scale(size,size);p.setShader(light);p.setAlpha(alpha);
        c.drawCircle(0,0,1,p);p.setShader(null);c.restore();
    }
    void shock(Canvas c,float x,float y,float r,int color,float width){
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);disc(c,x,y,r,color);p.setStyle(Paint.Style.FILL);
    }
    // Distinct, off-axis lobes with an expanding hot rim then a column of cooling smoke.
    void fire(Canvas c,float x,float y,float size,int age,int seed,boolean full,boolean core){
        if(age<0||age>=(core?40:29))return;
        float t=age/(core?40f:29f),heat=max(0,1-t*1.76f);
        float r=size*(.14f+.86f*(float)sqrt(min(1,4*t)));
        if(!full){
            disc(c,x,y,r*.5f,((int)(115*(1-t))<<24)|0xff9f55);
            shock(c,x,y,r*(.45f+t),((int)(160*(1-t))<<24)|0xffce8d,3);return;
        }
        if(heat>0){
            glow(c,x,y,r*2.1f,(int)(215*heat));
            shock(c,x,y,r*(.6f+1.82f*t),((int)(156*heat)<<24)|0xffdda2,2+heat*2);
        }
        int n=core?11:7;
        for(int i=0;i<n;i++){
            int k=(seed+i*32/n)&31;
            float d=.34f+t*(.55f+(i%3)*.17f);
            float u=x+dx[k]*r*d,v=y+dy[k]*r*d-r*t*t*(.76f+(i%4)*.29f);
            float b=r*(.46f+(i*7%5)*.043f)*(1-.45f*t);
            int op=(int)(255*min(1,(1-t)*1.86f))<<24;
            Path plume=plumes[(seed+i)%3];
            c.save();c.translate(u,v);c.scale(b,b);c.rotate(k*11.25f+t*47);
            p.setColor(op|(t<.33f?0x721626:0x262033));c.drawPath(plume,p);
            c.translate(-.058f,.012f);c.scale(.9f,.88f);
            p.setColor(op|(t>.42f?0x574558:0xd43912));c.drawPath(plume,p);
            c.translate(-.11f,.016f);c.scale(.86f,.82f);
            p.setColor(op|(t<.38f?0xff8216:t<.53f?0xac452c:0x70606a));
            c.drawPath(plume,p);
            if(heat>0){
                c.scale(.82f,.8f);c.translate(-.15f,.03f);
                p.setColor(heat>.42f?0xffffde51:0xfff87715);c.drawPath(plumes[(i+1)%3],p);
                if(heat>.51f){c.scale(.72f,.67f);p.setColor(0xfffff5ac);c.drawPath(plume,p);}
            }
            c.restore();
        }
        if(heat>0){
            float w=r*heat;
            c.save();c.translate(x,y);c.rotate(seed*17+age);c.scale(w,w);
            p.setColor(0xffffad20);c.drawPath(plumes[1],p);
            c.scale(.82f,.82f);p.setColor(0xffffee83);c.drawPath(plumes[2],p);
            if(t<.19f){
                p.setColor(((int)(255*(1-t/.19f))<<24)|0xfff7de);
                c.scale(1.31f,1.31f);c.drawPath(crown,p);
            }
            c.restore();
        }
        int count=core?16:8;
        for(int i=0;i<count;i++){
            int k=(i*32/count+seed)&31;
            float dist=size*(.58f+((i*17+seed)%7)*.12f)*t*2.6f;
            float u=x+dx[k]*dist,v=y+dy[k]*dist+size*t*(1.4f*t-.78f);
            if(i%3==0){
                float s=(core?7:4)*(1-t*.71f);
                c.save();c.translate(u,v);c.rotate(age*(i+7));
                p.setColor(0xff17243a);c.drawRect(-s*1.6f,-s,s*1.5f,s,p);
                p.setColor(0xffb9d4e7);c.drawRect(-s*1.45f,-s,s*.82f,-s*.32f,p);c.restore();
            }
            rays[4*i]=u;rays[4*i+1]=v;rays[4*i+2]=u-dx[k]*r*.12f;rays[4*i+3]=v-dy[k]*r*.12f;
        }
        p.setStrokeWidth(core?3:2);p.setColor(((int)(250*(1-t))<<24)|0xffdb68);c.drawLines(rays,0,count*4,p);
    }
    void damage(Canvas c,float x,float y,float size,float health,int clock,boolean full){
        if(health>.7f||health<=0)return;
        float a=size*.07f;
        int age=(clock+(int)x/19)%47;
        disc(c,x,y,a,0x81160f1a);
        disc(c,x,y,a*.48f,age<17?0xdfeb6627:0x9a593127);
        if(full&&age<10){
            p.setStrokeWidth(2);p.setColor(0xdfffb454);
            for(int i=0;i<3;i++){
                int k=18+i*3;
                c.drawLine(x+dx[k]*age*2,y+dy[k]*age*2,x+dx[k]*age*3,y+dy[k]*age*3,p);
            }
        }
        if(health>.4f)return;
        for(int j=0;j<(full?5:2);j++){
            int t=(clock+j*9)%45;
            float u=x+t*.61f+dy[(t+j*7)%32]*a*.5f;
            disc(c,u,y-1.55f*t,a*(.44f+t*.028f),((int)((45-t)*2.6f)<<24)|0x292339);
        }
        if(health<.15f)glow(c,x,y,a*3,clock%18<6?170:62);
    }
    void core(Canvas c,float x,float y,float size,float hp,int clock,boolean motion){
        if(hp>.7f||hp<=0)return;
        float open=Fight.clamp((.7f-hp)*2.1f,0,1);
        float r=size*(.56f+.44f*open);
        float red=hp<.15f&&motion?(float)Math.sin(clock*.27):0;
        disc(c,x,y,r*1.23f,0xff10132a);shock(c,x,y,r*1.08f,0xff917c72,2);
        for(int i=0;i<6;i++){
            int k=(i*32/6);
            float dist=r*(.78f+.57f*open);
            float u=x+dx[k]*dist,v=y+dy[k]*dist;
            p.setColor(0xff202036);c.drawRect(u-r*.32f,v-r*.21f,u+r*.32f,v+r*.21f,p);
            p.setColor(0xffa8b1bc);c.drawRect(u-r*.3f,v-r*.21f,u+r*.26f,v-r*.09f,p);
        }
        if(motion)glow(c,x,y,r*2.4f,(int)(88+55*open+38*red));
        disc(c,x,y,r*(.35f+.4f*open),hp>.4f?0xffe5853e:0xfffa4625);
        disc(c,x,y,r*(.18f+.18f*open+.04f*red),0xffffe993);
    }
    void pool(Canvas c,float x,float y,float width,int opacity){
        c.save();c.translate(x,y);c.scale(1,.19f);glow(c,0,0,width,opacity);c.restore();
    }
    void reflection(Canvas c,Breakup b,Fight[] heroes,int count){
        if(b.age<=0||b.elapsed()>=14)return;
        float x=b.cx(b.index),y=b.cy(b.index),v=1-b.elapsed()/14f;
        pool(c,x,Math.min(638,b.y+b.height*.46f),b.height*.84f,(int)(192*v));
        for(int i=0;i<count;i++){
            Fight h=heroes[i];float dx=h.x-x;
            float w=v*Fight.clamp(1-Math.abs(dx)/470,0,1);
            if(w>0)glow(c,h.x-(dx>0?29:-29),h.y-h.z-105*h.hero.scale,93*h.hero.scale,(int)(136*w));
        }
    }
    void aftermath(Canvas c,Breakup b,boolean full){
        if(b.age<=0||b.age>Breakup.END)return;
        if(b.phase()==1&&b.elapsed()<5){
            shock(c,b.cx(b.index),b.cy(b.index),b.height*(.085f+.032f*b.elapsed()),0x8394eafa,2);
        }
        // Bound concurrent plumes even during a chain reaction.
        for(int i=Math.max(0,b.index-(full?3:1));i<=b.index;i++){
            boolean core=i==Breakup.TIME.length-1;
            float size=core?min(176,b.height*.67f):b.height*((i<3?.12f:i<6?.21f:.25f)+(i%3)*.024f);
            fire(c,b.cx(i),b.cy(i),size,b.age-Breakup.TIME[i],i*3+1,full,core);
        }
    }
    void wreckPose(Canvas c,Breakup b,boolean full){
        float shake=full?max(0,5-b.elapsed())*((b.age&1)==1?1:-1):0;
        c.translate(b.drift(b.age)+shake,b.drop(b.age));
        c.rotate(b.roll(),b.x,b.y);
    }
}
