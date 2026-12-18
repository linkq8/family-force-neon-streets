package com.familyforce.essa.tv;

import android.graphics.*;

/** Bend only trailing hair, cape and hems on the original page. The face,
 * torso, weapon hand and planted boots keep the coordinates of their key. */
final class Drape {
    private static final int C=48,R=18;
    private final float[] mesh=new float[(C+1)*(R+1)*2];
    void pose(Canvas c,Bitmap bitmap,Rect src,RectF dst,Paint paint,Hero hero,
              float h,int clock,int trail,float impulse){
        float sx=dst.width()/src.width(),sy=dst.height()/src.height();
        float x0=dst.left-src.left*sx,y0=dst.top-src.top*sy;
        float dw=bitmap.getWidth()*sx/C,dh=bitmap.getHeight()*sy/R;
        float strength=h*(.012f+.028f*impulse);
        int n=0;
        for(int row=0;row<=R;row++){
            float y=y0+row*dh,v=-y/h;
            float ripple=(float)Math.sin(clock*.158+v*9);
            for(int i=0;i<=C;i++){
                float x=x0+i*dw,u=trail*x/h;
                float tail=Fight.clamp((u-.18f)*4.3f,0,1);
                float skirt=hero==Hero.SHAIKHA?Fight.clamp((Math.abs(u)-.11f)*5,0,1)
                        *Fight.clamp(1-Math.abs(v-.26f)*6,0,1):0;
                float cloth=tail*Fight.clamp(1-Math.abs(v-.52f)*2.75f,0,1);
                float hair=hero==Hero.SHAIKHA?tail*Fight.clamp(1-Math.abs(v-.79f)*6.8f,0,1):0;
                float border=Fight.clamp(Math.min(x-dst.left,dst.right-x)/(2*dw),0,1);
                float w=Math.max(skirt,Math.max(hair,cloth))*strength*border;
                mesh[n++]=x+trail*w*(.46f*ripple+.49f*impulse);
                mesh[n++]=y+w*ripple;
            }
        }
        int s=c.save();c.clipRect(dst);c.drawBitmapMesh(bitmap,C,R,mesh,0,null,0,paint);c.restoreToCount(s);
    }
}
