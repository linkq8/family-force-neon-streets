package com.familyforce.essa.tv;

import android.content.res.AssetManager;
import android.graphics.*;
import java.io.*;
import static com.familyforce.essa.tv.Fight.*;

/** Joint masks in the approved 2172 x 724 source space. The empty overscan belongs
 * to the canvas, never to the PNG. No keying, alpha repair or generated atlases. */
final class SundaeArt {
    private final Paint ink=new Paint(Paint.FILTER_BITMAP_FLAG|Paint.ANTI_ALIAS_FLAG);
    private final Bitmap[] rooms=new Bitmap[3], robots=new Bitmap[4];
    private final Rect[] faces=new Rect[4];
    private final RectF frame=new RectF(),page=new RectF(0,0,2172,724);
    private final Path[] body=new Path[4];
    private final Paint signal=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Joint[][] joints=new Joint[4][];
    private final Piece[] shells=new Piece[4];
    // Cache the same canvas clips that animate the rig. Keep source pages and
    // pivots untouched. A tight, padded viewport avoids full-sheet textures
    // per joint, and is built only on the loading worker, never on first hit.
    private static final class Piece {
        final RectF bounds;
        final Bitmap layer;
        Piece(Bitmap source,Path clip){
            RectF r=new RectF();clip.computeBounds(r,true);
            int l=Math.max(0,(int)Math.floor(r.left/2)-1);
            int t=Math.max(0,(int)Math.floor(r.top/2)-1);
            int w=Math.min(source.getWidth(),(int)Math.ceil(r.right/2)+1)-l;
            int h=Math.min(source.getHeight(),(int)Math.ceil(r.bottom/2)+1)-t;
            bounds=new RectF(2*l,2*t,2*(l+w),2*(t+h));
            layer=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
            Canvas local=new Canvas(layer);
            local.translate(-l,-t);local.scale(.5f,.5f);
            Paint surface=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
            BitmapShader shader=new BitmapShader(source,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
            Matrix m=new Matrix();m.setScale(2,2);shader.setLocalMatrix(m);
            surface.setShader(shader);local.drawPath(clip,surface);
            layer.prepareToDraw();
        }
        void draw(Canvas target,Paint paint){target.drawBitmap(layer,null,bounds,paint);}
    }
    private static final int[][][] FALLS={
        {{1784,341,74,77,-12}},
        {{292,395,103,87,27},{468,366,93,117,32},{404,272,79,45,15},{1320,333,91,69,18},{1090,405,49,89,23}}
    };
    private static final int[][][] PALMS={
        {{80,139},{306,146},{848,184},{2120,136}},{{77,137},{2109,150}}
    };
    private final float[] water=new float[4*16];
    private final Bitmap canopy=Bitmap.createBitmap(276,198,Bitmap.Config.ARGB_8888);
    private void scenery(Canvas c,int zone,float pan,int tick){
        if(zone>1)return;
        c.save();c.translate(-pan-6,-2);
        ink.setStrokeWidth(1.75f);
        for(int[] fall:FALLS[zone]){
            int x=fall[0],y=fall[1],w=fall[2],h=fall[3],drift=fall[4];
            if(x<pan-w||x>pan+1280+w)continue;
            int n=0;
            for(int j=0;j<16;j++){
                float u=(tick*.024f+j*.237f)%1,v=Math.min(1,u+.13f);
                float xx=x+j*43%w-w*.5f;
                water[n++]=xx+drift*(float)Math.sqrt(u);water[n++]=y+h*u;
                water[n++]=xx+drift*(float)Math.sqrt(v);water[n++]=y+h*v;
            }
            ink.setColor(0x8eddf8ff);c.drawLines(water,ink);
            float r=w*(.55f+tick%61/110f);
            ink.setAlpha(76-tick%61);ink.setStyle(Paint.Style.STROKE);
            c.drawOval(x+drift-r,y+h-8,x+drift+r,y+h+8,ink);
            ink.setStyle(Paint.Style.FILL);
        }
        ink.setAlpha(255);
        for(int[] palm:PALMS[zone]){
            if(palm[0]<pan-155||palm[0]>pan+1435)continue;
            c.save();c.translate(palm[0],palm[1]);
            c.rotate(3.8f*(float)Math.sin(tick*.029+palm[0]));
            c.drawBitmap(canopy,-138,-151,ink);c.restore();
        }
        c.restore();
    }
    private static final int[] HEIGHT={146,191,304,224}, BASE={693,682,713,706},
        CX={1056,1052,1087,1060}, SPAN={653,637,694,695};
    private static final int[] PAN={0,448,880,0,440,880,440};
    private static final class Joint {
        final String id;
        final int x,y;
        final Path shape;
        Piece piece;
        Joint(String name,int px,int py,Path p){id=name;x=px;y=py;shape=p;}
    }
    SundaeArt(AssetManager files,Bitmap exterior)throws IOException{
        rooms[0]=exterior;
        String[] names={"cherry","scoop","twin","palm","rapids","throne"};
        for(int i=0;i<names.length;i++)try(InputStream in=files.open("Sundae/"+names[i]+".png")){
            BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=i<4?2:1;opts.inMutable=i>=4;
            Bitmap b=BitmapFactory.decodeStream(in,null,opts);
            if(b==null||i<4&&!b.hasAlpha())throw new IOException(names[i]);
            if(i<4){
                b.prepareToDraw();
                robots[i]=b;
            }else rooms[i-3]=b;
        }
        face(0,1144,310,188);face(1,1154,261,141);face(2,1121,163,251);face(3,1088,292,114);
        // Only backgrounds. Bake the stationary floor tint on the loading
        // worker once per room. The room is drawn at y=-2 at native scale.
        Paint floor=new Paint();
        floor.setShader(new LinearGradient(0,450,0,730,0x00212f48,0x85435c73,Shader.TileMode.CLAMP));
        for(int i=0;i<rooms.length;i++){
            Bitmap room=rooms[i];
            if(!room.isMutable())room=room.copy(Bitmap.Config.ARGB_8888,true);
            new Canvas(room).drawRect(0,450,room.getWidth(),room.getHeight(),floor);
            room.prepareToDraw();rooms[i]=room;
        }
        Path frond=new Path();
        for(int j=0;j<3;j++){
            float end=39-j*60;
            frond.moveTo(0,0);frond.quadTo(67,end*.5f-97,113+j*10,end);
            frond.quadTo(67,end*.5f-78,0,0);frond.close();
        }
        Canvas palm=new Canvas(canopy);
        palm.translate(138,151);ink.setColor(0x86132742);
        palm.drawPath(frond,ink);palm.scale(-1,1);palm.drawPath(frond,ink);
        canopy.prepareToDraw();ink.setColor(Color.WHITE);
        rig();
        for(int i=0;i<robots.length;i++){
            shells[i]=new Piece(robots[i],body[i]);
            for(Joint j:joints[i])j.piece=new Piece(robots[i],j.shape);
        }
    }
    private void face(int i,int x,int y,int r){
        faces[i]=new Rect((x-r)/2,Math.max(0,(y-r)/2),(x+r)/2,Math.min(362,(y+r)/2));
    }
    void portrait(Canvas c,int type,RectF box){
        ink.setAlpha(255);c.drawBitmap(robots[type],faces[type],box,ink);
    }
    void background(Canvas c,Fight f,boolean lite){
        int w=f.wave,zone=w/3;
        float p=f.travel?f.progress():0;
        float offset=PAN[w];
        if(p>0&&w%3<2)offset+=(PAN[w+1]-offset)*p;
        frame.set(-offset-6,-2,2166-offset,722);ink.setAlpha(255);
        c.drawBitmap(rooms[zone],null,frame,ink);
        if(!lite){
            scenery(c,zone,offset,f.clock);
            for(int i=0;i<28;i++){
                float phi=f.clock*.056f+i*1.91f;
                float x=(i*227+1510-offset*.62f)%1370-45,y=425+i*23%69;
                ink.setColor(Color.argb(73+(int)(70*Math.sin(phi)),214,246,255));
                float r=7+(float)Math.sin(phi)*5;
                c.drawOval(x-r,y-1,x+r,y+1,ink);
            }
        }
        if(f.court.iceTime>0){
            float x=f.court.iceX,y=f.court.iceY;
            ink.setColor(0x52c9f3fc);c.drawOval(x-110,y-43,x+110,y+43,ink);
        }
        if(p>0&&w%3==2)c.drawColor(Color.argb((int)(210*p*p*p),17,30,49));
        else if(w>0&&w%3==0&&f.foes[0].state==ENTRY&&f.foes[0].age<17)
            c.drawColor(Color.argb(204-12*f.foes[0].age,17,30,49));
    }
    void draw(Canvas c,Enemy e,int clock,int alpha){
        int i=e.type,t=e.age;
        float k=HEIGHT[i]/(float)SPAN[i],life=e.ice>0?0:1;
        float moving=e.moving&&e.state==READY?life:0;
        float step=moving*RobotRig.travel(e.walk);
        float other=moving*RobotRig.travel(e.walk+.5f);
        float breath=(float)Math.sin(clock*.078+i)*life;
        float load=e.state==WINDUP||e.state==STRIKE?MarketMotion.brace(e):0;
        float force=e.state==STRIKE?MarketMotion.pulse(t,0,8,20):0;
        float lean=e.state==RECOIL?-6*life:e.state==FALL?-88*Math.min(1,t/27f):
                e.state==HELD?-10:-5*load+4*force+breath*.25f;
        if(e.state==ENTRY)alpha=Math.min(alpha,t*22);
        if(e.hp==0)alpha=Math.min(alpha,Math.max(0,(56-t)*12));
        int save=c.save();
        if(e.state==ENTRY&&!e.boss)c.clipRect(0,0,1280,472+Math.min(240,t*10));
        c.translate(e.x,e.y-e.z);c.scale(e.face*k,k);
        if(e.state==THROWN)c.rotate(-360*t/29f,0,-SPAN[i]*.5f);
        c.rotate(lean);c.translate(-CX[i],-BASE[i]);
        ink.setAlpha(alpha);
        Bitmap b=robots[i];
        if(!e.split&&(alpha<50||e.state==FALL||e.state==THROWN||life==0))c.drawBitmap(b,null,page,ink);
        else{
            shells[i].draw(c,ink);
            if(e.boss&&e.state==WINDUP){
                int x=e.frostHead()?1215:974;
                signal.setColor(e.frostHead()?0x508efbff:0x52ffa6bb);
                c.drawCircle(x,139,83+12*load,signal);
                signal.setStyle(Paint.Style.STROKE);signal.setStrokeWidth(5);
                signal.setColor(e.frostHead()?0xc7c0faff:0xbaffc2cb);
                c.drawCircle(x,139,91+12*load,signal);signal.setStyle(Paint.Style.FILL);
            }
            for(Joint j:joints[i]){
                if(e.split&&"white".equals(j.id)){
                    signal.setColor(0xff202139);signal.setAlpha(alpha);
                    c.drawOval(j.x-55,j.y-21,j.x+55,j.y+15,signal);
                    signal.setColor(0xffff9564);signal.setAlpha(alpha);
                    for(int n=0;n<4;n++)c.drawCircle(j.x-32+n*21,j.y-(clock+n*11)%39,4,signal);
                    continue;
                }
                float a=0,dx=0,dy=0;
                switch(j.id){
                    case "left":dy=-36*moving*RobotRig.clearance(e.walk);a=-step*dy*.22f;dx=step*34;break;
                    case "right":dy=-36*moving*RobotRig.clearance(e.walk+.5f);a=-other*dy*.22f;dx=other*34;break;
                    case "antenna":a=6*breath-5*step-16*force+7*load;break;
                    case "hub":a=e.walk*360;break;
                    case "fist":a=-15*load+10*force+6*step+3*breath;break;
                    case "arm":a=-10*load+breath-6*step;dx=force*(i==Sundae.PALM?390:52);break;
                    case "leaves":a=-2*step-3*load+2*breath+3*force;break;
                    case "white":a=-4*breath+3*other+(e.pattern==FROST||e.duet?-9*load+5*force:0);break;
                    case "pink":a=4*breath+3*step+(e.pattern==FIST?-8*load+6*force:0);break;
                    case "rose":a=7*step+14*load-7*force;break;
                    case "blue":a=7*other-14*load+7*force;break;
                }
                if(dx>16&&"arm".equals(j.id)){
                    int x=i==Sundae.PALM?1187:1217,y=i==Sundae.PALM?363:372;
                    piston.set(x/2,y/2,x/2+9,y/2+23);
                    frame.set(x-10,y,x+dx+12,y+46);c.drawBitmap(b,piston,frame,ink);
                }
                c.save();c.translate(dx,dy);c.rotate(a,j.x,j.y);
                j.piece.draw(c,ink);c.restore();
            }
        }
        c.restoreToCount(save);
    }
    private final Rect piston=new Rect();
    // Original sundae-1215-v7 joint boundaries, baked as path commands once at load.
    private void rig(){
        Path p;
        joints[0]=new Joint[3];
        body[0]=new Path();body[0].addRect(712,-80,1512,812,Path.Direction.CW);
        p=new Path();
        p.moveTo(970,0);
        p.lineTo(1480,0);
        p.lineTo(1480,230);
        p.lineTo(1270,220);
        p.lineTo(1160,160);
        p.lineTo(1115,157);
        p.lineTo(1090,188);
        p.lineTo(1026,184);
        p.lineTo(999,159);
        p.close();body[0].op(p,Path.Op.DIFFERENCE);joints[0][0]=new Joint("antenna",1058,198,p);
        p=new Path();
        p.moveTo(1263,285);
        p.lineTo(1245,377);
        p.lineTo(1229,400);
        p.lineTo(1214,420);
        p.lineTo(1196,447);
        p.lineTo(1194,458);
        p.lineTo(1210,480);
        p.lineTo(1216,557);
        p.lineTo(1480,557);
        p.lineTo(1480,263);
        p.close();body[0].op(p,Path.Op.DIFFERENCE);joints[0][1]=new Joint("fist",1222,412,p);
        p=new Path();
        p.addCircle(1012,570,40,Path.Direction.CW);
        p.close();body[0].op(p,Path.Op.DIFFERENCE);joints[0][2]=new Joint("hub",1012,570,p);
        joints[1]=new Joint[3];
        body[1]=new Path();body[1].addRect(718,-76,1512,803,Path.Direction.CW);
        p=new Path();
        p.moveTo(1263,296);
        p.lineTo(1252,342);
        p.lineTo(1215,369);
        p.lineTo(1197,387);
        p.lineTo(1183,412);
        p.lineTo(1194,444);
        p.lineTo(1500,444);
        p.lineTo(1500,260);
        p.close();body[1].op(p,Path.Op.DIFFERENCE);joints[1][0]=new Joint("arm",1206,391,p);
        p=new Path();
        p.moveTo(790,522);
        p.lineTo(972,522);
        p.lineTo(1004,466);
        p.lineTo(1029,481);
        p.lineTo(1037,516);
        p.lineTo(1011,568);
        p.lineTo(1013,724);
        p.lineTo(790,724);
        p.close();body[1].op(p,Path.Op.DIFFERENCE);joints[1][1]=new Joint("left",1000,508,p);
        p=new Path();
        p.moveTo(1158,458);
        p.lineTo(1103,519);
        p.lineTo(1071,595);
        p.lineTo(1066,724);
        p.lineTo(1390,724);
        p.lineTo(1390,460);
        p.close();body[1].op(p,Path.Op.DIFFERENCE);joints[1][2]=new Joint("right",1171,512,p);
        joints[3]=new Joint[4];
        body[3]=new Path();body[3].addRect(618,-109,1548,826,Path.Direction.CW);
        p=new Path();
        p.moveTo(670,0);
        p.lineTo(1520,0);
        p.lineTo(1520,296);
        p.lineTo(1402,304);
        p.lineTo(1359,317);
        p.lineTo(1278,295);
        p.lineTo(1229,319);
        p.lineTo(1178,318);
        p.lineTo(1136,231);
        p.lineTo(1092,215);
        p.lineTo(1023,226);
        p.lineTo(999,284);
        p.lineTo(944,309);
        p.lineTo(881,347);
        p.lineTo(679,395);
        p.close();body[3].op(p,Path.Op.DIFFERENCE);joints[3][0]=new Joint("leaves",1072,244,p);
        p=new Path();
        p.moveTo(1191,335);
        p.lineTo(1180,403);
        p.lineTo(1171,436);
        p.lineTo(1270,454);
        p.lineTo(1470,454);
        p.lineTo(1470,314);
        p.lineTo(1385,317);
        p.lineTo(1292,314);
        p.lineTo(1214,337);
        p.close();body[3].op(p,Path.Op.DIFFERENCE);joints[3][1]=new Joint("arm",1187,383,p);
        p=new Path();
        p.moveTo(720,545);
        p.lineTo(933,535);
        p.lineTo(1001,500);
        p.lineTo(1039,525);
        p.lineTo(1044,567);
        p.lineTo(1010,586);
        p.lineTo(1015,724);
        p.lineTo(720,724);
        p.close();body[3].op(p,Path.Op.DIFFERENCE);joints[3][2]=new Joint("left",1018,549,p);
        p=new Path();
        p.moveTo(1166,499);
        p.lineTo(1128,527);
        p.lineTo(1130,566);
        p.lineTo(1131,579);
        p.lineTo(1070,613);
        p.lineTo(1066,724);
        p.lineTo(1450,724);
        p.lineTo(1450,494);
        p.close();body[3].op(p,Path.Op.DIFFERENCE);joints[3][3]=new Joint("right",1170,551,p);
        joints[2]=new Joint[6];
        body[2]=new Path();body[2].addRect(513,-102,1662,832,Path.Direction.CW);
        p=new Path();
        p.moveTo(801,0);
        p.lineTo(1110,0);
        p.lineTo(1116,145);
        p.lineTo(1107,202);
        p.lineTo(1068,251);
        p.lineTo(1006,256);
        p.lineTo(961,249);
        p.lineTo(931,219);
        p.lineTo(898,185);
        p.lineTo(808,167);
        p.close();body[2].op(p,Path.Op.DIFFERENCE);joints[2][0]=new Joint("pink",1012,260,p);
        p=new Path();
        p.moveTo(1110,0);
        p.lineTo(1420,0);
        p.lineTo(1420,203);
        p.lineTo(1322,213);
        p.lineTo(1288,260);
        p.lineTo(1252,284);
        p.lineTo(1169,274);
        p.lineTo(1131,247);
        p.lineTo(1117,209);
        p.lineTo(1116,146);
        p.close();body[2].op(p,Path.Op.DIFFERENCE);joints[2][1]=new Joint("white",1220,279,p);
        p=new Path();
        p.moveTo(1463,281);
        p.lineTo(1434,327);
        p.lineTo(1402,335);
        p.lineTo(1378,369);
        p.quadTo(1308,365,1296,413);
        p.lineTo(1294,451);
        p.lineTo(1266,452);
        p.lineTo(1296,476);
        p.lineTo(1360,520);
        p.lineTo(1528,532);
        p.lineTo(1610,532);
        p.lineTo(1610,264);
        p.close();body[2].op(p,Path.Op.DIFFERENCE);joints[2][2]=new Joint("blue",1341,357,p);
        p=new Path();
        p.moveTo(544,321);
        p.lineTo(680,338);
        p.lineTo(700,329);
        p.lineTo(762,348);
        p.lineTo(797,371);
        p.lineTo(846,364);
        p.lineTo(896,394);
        p.lineTo(915,417);
        p.lineTo(919,457);
        p.lineTo(870,501);
        p.lineTo(841,533);
        p.lineTo(798,549);
        p.lineTo(647,553);
        p.lineTo(547,548);
        p.close();body[2].op(p,Path.Op.DIFFERENCE);joints[2][3]=new Joint("rose",812,337,p);
        p=new Path();
        p.moveTo(607,565);
        p.lineTo(796,549);
        p.lineTo(844,536);
        p.lineTo(866,517);
        p.lineTo(879,515);
        p.lineTo(902,477);
        p.lineTo(950,450);
        p.lineTo(1035,470);
        p.lineTo(1043,545);
        p.lineTo(986,566);
        p.lineTo(982,723);
        p.lineTo(603,723);
        p.close();body[2].op(p,Path.Op.DIFFERENCE);joints[2][4]=new Joint("left",950,502,p);
        p=new Path();
        p.moveTo(1184,457);
        p.lineTo(1153,479);
        p.lineTo(1151,526);
        p.lineTo(1114,560);
        p.lineTo(1096,724);
        p.lineTo(1512,724);
        p.lineTo(1512,552);
        p.lineTo(1312,518);
        p.lineTo(1271,476);
        p.close();body[2].op(p,Path.Op.DIFFERENCE);joints[2][5]=new Joint("right",1240,506,p);
    }
}
