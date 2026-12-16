package com.familyforce.essa.tv;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.MotionEvent;
import java.util.Arrays;

import static com.familyforce.essa.tv.EssaActivity.Arena.*;

/** Menu input follows the letterboxed scene. The controls use the whole safe window. */
final class TouchPad {
    static final int DEVICE=Crew.NONE+1;
    static final int NO_HIT=-1, BACK=100, ACCEPT=101;
    static final int STICK=0, PAUSE_BUTTON=11;
    private static final int[] ACTIONS={Fight.DASH,Fight.KICK,Fight.PUNCH,Fight.LEAP,
            Fight.LINK,Fight.BURST,Fight.QUICK,Fight.BLOCK};
    private static final int[] SIDE_ACTIONS={Fight.KICK,Fight.PUNCH,Fight.DASH,Fight.LEAP,
            Fight.QUICK,Fight.BLOCK,Fight.LINK,Fight.BURST};
    private static final String[] LABEL={"","PUNCH","KICK","JUMP","DASH","SPECIAL","GUARD","","","COMBO","LINK"};
    private static final int GOLD=0xffffca51,MINT=0xff7ae6d7,BLUE=0xff8dceff,WHITE=0xfffff5df,INK=0xff10172c;
    private final int[] finger=new int[12];
    private final float[] x=new float[12],y=new float[12];
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Crew.Input pad=new Crew.Input();
    private float step,stickRadius,buttonRadius,pauseRadius;
    private int menuPress=NO_HIT;
    private boolean guardTap;
    float scale=1,left,top;
    private float gameTop;
    private int width,height,safeL,safeT,safeR,safeB;
    private float dpi;
    boolean visible,inlinePause;

    TouchPad(boolean touchscreen){
        visible=touchscreen;
        p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));
        p.setTextAlign(Paint.Align.CENTER);
        clear();
    }

    void clear(){
        menuPress=NO_HIT;Arrays.fill(finger,-1);pad.clear();guardTap=false;
    }

    void layout(int w,int h,float density,int l,int t,int r,int b){
        if(w==width&&h==height&&density==dpi&&l==safeL&&t==safeT&&r==safeR&&b==safeB)return;
        width=w;height=h;dpi=density;safeL=l;safeT=t;safeR=r;safeB=b;
        clear();
        scale=Math.min(w/1280f,h/720f);
        left=(w-1280*scale)/2;top=(h-720*scale)/2;
        // Keep the stick and each bank within thumb reach, including wide cover displays.
        step=Math.min(66*density,Math.min((w-l-r)*.091f,(h-t-b)*.162f));
        boolean side=left-r>=1.45f*step;
        // Use the lower letterbox for the thumbs when unfolded, leaving the HUD intact.
        gameTop=Math.min(top,Math.max(t+step*1.19f,2*top-b-2.55f*step));
        buttonRadius=.456f*step;stickRadius=step*1.09f;
        float edge=w-r-.88f*step,base=h-b-.85f*step;
        int[] controls=side?SIDE_ACTIONS:ACTIONS;
        int columns=side?2:4;
        for(int i=0;i<controls.length;i++){
            int key=controls[i],col=i%columns;
            x[key]=edge-(columns-1-col)*step;
            y[key]=base-(i/columns)*step-(!side&&(col==0||col==3)?.17f*step:0);
        }
        x[STICK]=l+(side?1.34f:1.55f)*step;y[STICK]=base-.58f*step;
        inlinePause=left-r<step*1.2f&&gameTop-t<step*1.15f;
        pauseRadius=inlinePause?37*scale:step*.39f;
        x[PAUSE_BUTTON]=inlinePause?left+550*scale:w-r-.77f*step;
        y[PAUSE_BUTTON]=inlinePause?gameTop+77*scale:t+.72f*step;
    }

    float offsetY(int screen){
        return visible&&(screen==GAME||screen==INTRO||screen==PAUSE||screen==RESULT)?gameTop:top;
    }
    private static int row(float x,float y,int left,int top,int width,int pitch,int count){
        if(x<left-10||x>left+width+18||y<top-4||y>=top+pitch*count-4)return NO_HIT;
        return (int)((y-top+4)/pitch);
    }
    // Hit testing and rendering use the same transform, even when the game has black bars.
    private int menuAt(EssaActivity.Arena a,float sx,float sy){
        if(a.screen==INTRO)return ACCEPT;
        float u=(sx-left)/scale,v=(sy-offsetY(a.screen))/scale;
        if(u<0||v<0||u>=1280||v>=720)return NO_HIT;
        switch(a.screen){
            case HOME:return row(u,v,65,340,302,81,HOME_ROWS.length);
            case GUIDE:return row(u,v,713,166,488,64,GUIDE_ROWS.length);
            case ROSTER:
                if(v<637)return (int)(u/320);
                return u>=1060?ACCEPT:u>=910?BACK:NO_HIT;
            case SELECT:
                if(v>=637&&u>=65&&u<465)return u<257?ACCEPT:BACK;
                return row(u,v,82,230,475,79,DISTRICTS.length);
            case PAUSE:return row(u,v,426,277,420,68,PAUSE_ROWS.length);
            case RESULT:return a.screenAge<24?NO_HIT:row(u,v,77,439,501,74,a.rows().length);
            default:return NO_HIT;
        }
    }
    int menu(EssaActivity.Arena a,MotionEvent e){
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN)menuPress=menuAt(a,e.getX(),e.getY());
        else if(action==MotionEvent.ACTION_UP){
            int target=menuPress;menuPress=NO_HIT;
            if(target!=NO_HIT&&target==menuAt(a,e.getX(),e.getY()))return target;
        }else if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_POINTER_DOWN)menuPress=NO_HIT;
        return NO_HIT;
    }

    float centerX(int key){return x[key];}
    float centerY(int key){return y[key];}
    private float distance2(int key,float px,float py){
        float dx=px-x[key],dy=py-y[key];return dx*dx+dy*dy;
    }
    private int hit(float px,float py){
        if(distance2(PAUSE_BUTTON,px,py)<pauseRadius*pauseRadius*1.45f)return PAUSE_BUTTON;
        if(distance2(STICK,px,py)<stickRadius*stickRadius*1.96f)return STICK;
        int result=NO_HIT;
        float best=.32f*step*step;
        for(int key:ACTIONS){
            float d=distance2(key,px,py);
            if(d<best){best=d;result=key;}
        }
        return result;
    }
    private void steer(float px,float py){
        float dx=px-x[STICK],dy=py-y[STICK],len=(float)Math.hypot(dx,dy);
        float strength=Fight.clamp((len/stickRadius-.12f)/.56f,0,1)/Math.max(1,len);
        pad.x=dx*strength;pad.y=dy*strength;
    }
    // Own controls by pointer ID. Android can reorder the pointer array on every event.
    boolean combat(Fight f,MotionEvent e){
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_CANCEL){clear();f.buffer=0;return false;}
        int index=e.getActionIndex();
        if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_POINTER_DOWN){
            if(action==MotionEvent.ACTION_DOWN)Arrays.fill(finger,-1);
            int key=hit(e.getX(index),e.getY(index));
            if(key==PAUSE_BUTTON)return true;
            if(key!=NO_HIT&&finger[key]<0){
                finger[key]=e.getPointerId(index);
                if(key==Fight.BLOCK)guardTap=true;
                else if(key!=STICK)f.press(key);
            }
        }else if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_UP){
            int id=e.getPointerId(index);
            for(int k=0;k<finger.length;k++)if(finger[k]==id)finger[k]=-1;
        }
        int stick=finger[STICK]<0?-1:e.findPointerIndex(finger[STICK]);
        if(stick>=0)steer(e.getX(stick),e.getY(stick));
        else pad.x=pad.y=0;
        pad.guard=finger[Fight.BLOCK]>=0;
        return false;
    }
    void apply(Fight f){
        pad.apply(f);
        if(guardTap){f.guard=true;guardTap=false;}
    }

    private void circle(Canvas c,float cx,float cy,float radius,int fill,int edge){
        p.setStyle(Paint.Style.FILL);p.setColor(fill);c.drawCircle(cx,cy,radius,p);
        p.setStrokeWidth(step*.023f);p.setStyle(Paint.Style.STROKE);
        p.setColor(edge);c.drawCircle(cx,cy,radius,p);p.setStyle(Paint.Style.FILL);
    }
    void draw(Canvas c,Fight f){
        float sx=x[STICK],sy=y[STICK],sr=stickRadius;
        circle(c,sx,sy,sr,0x75101930,0x93b1c7e0);
        p.setColor(0xa0e2efff);p.setStrokeWidth(step*.035f);
        c.save();
        for(int i=0;i<4;i++){
            c.drawLine(sx-.1f*sr,sy-.75f*sr,sx,sy-.85f*sr,p);
            c.drawLine(sx+.1f*sr,sy-.75f*sr,sx,sy-.85f*sr,p);
            c.rotate(90,sx,sy);
        }
        c.restore();
        circle(c,sx+pad.x*sr*.61f,sy+pad.y*sr*.61f,.38f*sr,
                finger[STICK]<0?0x8ac1d3e8:0xdc79ddcd,WHITE);
        for(int key:ACTIONS){
            boolean pressed=finger[key]>=0;
            int accent=key==Fight.LINK?BLUE:key==Fight.BURST?GOLD:key==Fight.PUNCH?MINT:WHITE;
            boolean ready=key==Fight.LINK?f.linkReady():key==Fight.BURST&&f.power>=f.specialCost();
            circle(c,x[key],y[key],buttonRadius,pressed?accent:0xa30a1329,ready||pressed?accent:0x8fb7c3da);
            p.setTextSize(step*(key==Fight.BURST?.199f:.225f));
            p.setColor(pressed?INK:accent);
            c.drawText(LABEL[key],x[key],y[key]+.355f*p.getTextSize(),p);
            if(ready&&!pressed)c.drawCircle(x[key],y[key]+.238f*step,step*.04f,p);
        }
        float px=x[PAUSE_BUTTON],py=y[PAUSE_BUTTON],r=pauseRadius;
        circle(c,px,py,r,0xc30c142a,0xb9b7c3da);p.setColor(WHITE);
        c.drawRect(px-.33f*r,py-.38f*r,px-.1f*r,py+.38f*r,p);
        c.drawRect(px+.1f*r,py-.38f*r,px+.33f*r,py+.38f*r,p);
    }
}
