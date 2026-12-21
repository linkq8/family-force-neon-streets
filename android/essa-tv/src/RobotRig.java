package com.familyforce.essa.tv;

import android.graphics.*;
import static java.lang.Math.*;
import static com.familyforce.essa.tv.Fight.*;

/** Joint coordinates are measured on the selected guard pages. The four
 * district lineups use an origin at (550,180). The market uses the sampled page. */
final class RobotRig {
    static final class Joint {
        final Bitmap tile;
        final float x,y;
        Joint(Bitmap page,Path window,float sourceX,float sourceY){
            RectF r=new RectF();window.computeBounds(r,true);
            x=(float)floor(r.left)-1;y=(float)floor(r.top)-1;
            int w=(int)ceil(r.right-x)+1,h=(int)ceil(r.bottom-y)+1;
            tile=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
            Canvas target=new Canvas(tile);
            target.translate(-x,-y);
            Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
            BitmapShader texture=new BitmapShader(page,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
            Matrix offset=new Matrix();offset.setTranslate(-sourceX,-sourceY);texture.setLocalMatrix(offset);
            pen.setShader(texture);target.drawPath(window,pen);tile.prepareToDraw();
        }
        void draw(Canvas c,Paint p){c.drawBitmap(tile,x,y,p);}
        void move(Canvas c,Paint p,float px,float py,float angle,float dx,float dy){
            c.save();c.translate(dx,dy);c.rotate(angle,px,py);draw(c,p);c.restore();
        }
    }
    static Path mask(float... xy){
        Path path=new Path();path.moveTo(xy[0],xy[1]);
        for(int i=2;i<xy.length;i+=2)path.lineTo(xy[i],xy[i+1]);
        path.close();return path;
    }
    static Path region(float l,float t,float r,float b){
        Path path=new Path();path.addRect(l,t,r,b,Path.Direction.CW);return path;
    }
    // Anatomical near and far legs keep their identities. The boot travels
    // backwards while planted, then advances through a low passing arc.
    static float travel(float cycle){
        float u=cycle-(float)floor(cycle);
        return u<.6f?1-u*(2/.6f):2*MarketMotion.ease((u-.6f)/.4f)-1;
    }
    static float clearance(float cycle){
        float u=cycle-(float)floor(cycle);
        return u<.6f?0:(float)sin(PI*(u-.6f)/.4);
    }
    // Body centre, hip seam, rear and front boots, shoulder joints, eye, portrait size.
    private static final int[][] PINS={
        {305,229,266,347,274,190,342,198,326,159,98},
        {519,213,464,554,466,181,556,164,533,112,96},
        {747,224,697,804,674,150,817,158,764,103,111},
        {294,236,248,323,249,170,340,182,301,160,94},
        {531,227,487,573,491,164,573,175,554,161,94},
        {795,229,742,839,727,159,846,177,820,142,107},
        {323,211,286,360,285,163,372,163,336,131,97},
        {536,208,491,557,496,168,567,178,548,133,101},
        {766,205,716,795,707,160,810,170,777,118,105},
        {286,217,226,329,238,170,327,178,313,134,117},
        {530,219,472,580,494,161,574,164,551,126,109},
        {786,233,725,829,717,151,855,159,821,124,115},
        {146,214,122,173,112,165,186,170,158,140,85},
        {135,232,108,157,103,180,171,181,135,139,105},
        {133,202,105,167,104,154,173,145,136,115,92}
    };
    private final int id,cx,hip,nearX,farX,lx,ly,rx,ry,eyeX,eyeY;
    private final float size,ground;
    private final Joint head,body,hand,guard,near,far;
    private final Bitmap portrait;
    private final Paint ink=new Paint(Paint.FILTER_BITMAP_FLAG|Paint.ANTI_ALIAS_FLAG);
    private final Paint metal=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path chassis=new Path();
    private Joint part(Bitmap src,Path path,int dx,int dy){
        if(!path.op(chassis,Path.Op.INTERSECT)||path.isEmpty())throw new IllegalArgumentException("missing joint "+id);
        chassis.op(path,Path.Op.DIFFERENCE);
        return new Joint(src,path,dx,dy);
    }
    RobotRig(int id,Bitmap src,Rect range){
        this.id=id;
        int dx=id<12?550:0,dy=id<12?180:0;
        int[] p=PINS[id];
        cx=p[0];hip=p[1];nearX=p[2];farX=p[3];lx=p[4];ly=p[5];rx=p[6];ry=p[7];eyeX=p[8];eyeY=p[9];
        int side=p[10];
        portrait=Bitmap.createBitmap(src,dx+eyeX-side/2,dy+eyeY-side/2,side,side);
        int l=range.left-dx,r=range.right-dx,t=range.top-dy,b=range.bottom-dy;
        ground=b-3;size=b-t-6;
        chassis.addRect(l,t,r,b,Path.Direction.CW);
        Path a,f,h;
        // Follow the actual bracer, shoulder and helmet edges rather than
        // dividing the image at a fixed percentage of the sprite height.
        switch(id){
        case 0:
            a=mask(l,178,268,174,287,179,292,196,280,205,291,222,274,241,l,234);
            f=mask(339,185,r,182,r,236,349,238,331,220);
            h=mask(l,t,r,t,r,183,333,192,296,182,278,172,l,169);break;
        case 1:
            a=mask(l,173,467,170,497,193,504,213,493,229,473,221,l,217);
            f=mask(554,151,584,146,r,144,r,218,565,222,541,208,546,182);
            h=mask(503,t,r,t,r,130,552,144,521,142,502,126);break;
        case 2:
            a=mask(l,148,683,149,716,181,709,224,683,250,l,256);
            f=mask(817,170,r,152,r,257,825,244,806,218,810,197);
            h=mask(701,t,r,t,r,91,799,94,786,129,737,130,722,91,694,90);break;
        case 3:
            a=mask(l,160,229,152,254,145,275,154,275,185,289,211,288,242,276,255,248,258,227,244,l,235);
            f=mask(333,169,r,168,r,259,354,255,324,231,316,203);
            h=mask(246,t,r,t,r,176,338,170,324,188,283,183,277,151,253,143);break;
        case 4:
            a=mask(l,162,475,138,505,140,519,159,509,178,524,208,511,234,490,249,455,236,l,221);
            f=mask(577,162,r,162,r,252,595,245,565,229,562,202);
            h=mask(480,t,r,t,r,146,584,152,571,185,533,181,517,142,486,134);break;
        case 5:
            a=mask(l,132,718,136,749,143,765,166,743,196,785,209,778,249,738,264,l,259);
            f=mask(850,158,r,158,r,248,865,250,837,232,830,203);
            h=mask(759,t,r,t,r,157,847,164,827,183,794,179,772,157,771,114);break;
        case 6:
            a=mask(l,148,283,140,312,161,304,179,318,198,304,218,265,226,l,222);
            f=mask(357,170,389,138,r,141,r,262,377,251,358,230);
            h=mask(275,t,r,t,r,129,347,160,322,155,315,134,278,126);break;
        case 7:
            a=mask(l,159,483,164,505,176,529,189,533,211,502,224,l,222);
            f=mask(566,171,r,167,r,223,581,220,558,207);
            h=mask(l,t,r,t,r,156,549,171,523,159,496,140,l,130);break;
        case 8:
            a=mask(660,165,703,165,730,182,750,188,742,214,704,226,680,210);
            f=mask(812,158,r,146,r,227,821,221,797,209);
            h=mask(701,t,r,t,r,126,819,123,798,144,759,143,739,119,702,107);break;
        case 9:
            a=mask(l,151,225,145,259,159,279,184,246,202,250,256,217,284,l,302);
            f=mask(335,164,r,151,r,234,350,232,318,214);
            h=mask(l,t,r,t,r,158,332,174,300,170,272,148,l,150);break;
        case 10:
            a=mask(445,171,485,139,525,157,510,183,535,202,516,232,477,220);
            f=mask(572,168,r,154,r,224,582,222,557,206);
            h=mask(508,47,r,t,r,138,585,163,548,159,516,132,536,109);break;
        case 11:
            a=mask(l,161,706,171,745,160,774,190,782,227,753,257,695,255,l,239);
            f=mask(856,163,r,148,r,254,874,249,843,225);
            h=mask(752,t,855,t,870,114,842,150,806,151,789,113,762,103);break;
        case 12:
            a=mask(84,194,113,152,129,159,118,194,121,228,86,235);
            f=mask(181,159,r,160,r,234,185,234,181,213);
            h=mask(115,113,r,112,r,149,165,173,136,159,121,142);break;
        case 13:
            a=mask(l,203,99,168,115,177,102,211,103,242,l,249);
            f=mask(166,173,r,170,r,245,175,243,162,196);
            h=mask(80,t,r,t,r,161,161,174,94,164);break;
        default:
            a=mask(l,128,82,124,102,137,111,177,94,208,l,212);
            f=mask(154,135,180,116,r,119,r,238,172,239,151,222);
            h=mask(96,t,r,t,r,118,153,127,139,137,112,130,102,111);
        }
        hand=part(src,a,dx,dy);guard=part(src,f,dx,dy);head=part(src,h,dx,dy);
        // Keep the trailing fins and sprung shield behind the knee.
        int[] seams={305,513,745,284,531,792,323,530,756,283,528,782,146,133,129};
        int split=seams[id];
        Path rearBoot=region(l,hip,split,b);
        if(id==8)rearBoot=mask(711,hip,split,hip,split,b,679,b,684,248);
        near=part(src,rearBoot,dx,dy);
        far=part(src,region(split,hip,r,b),dx,dy);
        body=new Joint(src,chassis,dx,dy);
        metal.setStrokeCap(Paint.Cap.ROUND);
    }
    void badge(Canvas c,RectF box,Paint p){c.drawBitmap(portrait,null,box,p);}
    private void link(Canvas c,float x,float y,float x1,float y1,float r){
        metal.setStrokeWidth(r);metal.setColor(0xff0a1021);metal.setAlpha(ink.getAlpha());c.drawLine(x,y,x1,y1,metal);
        metal.setStrokeWidth(r*.63f);metal.setColor(0xff22233a);metal.setAlpha(ink.getAlpha());c.drawLine(x,y,x1,y1,metal);
        metal.setStrokeWidth(r*.16f);metal.setColor(0xff373f56);metal.setAlpha(ink.getAlpha());c.drawLine(x,y,x1,y1,metal);
    }
    // Depth in the painted stance puts the far boot a few source pixels higher.
    // Align its sole to the near sole for the support portion of the gait.
    private static final int[] SOLE={0,0,0,3,2,1,0,1,1,4,4,3,0,0,0};
    private void leg(Canvas c,Joint limb,int sign,float u,float stride,float weight,float bend,float offset,float brace){
        float boot=sign<0?nearX:farX;
        float lift=clearance(u)*weight;
        float centre=boot+(cx+sign*(id%3==2?34:24)-boot)*weight;
        float x=centre+travel(u)*stride*weight+sign*brace;
        float y=hip+16-lift*(id%3==2?15:18)+(sign>0?SOLE[id]:0);
        if(id==0){x=boot+travel(u)*weight*10;y=hip+16-lift*4;}
        float knee=cx+sign*(id%3==2?30:19)+offset;
        float width=min(44,(ground-hip)*.64f);
        link(c,knee,hip-9+bend,x,y-1,width);
        // Pin cap and sleeve sit under the boot armour even at full extension.
        metal.setColor(0xff0b101d);metal.setAlpha(ink.getAlpha());
        c.drawCircle(x,y-5,width*.47f,metal);
        metal.setColor(id==5?0xff17415a:id==2?0xff5a3428:0xff232636);
        metal.setAlpha(ink.getAlpha());c.drawCircle(x,y-5,width*.35f,metal);
        metal.setColor(0xff12172c);metal.setAlpha(ink.getAlpha());
        c.drawCircle(x,y-5,width*.23f,metal);
        metal.setColor(0xff6f7488);metal.setAlpha(ink.getAlpha());
        c.drawCircle(x-1,y-6,width*.11f,metal);
        float toe=lift*travel(u)*10;
        limb.move(c,ink,boot,hip+17,toe,x-boot,y-hip-16);
    }
    private void lamp(Canvas c,float x,float y,float r,int rgb,float amplitude){
        metal.setColor(0xff000000|rgb);
        metal.setAlpha((int)(ink.getAlpha()*.28f*amplitude));c.drawCircle(x,y,r*1.9f,metal);
        metal.setAlpha((int)(ink.getAlpha()*.83f*amplitude));c.drawCircle(x,y,r,metal);
        metal.setColor(Color.WHITE);metal.setAlpha((int)(ink.getAlpha()*amplitude));c.drawCircle(x-1,y-1,r*.45f,metal);
    }
    void draw(Canvas c,Enemy e,int clock,float height,int alpha,float charge){
        float k=height/size;
        float gait=e.state==READY&&e.moving&&e.ice==0?1:0;
        float u=e.walk, lift=clearance(u)+clearance(u+.5f);
        int a=e.age;
        float wind=e.state==WINDUP?MarketMotion.ease(a/(float)max(1,e.wind)):
            e.state==STRIKE?1-MarketMotion.ease(a/5f):0;
        float shock=e.state==RECOIL?1-MarketMotion.ease(a/(e.boss?10f:15f)):0;
        float down=e.state==FALL?MarketMotion.ease(a/11f):0;
        float reload=e.state==STRIKE?1-MarketMotion.ease((a-17)/6f):0;
        float idle=e.ice==0?(float)sin(clock*.087+id*2.27):0;
        float sway=travel(u)*gait;
        float bend=2+gait*(4-7*lift)+wind*13+6*charge+shock*5+reload*5+idle;
        float shift=-8*wind-10*shock+reload*4+3*sway;
        float brace=6*wind+4*reload;
        float turn=5*gait+4*wind-12*shock+7*charge;
        float stride=min((e.boss?188:e.type==1?145:163)*.3f/k,(ground-hip)*.54f);
        float drive=wind*23+charge*8+shock*11;
        float mass=e.boss?.70f:1;
        float l=mass*(sway*20+idle*3+drive);
        float r=mass*(-sway*18-idle*3-drive);
        if(id==6||id==14)r*=.28f;
        if(id==9||id==5)l*=.44f;
        if(id==2||id==11){l*=.64f;r*=.64f;}
        int save=c.save();c.translate(e.x,e.y-e.z);c.scale(e.face*k,k);
        if(e.state==THROWN)c.rotate(-360*a/29f,0,-size*.5f);
        if(e.state==HELD)c.rotate(-12,0,-size*.5f);
        if(down>0){c.translate(-17*down,-22*(float)sin(down*PI));c.rotate(-43*down,0,-size*.4f);}
        c.translate(-cx,-ground);
        ink.setAlpha(alpha);
        link(c,cx-16+shift,hip-9+bend,cx+16+shift,hip-9+bend,min(46,(ground-hip)*.85f));
        leg(c,far,1,u+.5f,stride,gait,bend,shift,brace);
        leg(c,near,-1,u,stride,gait,bend,shift,brace);
        c.translate(shift,bend);c.rotate(turn,cx,hip);
        float aX=3*idle-6*wind,bX=3*wind-idle;
        link(c,lx+2,ly+4,lx+12,ly+21,27);link(c,rx-7,ry+6,rx-3,ry+13,23);
        link(c,eyeX-3,eyeY+19,eyeX-7,eyeY+39,31);
        body.draw(c,ink);
        c.save();c.translate(bX,-6*wind+2*idle);c.rotate(r,rx,ry);guard.draw(c,ink);
        if(id==5||id==7){
            float x=id==5?884:590,y=id==5?209:194;
            if(id==5){
                c.save();c.rotate(clock*7%360,x,y);
                for(int j=0;j<4;j++){c.rotate(90,x,y);lamp(c,x+13,y,2,0x70efff,.8f);}
                c.restore();
            }else lamp(c,x,y,8,0x39e7ff,.44f+.28f*idle+.26f*wind);
        }
        c.restore();
        c.save();c.translate(-2*shock,-2*idle-wind+shock*3);
        c.rotate(-turn*.76f+idle*2-8*shock+4*wind,eyeX,eyeY+25);
        head.draw(c,ink);
        if(id==3)lamp(c,293,118,8,0xff960d,.5f+.47f*(float)cos(clock*.21));
        if(id==5)lamp(c,821,143,15,0xffbd44,.31f+.14f*idle+.47f*wind);
        if(id==10)lamp(c,560,131,4,0xffed4d,.26f+charge*.7f);
        c.restore();
        c.save();c.translate(aX,-5*wind+idle);c.rotate(l,lx,ly);hand.draw(c,ink);
        if(id==2){
            c.save();c.scale(.84f,1,663,204);c.rotate((u*720+clock*.46f)%360,663,204);
            for(int j=0;j<5;j++){c.rotate(72,663,204);lamp(c,663,179,3,0xfdb734,.84f);}c.restore();
        }
        c.restore();
        if(id==1)lamp(c,477,wind>.32f?108:gait==1?147:128,6,wind>.32f?0xff2315:gait==1?0x26ff92:0xffbb17,.94f);
        if(id==13)lamp(c,135,211,16,0xffbb50,.35f+.17f*idle);
        c.restoreToCount(save);
    }
}
