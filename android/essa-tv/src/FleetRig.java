package com.familyforce.essa.tv;

import android.graphics.*;
import static com.familyforce.essa.tv.RobotRig.*;
import static java.lang.Math.*;

/** Articulated pieces cut only in render memory, at the original sheet scale. */
final class FleetRig {
    final int shape;
    final Joint shell,a,b,mechanism;
    private final Paint metal=new Paint(Paint.ANTI_ALIAS_FLAG);
    FleetRig(Bitmap source,int[] window,int type){
        shape=type;
        Path whole=region(window[0],window[1],window[0]+window[2],window[1]+window[3]);
        Path one,two=null;
        switch(shape){
            case 0: // Roller: the two forearms close before charging.
                one=mask(79,285,184,289,222,321,184,379,159,460,79,460);
                two=mask(430,254,479,242,550,284,550,453,405,454,419,357,450,329);break;
            case 1: // Rider and hinged rocket rack.
                one=mask(965,171,1216,171,1216,333,1057,341,998,355,989,277);
                two=mask(777,171,970,171,944,275,890,307,756,291);break;
            case 2: // Tow boom and grappling hook.
                one=mask(328,759,554,759,554,868,476,853,425,836,385,876,347,880,324,844);
                two=region(481,855,550,924);break;
            case 3:
                one=mask(638,736,791,749,842,792,790,862,658,855);
                two=mask(939,729,1117,740,1140,859,960,859,919,810);break;
            default:throw new IllegalArgumentException("convoy "+shape);
        }
        a=split(source,whole,one);b=split(source,whole,two);
        Path third;
        switch(shape){
            case 0:third=mask(211,125,400,97,409,188,344,260,273,289,229,242);break;
            case 1:third=mask(758,295,904,299,927,324,888,361,810,345);break;
            case 2:third=mask(176,863,299,857,289,955,192,955);break;
            case 3:third=mask(813,670,943,663,957,731,914,789,840,762);break;
            default:throw new IllegalArgumentException("convoy "+shape);
        }
        mechanism=split(source,whole,third);
        shell=new Joint(source,whole,0,0);
    }
    private static Joint split(Bitmap page,Path base,Path part){
        part.op(base,Path.Op.INTERSECT);base.op(part,Path.Op.DIFFERENCE);
        return new Joint(page,part,0,0);
    }
    private void bearing(Canvas c,Paint p,float x,float y,float r,int color,float power){
        metal.setColor(color);metal.setAlpha((int)(p.getAlpha()*power*.42f));
        c.drawCircle(x,y,r,metal);
        metal.setColor(0xfffff9d7);metal.setAlpha((int)(p.getAlpha()*power*.93f));
        c.drawCircle(x,y,r*.42f,metal);
    }
    private void reactor(Canvas c,Paint p,float x,float y,float r,float charge,int t){
        c.save();c.translate(x,y);c.rotate(t*2.5f%360);
        metal.setStrokeWidth(r*.12f);metal.setStyle(Paint.Style.STROKE);metal.setColor(0xffffc569);
        metal.setAlpha((int)(p.getAlpha()*(.55f+.4f*charge)));
        for(int i=0;i<4;i++)c.drawArc(-r,-r,r,r,90*i,37+charge*24,false,metal);
        metal.setStyle(Paint.Style.FILL);
        bearing(c,p,0,0,.78f*r,0xffff5430,.48f+charge*.39f+.12f*(float)cos(t*.14));
        c.restore();
    }
    void draw(Canvas c,Paint p,Gulf g,Gulf.Bot enemy){
        float swing=(float)sin(enemy.age*.127+enemy.id);
        float ready=enemy.tell>0?MarketMotion.ease((50-enemy.tell)/42f):0;
        int dt=g.tick-enemy.shotTick;
        float kick=enemy.shotTick>0&&dt>=0&&dt<14&&dt<=enemy.age?MarketMotion.pulse(dt,0,3,14):0;
        float hit=min(1,enemy.hit*.2f);
        // Secondary action follows the engine or the pilot, with a different
        // pivot from the independent firing assembly. All time is in sim ticks.
        int t=enemy.age;
        float pump=(float)sin(t*.22+enemy.id);
        shell.draw(c,p);
        switch(shape){
            case 0:mechanism.move(c,p,288,240,-5*swing+11*ready-8*hit,0,4+7*ready);break;
            case 1:mechanism.move(c,p,907,315,4*pump+7*ready,1,3);break;
            case 2:mechanism.move(c,p,225,937,5*swing-7*ready,0,3+6*ready);break;
            case 3:mechanism.move(c,p,886,765,4*swing+6*ready,3*kick,4);break;
            default:throw new IllegalArgumentException("convoy "+shape);
        }
        switch(shape){
            case 0:
                a.move(c,p,186,320,14*swing+28*ready,0,-9*ready);
                b.move(c,p,464,315,-12*swing-16*ready,0,6*swing);break;
            case 1:
                a.move(c,p,1018,324,-6-5*swing-13*ready,15*kick,6);
                b.move(c,p,900,287,-4*swing+8*hit,0,4+9*ready);break;
            case 2:
                float tilt=-4+7*swing-12*ready;
                c.save();c.rotate(tilt,359,846);a.draw(c,p);
                metal.setColor(0xff283442);metal.setAlpha(p.getAlpha());metal.setStrokeWidth(5);
                c.drawLine(509,826,509,880+22*ready,metal);
                b.move(c,p,509,855,18*swing,0,22*ready);c.restore();break;
            case 3:
                reactor(c,p,863,847,28,ready,t);
                a.move(c,p,794,799,4*swing-8*ready,2+19*kick,1);
                b.move(c,p,1074,810,-4*swing-6*ready,2+14*kick,-2);break;
            default:throw new IllegalArgumentException("convoy "+shape);
        }
    }
}
