package com.familyforce.essa.tv;

import android.graphics.*;
import android.content.res.AssetManager;
import java.io.*;
import static java.lang.Math.*;
import static com.familyforce.essa.tv.Fight.*;
import static com.familyforce.essa.tv.MarketMotion.*;

/** Each machine keeps one facing, a jointed neutral, a loaded stance,
 * a piston-driven impact and a dedicated floor-contact drawing. */
final class EnemyCast {
    private static final class Machine {
        RobotRig rig;
        Bitmap loaded,impact,knockdown;
        int id;
        // Horizontal base centre, measured from the left edge of each loaded / impact pose.
        static final int[] HEEL={85,101,127,108,98,129,83,84,137,113,93,110};
        static final int[] DRIVE={93,107,115,94,100,106,93,93,132,125,124,137};
        static final int[] LEVEL={88,97,112,85,61,99,96,88,97,107,135,115};
        static final float[] CROUCH={.87f,.90f,.88f,.88f,.89f,.9f,.84f,.87f,.83f,.86f,.83f,.88f};
        final Rect section=new Rect();
        final RectF target=new RectF();
        final Paint ink=new Paint(Paint.FILTER_BITMAP_FLAG|Paint.ANTI_ALIAS_FLAG);
        void draw(Canvas c,Enemy e,int clock,float height,int alpha,float charge){
            int t=e.age;
            boolean wind=e.state==WINDUP,hit=e.state==STRIKE,fall=e.state==FALL;
            float q=wind?ease(t/(float)max(1,e.wind)):0;
            if(fall)alpha=min(alpha,max(0,(56-t)*12));
            if(!(wind&&q>=.35f||hit&&t<17||fall&&t>=10)){
                rig.draw(c,e,clock,height,alpha,e.state==READY?charge:0);return;
            }
            int save=c.save();c.translate(e.x,e.y-e.z);c.scale(e.face,1);
            ink.setAlpha(alpha);
            if(fall){
                float bounce=pulse(t,11,14,22);
                // The back takes the load at frame 11. Boots settle a beat later.
                float k=height*1.15f/knockdown.getWidth();
                c.translate(-height*.136f,-height*(.055f*bounce+(t==10?.04f:0)));
                c.rotate(-bounce*5-3*max(0,12-t));
                c.scale(k,k);c.drawBitmap(knockdown,-knockdown.getWidth()*.45f,3-knockdown.getHeight(),ink);
            }else if(wind||t<5||t>=14){
                float tension=wind?q:t<5?1-ease(t/5f):1-ease((t-14)/3f);
                float k=height*(CROUCH[id]+.071f*(1-tension))/(loaded.getHeight()-6);
                c.translate((hit&&t<5?12:0)-9*tension,0);c.scale(k,k);
                c.drawBitmap(loaded,-HEEL[id],3-loaded.getHeight(),ink);
            }else{
                float force=pulse(t,4,8,14);
                float k=height*(.93f-.024f*force)/(impact.getHeight()-6);
                int w=impact.getWidth(),h=impact.getHeight(),y=LEVEL[id];
                int seam=(int)(w*.82f),edge=(int)((1-force)*w*.108f);
                // Slide the end of the gauntlet inside its sleeve. Never move the feet
                // or advance the simulation; maximum extension is the damage tick.
                c.scale(k,k);c.translate(-DRIVE[id],3-h);
                int band=min(h/4,w/5);
                if(edge>0){
                    c.save();c.clipOutRect(seam-edge,y-band,w,y+band);
                    c.drawBitmap(impact,0,0,ink);c.restore();
                    section.set(seam,y-band,w,y+band);
                    target.set(seam-edge,y-band,w-edge,y+band);c.drawBitmap(impact,section,target,ink);
                }else c.drawBitmap(impact,0,0,ink);
            }
            c.restoreToCount(save);
        }
    }
    private final Machine[][] all=new Machine[District.ALL.length][];
    private static int group(District d){return d==District.TRANSIT?0:d==District.HARBOR?3:d==District.PALACE?6:9;}
    EnemyCast(AssetManager assets)throws IOException{
        try(BufferedReader in=new BufferedReader(new InputStreamReader(assets.open("Action/windows.txt")))){
            for(String line;(line=in.readLine())!=null;){
                String[] x=line.split(" ");
                District d=District.valueOf(x[0]);int row=d.ordinal();
                if(all[row]==null)all[row]=new Machine[]{new Machine(),new Machine(),new Machine()};
                try(InputStream stream=assets.open(x[2])){
                    Bitmap sheet=BitmapFactory.decodeStream(stream);
                    if(sheet==null||sheet.getWidth()!=2172||sheet.getHeight()!=724||!sheet.hasAlpha())
                        throw new IOException("Bad sheet "+x[2]);
                    for(int i=0;i<3;i++){
                        int off=3+4*i;
                        Rect box=new Rect(Integer.parseInt(x[off]),Integer.parseInt(x[off+1]),Integer.parseInt(x[off+2]),Integer.parseInt(x[off+3]));
                        Machine m=all[row][i];m.id=group(d)+i;
                        if(x[1].equals("guard"))m.rig=new RobotRig(m.id,sheet,box);
                        else{
                            Bitmap tile=Bitmap.createBitmap(sheet,box.left,box.top,box.width(),box.height());
                            tile.prepareToDraw();
                            switch(x[1]){
                                case "wind":m.loaded=tile;break;
                                case "hit":m.impact=tile;break;
                                case "fall":m.knockdown=tile;break;
                                default:throw new IOException(x[1]);
                            }
                        }
                    }
                    sheet.recycle();
                }
            }
        }
        for(District d:District.ALL)if(d.legacyRank()>0)for(Machine m:all[d.ordinal()])
            if(m.rig==null||m.loaded==null||m.impact==null||m.knockdown==null)throw new IOException("Incomplete "+d);
    }
    void badge(Canvas c,District d,int type,RectF box,Paint p){all[d.ordinal()][type].rig.badge(c,box,p);}
    void draw(Canvas c,District d,Enemy e,int clock,int alpha,float charge){
        all[d.ordinal()][e.type].draw(c,e,clock,d.heights[e.type]*.91f,alpha,charge);
    }
}
