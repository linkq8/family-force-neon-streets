package com.familyforce.essa.tv;

import android.graphics.*;
import static com.familyforce.essa.tv.RobotRig.*;
import static com.familyforce.essa.tv.MarketMotion.*;
import static java.lang.Math.*;

/** Rigid articulated parts from one untouched master per pair. Pivots are in
 * source pixels. Only the propeller blades change projection as they turn. */
final class Squadron {
    private final int[] box;
    private final FleetKeys.Key[] keys;
    private final Bitmap[] drawings=new Bitmap[4];
    private final RectF dst=new RectF();
    private final Rect section=new Rect();
    void load(Bitmap page,int id){
        for(int i=0;i<keys.length;i++){
            FleetKeys.Key k=keys[i];
            if(k.page!=id)continue;
            Bitmap sprite=Bitmap.createBitmap(page,k.l,k.t,k.r-k.l,k.b-k.t);
            sprite.prepareToDraw();
            drawings[i]=sprite;
        }
    }
    private final Joint body;
    private final Joint[] part;
    private final Paint metal=new Paint(Paint.ANTI_ALIAS_FLAG);

    Squadron(Bitmap page,int route,int kind){
        keys=FleetKeys.frames(route,kind);
        box=FleetPose.box(route,kind);
        Path[] cuts;
        if(box==FleetPose.SKI){
            cuts=new Path[]{
                region(755,310,825,362),
                mask(845,238,968,238,970,297,951,318,924,333,879,337,847,319),
                mask(849,337,911,336,942,316,962,333,953,355,930,368,880,373,851,360)};
        }else if(box==FleetPose.SUB){
            cuts=new Path[]{region(1359,306,1407,427),region(1194,246,1299,321),
                region(1162,416,1215,472),region(1215,416,1266,472),region(1266,416,1324,472)};
        }else if(box==FleetPose.JET){
            cuts=new Path[]{
                mask(795,215,948,215,935,301,902,322,855,337,809,325),
                mask(936,310,971,238,1056,242,1012,346,973,341),
                mask(886,381,992,380,1055,467,1044,486,987,483,889,405)};
        }else if(box==FleetPose.UAV){
            cuts=new Path[]{region(1084,222,1294,309),region(1294,222,1504,309),
                region(1152,436,1266,478)};
        }else if(box==FleetPose.SHIP){
            cuts=new Path[]{region(656,319,757,376),region(656,377,757,427),
                mask(796,254,912,245,910,315,865,332,813,329),
                region(919,262,961,315),region(961,262,1008,315)};
        }else{
            cuts=new Path[]{region(1060,330,1159,378),region(1060,380,1159,427),
                mask(1225,244,1322,244,1321,322,1260,330,1239,327),
                mask(1352,334,1366,270,1469,270,1464,344,1360,365),
                mask(1351,412,1411,416,1454,462,1393,462)};
        }
        Path base=region(box[0],box[1],box[0]+box[2],box[1]+box[3]);
        part=new Joint[cuts.length];
        for(int i=0;i<cuts.length;i++){
            cuts[i].op(base,Path.Op.INTERSECT);
            base.op(cuts[i],Path.Op.DIFFERENCE);
            part[i]=new Joint(page,cuts[i],0,0);
        }
        body=new Joint(page,base,0,0);
    }
    private void plate(Canvas c,Paint p,float x,float y,float w,float h){
        metal.setColor(0xff15152c);metal.setAlpha(p.getAlpha());
        c.drawRoundRect(x,y,x+w,y+h,6,6,metal);
    }
    private void signal(Canvas c,Paint p,float x,float y,float r,float power){
        metal.setColor(0xffffce52);metal.setAlpha((int)(p.getAlpha()*power*.65f));
        c.drawCircle(x,y,r,metal);
        metal.setColor(0xfffff5cb);metal.setAlpha((int)(p.getAlpha()*power));
        c.drawCircle(x,y,r*.53f,metal);
    }
    private void rotor(Canvas c,Paint p,int i,float x,float tilt,float spin){
        plate(c,p,x-13,289,26,50);
        int saved=c.save();
        c.rotate(tilt,x,305);
        part[i].draw(c,p);
        // The blades inside a duct turn about the hub. The shroud stays rigid.
        c.translate(x,255);c.scale(1,.18f);c.rotate(spin);
        metal.setColor(0xff524243);metal.setAlpha(p.getAlpha());metal.setStrokeWidth(12);
        for(int j=0;j<3;j++){
            c.drawLine(21,0,56,0,metal);c.rotate(120);
        }
        c.restoreToCount(saved);
    }
    void draw(Canvas c,Paint p,Gulf g,Gulf.Bot b){
        int t=b.age;
        int dt=b.shotTick>0?g.tick-b.shotTick:999;
        int drop=b.releaseTick>0?g.tick-b.releaseTick:999;
        float recoil=pulse(dt,0,3,17);
        float ready=b.tell>0?ease((58-b.tell)/42f):b.ram?1:1-ease(min(dt,drop)/16f);
        int frame=FleetKeys.index(g,b);
        if(frame>=0){
            FleetKeys.Key k=keys[frame];
            Bitmap sprite=drawings[frame];
            // Lock the anchor during aim and contact. Recoil is deliberately
            // delayed until after the shot has separated from the muzzle.
            float kick=frame==3&&dt>0&&dt<12?pulse(dt,2,5,12):0;
            float x=k.x+kick*(b==g.boss?16:8);
            dst.set(x,k.y,x+sprite.getWidth()*k.scale,k.y+sprite.getHeight()*k.scale);
            int slide=frame==2?FleetKeys.sleeve(g,b):0;
            if(slide==0)c.drawBitmap(sprite,null,dst,p);
            else{
                // The region before the sleeve is empty except for the gun.
                // Slide a rigid tip behind the fixed collar; no stretching.
                int seam=box==FleetPose.SKI?52:box==FleetPose.UAV?47:61;
                int top=box==FleetPose.UAV?76:0;
                float edge=x+seam*k.scale;
                if(top!=0){
                    section.set(0,0,seam,top);
                    dst.right=edge;dst.bottom=k.y+top*k.scale;
                    c.drawBitmap(sprite,section,dst,p);
                    dst.bottom=k.y+sprite.getHeight()*k.scale;
                    dst.top=k.y+top*k.scale;
                }
                section.set(0,top,seam-slide,sprite.getHeight());
                dst.left=x+slide*k.scale;dst.right=edge;
                c.drawBitmap(sprite,section,dst,p);
                section.set(seam,0,sprite.getWidth(),sprite.getHeight());
                dst.top=k.y;dst.left=edge;dst.right=x+sprite.getWidth()*k.scale;
                c.drawBitmap(sprite,section,dst,p);
            }
            boolean upper=b==g.boss&&(dt<11?b.firedUpper:b.leftGun>0&&b.count%2==0);
            float bore=upper?k.upper:k.lower;
            if(b.pattern==0&&b.tell>0)signal(c,p,k.tip+slide*k.scale,bore,9,ready);
            if(dt>=0&&dt<=2&&b.shotTick>0)signal(c,p,k.tip,bore,14-dt*3,1);
            if(b==g.boss)signal(c,p,box==FleetPose.SHIP?896:1292,386,19,.35f+.4f*ready+.16f*(float)sin(t*.25));
            return;
        }
        float hit=min(1,b.hit*.22f);
        float wave=(float)sin(t*.108+b.id),lag=(float)sin(t*.108+b.id-.85);
        float aim=b.tell>0||dt<=3?0:wave*(1-ready);
        if(box==FleetPose.SKI){
            plate(c,p,818,324,23,30);plate(c,p,893,313,55,39);
            plate(c,p,878,342,58,28);
            body.draw(c,p);
            part[0].move(c,p,826,340,7*aim,16*recoil,0);
            part[1].move(c,p,931,328,5*wave-12*ready+13*hit+9*recoil,5*recoil-5*ready,4+5*ready);
            part[2].move(c,p,944,338,3*lag+6*recoil,3*recoil,2);
            signal(c,p,777+16*recoil,339,9,ready);
        }else if(box==FleetPose.SUB){
            plate(c,p,1347,354,34,29);plate(c,p,1214,311,64,21);
            float spin=(float)cos(t*(b.k==1?.48:.67));
            c.save();c.scale(1,.31f+.69f*abs(spin),1375,368);part[0].draw(c,p);c.restore();
            part[1].move(c,p,1246,320,2*wave,0,5+4*wave+9*ready);
            for(int i=0;i<3;i++){
                float x=1190+i*50;
                float lower=(b.pattern==1?ready:0)*ease((48-b.tell-i*8)/22f);
                float open=pulse(drop,0,4,22);
                float dy=lower*12+open*10;
                plate(c,p,x-5,405,10,25+dy);
                part[2+i].move(c,p,x,415,10*(float)sin(t*.12-i*.48)+7*hit,0,dy);
                signal(c,p,x,441+dy,6,lower);
            }
            body.draw(c,p);signal(c,p,1163,366,10,ready);
        }else if(box==FleetPose.JET){
            plate(c,p,850,312,58,33);plate(c,p,959,329,36,24);
            plate(c,p,906,384,80,29);
            part[1].move(c,p,974,338,7*lag+10*ready-8*hit,0,6);
            body.draw(c,p);
            part[0].move(c,p,904,320,6*wave-11*ready+11*hit+8*recoil,6*recoil,4+5*ready);
            part[2].move(c,p,895,394,4*lag-9*ready+7*hit,0,0);
            signal(c,p,724,408,9,ready);
        }else if(box==FleetPose.UAV){
            plate(c,p,1254,445,35,26);
            body.draw(c,p);
            float lean=(b.k==2?7:5)*wave+11*ready-8*hit;
            rotor(c,p,0,1185,lean,t*31%360);
            rotor(c,p,1,1400,-lean,-(t*31%360));
            part[2].move(c,p,1265,456,5*aim,21*recoil,0);
            signal(c,p,1177+21*recoil,457,10,ready);
        }else{
            boolean ship=box==FleetPose.SHIP;
            float neck=ship?865:1284;
            float core=ship?896:1292;
            plate(c,p,neck-30,305,57,34);
            if(!ship){plate(c,p,1354,330,55,27);plate(c,p,1351,409,47,20);}
            body.draw(c,p);
            for(int i=0;i<2;i++){
                boolean upper=i==0;
                boolean firing=dt<17?upper==b.firedUpper:upper==(b.leftGun>0&&b.count%2==0);
                float slide=firing?25*recoil:4+4*(upper?wave:lag);
                float x=box[4]+slide,y=box[5+i];
                part[i].move(c,p,0,0,0,slide,0);
                if(firing)signal(c,p,x,y,12,ready);
                if(ship)part[3+i].move(c,p,0,0,0,0,6+5*(float)sin(.22*t+i*PI)+6*recoil);
                else part[3+i].move(c,p,1357,upper?347:416,(upper?-1:1)*(3*wave+9*ready+6*hit),-3,upper?2:-2);
            }
            part[2].move(c,p,neck,322,4*wave-8*ready+9*hit+10*recoil,3*recoil,5+5*ready);
            signal(c,p,core,386,18,.19f+.5f*ready+.17f*(float)sin(t*(b.phase+1)*.13));
        }
    }
}
