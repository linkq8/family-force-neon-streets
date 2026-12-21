package com.familyforce.essa.tv;

import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.MotionEvent;
import java.util.Arrays;

import static com.familyforce.essa.tv.EssaActivity.Arena.*;

/** Menu input follows the letterboxed scene. The controls use the whole safe window. */
final class TouchPad {
    static final int DEVICE=Crew.NONE+1;
    static final int NO_HIT=-1, BACK=100, ACCEPT=101, LEVEL=102;
    static final int STICK=0, PAUSE_BUTTON=11;
    // Coordinates in the approved 2172 x 724 control sheet and the 1280 x 720 reference viewport.
    private static final int[] ACTIONS={Fight.DASH,Fight.KICK,Fight.PUNCH,Fight.LEAP,
            Fight.LINK,Fight.BURST,Fight.BLOCK};
    private static final int[][] FACES={
        {1553,138,232,236,145,550,190,190},{388,138,232,236,1171,515,117,117},
        {398,390,424,202,1022,619,177,83},{621,138,232,236,1192,637,95,95},
        {1087,138,232,236,920,520,89,89},{874,390,424,202,1134,390,177,80},
        {854,138,232,236,1039,504,95,95},null,null,null,
        {1351,390,424,202,933,403,168,77},{1320,138,232,236,0,0,0,0}};
    private final Rect src=new Rect();
    private final RectF dst=new RectF();
    private final Paint texture=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final float[] rx=new float[12],ry=new float[12];
    private SharedPreferences prefs;
    private float size,alpha,homeX,homeY,grabX,grabY;
    private int drag=NO_HIT;
    private boolean floating;
    boolean editing,vibrate;
    Bitmap skin;
    String profile;
    void bind(SharedPreferences settings){prefs=settings;}
    private static final int GOLD=0xffffca51,MINT=0xff7ae6d7,BLUE=0xff8dceff,WHITE=0xfffff5df,INK=0xff10172c;
    private final int[] finger=new int[12];
    private final float[] x=new float[12],y=new float[12];
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Crew.Input pad=new Crew.Input();
    private float step,stickRadius,pauseRadius;
    private int menuPress=NO_HIT;
    private boolean guardTap;
    float scale=1,left,top;
    private float gameTop;
    private int width,height,safeL,safeT,safeR,safeB;
    private float dpi;
    boolean visible,inlinePause;
    private int wheel=-1,trigger=-1;
    private float startY,anchor,target,triggerY;
    private boolean fired,hop,flick;
    private float startX,roadX;
    boolean drive(Gulf.Driver car,MotionEvent event){
        int action=event.getActionMasked(),index=event.getActionIndex();
        if(action==MotionEvent.ACTION_CANCEL){clear();car.clear();return false;}
        if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_POINTER_DOWN){
            float sx=event.getX(index),sy=event.getY(index);
            if(distance2(PAUSE_BUTTON,sx,sy)<pauseRadius*pauseRadius*1.45f)return true;
            if(sx<left+458*scale){
                if(wheel<0){wheel=event.getPointerId(index);startX=sx;roadX=0;startY=sy;anchor=target=car.y;}
            }else if(trigger<0){
                trigger=event.getPointerId(index);triggerY=sy;fired=true;flick=false;
            }
        }
        for(int i=0;i<event.getPointerCount();i++){
            int id=event.getPointerId(i);float y=event.getY(i);
            if(id==wheel){
                target=anchor+1.53f*(y-startY)/scale;
                float dx=(event.getX(i)-startX)/scale;
                roadX=Math.copySign(Fight.clamp((Math.abs(dx)-18)/72,0,1),dx);
            }
            if(id==trigger){
                if(y>triggerY+12*scale){triggerY=y;flick=false;}
                if(!flick&&triggerY-y>49*scale){hop=flick=true;triggerY=y;}
            }
        }
        if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_UP){
            int id=event.getPointerId(index);
            if(id==wheel)wheel=-1;
            if(id==trigger)trigger=-1;
        }
        return false;
    }
    void applyRoad(Gulf.Driver p){
        p.stick=0;p.throttle=wheel>=0?roadX:0;p.drag=wheel>=0;p.target=target;
        p.fire=trigger>=0;p.tap|=fired;p.jumpRequest|=hop;fired=hop=false;
    }

    TouchPad(boolean touchscreen){
        visible=touchscreen;
        p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));
        p.setTextAlign(Paint.Align.CENTER);
        clear();
    }

    void clear(){
        x[0]=homeX;y[0]=homeY;drag=NO_HIT;
        wheel=trigger=-1;fired=hop=flick=false;menuPress=NO_HIT;Arrays.fill(finger,-1);pad.clear();guardTap=false;
    }

    void layout(int w,int h,float density,int l,int t,int r,int b){
        if(w==width&&h==height&&density==dpi&&l==safeL&&t==safeT&&r==safeR&&b==safeB)return;
        width=w;height=h;dpi=density;safeL=l;safeT=t;safeR=r;safeB=b;
        clear();
        scale=Math.min(w/1280f,h/720f);
        left=(w-1280*scale)/2;top=(h-720*scale)/2;
        profile=w>=2*h?"cover.":w<=1.42f*h?"inner.":"wide.";
        size=prefs.getFloat(profile+"size",1f);alpha=prefs.getFloat(profile+"alpha",.84f);
        floating=prefs.getBoolean(profile+"float",true);vibrate=prefs.getBoolean(profile+"buzz",true);
        float unit=Math.min(density*.72f,Math.min((w-l-r)/1280f,(h-t-b)/720f));
        step=unit*100;
        gameTop=Math.min(top,Math.max(t+step*1.19f,2*top-b-2.55f*step));
        for(int key=0;key<PAUSE_BUTTON;key++){
            int[] face=FACES[key];if(face==null)continue;
            rx[key]=unit*size*face[6]/2;ry[key]=unit*size*face[7]/2;
            float ax=key==0?l+unit*face[4]:w-r-unit*(1280-face[4]),ay=h-b-unit*(720-face[5]);
            place(key,prefs.getFloat(profile+"x"+key,ax/w)*w,prefs.getFloat(profile+"y"+key,ay/h)*h);
        }
        homeX=x[0];homeY=y[0];stickRadius=rx[0];
        inlinePause=left-r<step*1.2f&&gameTop-t<step*1.15f;
        pauseRadius=inlinePause?37*scale:step*.39f;
        x[PAUSE_BUTTON]=inlinePause?left+550*scale:w-r-.77f*step;
        y[PAUSE_BUTTON]=inlinePause?gameTop+77*scale:t+.72f*step;
    }

    private void place(int k,float u,float v){
        x[k]=Fight.clamp(u,safeL+rx[k],width-safeR-rx[k]);
        y[k]=Fight.clamp(v,safeT+height*.24f+ry[k],height-safeB-ry[k]);
    }
    private void refresh(){
        int w=width;width=-1;layout(w,height,dpi,safeL,safeT,safeR,safeB);
    }
    private void adjust(int n){
        if(n==5){editing=false;clear();return;}
        SharedPreferences.Editor out=prefs.edit();
        if(n==0)out.putFloat(profile+"size",size>=1.095f?.76f:Math.min(1.1f,size+.05f));
        if(n==1)out.putFloat(profile+"alpha",alpha>=.995f?.40f:Math.min(1,alpha+.07f));
        if(n==2)out.putBoolean(profile+"float",!floating);
        if(n==3)out.putBoolean(profile+"buzz",!vibrate);
        if(n==4){
            for(int i=0;i<PAUSE_BUTTON;i++)out.remove(profile+"x"+i).remove(profile+"y"+i);
            for(String key:new String[]{"size","alpha","float","buzz"})out.remove(profile+key);
        }
        out.apply();refresh();
    }
    void edit(MotionEvent e){
        float px=e.getX(),py=e.getY();
        int event=e.getActionMasked();
        if(event==MotionEvent.ACTION_DOWN){
            if(py>=safeT+.09f*height&&py<safeT+.22f*height){
                int n=(int)((px-safeL)*6/(width-safeL-safeR));if(n>=0&&n<6)adjust(n);return;
            }
            drag=hit(px,py);if(drag==PAUSE_BUTTON)drag=NO_HIT;
            if(drag>=0){grabX=px-x[drag];grabY=py-y[drag];}
        }else if(event==MotionEvent.ACTION_MOVE&&drag>=0){
            float oldX=x[drag],oldY=y[drag];place(drag,px-grabX,py-grabY);
            for(int k=0;k<PAUSE_BUTTON;k++)if(k!=drag&&FACES[k]!=null&&
                    Math.abs(x[k]-x[drag])<rx[k]+rx[drag]&&Math.abs(y[k]-y[drag])<ry[k]+ry[drag]){
                x[drag]=oldX;y[drag]=oldY;break;
            }
        }else if(event==MotionEvent.ACTION_UP&&drag>=0){
            prefs.edit().putFloat(profile+"x"+drag,x[drag]/width).putFloat(profile+"y"+drag,y[drag]/height).apply();
            homeX=x[0];homeY=y[0];drag=NO_HIT;
        }else if(event==MotionEvent.ACTION_CANCEL||event==MotionEvent.ACTION_POINTER_DOWN)refresh();
    }
    void editor(Canvas c,Fight f){
        c.drawColor(INK);
        float w=(width-safeR-safeL)/6f;
        p.setColor(WHITE);p.setTextSize(Math.min(w*.17f,height*.042f));
        c.drawText("DRAG CONTROLS   /   "+profile.substring(0,profile.length()-1).toUpperCase(java.util.Locale.ROOT),width*.5f,safeT+height*.063f,p);
        String[] controls={"SIZE "+Math.round(size*100)+"%","ALPHA "+Math.round(alpha*100)+"%",floating?"FLOAT":"FIXED",vibrate?"HAPTIC ON":"HAPTIC OFF","RESET","DONE"};
        p.setTextSize(Math.min(w*.15f,height*.04f));
        for(int i=0;i<6;i++){
            float u=safeL+i*w;p.setColor(i==5?GOLD:0xff29304b);
            c.drawRoundRect(u+3,safeT+.09f*height,u+w-3,safeT+.22f*height,11,11,p);
            p.setColor(i==5?INK:WHITE);c.drawText(controls[i],u+w*.5f,safeT+.17f*height,p);
        }
        draw(c,f);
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
            case GUIDE:return row(u,v,713,166,488,59,GUIDE_ROWS.length);
            case ROSTER:
                if(v<637)return (int)(u/320);
                return u>=1060?ACCEPT:u>=910?BACK:NO_HIT;
            case SELECT:
                if(!a.trainingMode&&a.choice==0&&u>=603&&u<=1193&&v>=168&&v<=619)return LEVEL;
                if(v>=637&&u>=65&&u<465)return u<257?ACCEPT:BACK;
                return row(u,v,82,PICK_TOP,475,a.pitch(),a.rows().length);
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
        if(!editing&&distance2(PAUSE_BUTTON,px,py)<pauseRadius*pauseRadius*1.45f)return PAUSE_BUTTON;
        if(distance2(STICK,px,py)<stickRadius*stickRadius*1.96f)return STICK;
        int result=NO_HIT;
        float best=Float.MAX_VALUE;
        for(int key:ACTIONS){
            float dx=Math.abs(px-x[key])/rx[key],dy=Math.abs(py-y[key])/ry[key];
            if(dx>1.12f||dy>1.12f)continue;
            float d=dx*dx+dy*dy;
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
            if(floating&&finger[0]<0&&key<=0&&e.getX(index)<width*.42f&&e.getY(index)>height*.28f){
                key=STICK;place(0,e.getX(index),e.getY(index));
            }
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
        else {pad.x=pad.y=0;x[0]=homeX;y[0]=homeY;}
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
    private void face(Canvas c,int k,float u,float v,float w,float h,boolean lit){
        int[] q=FACES[k];src.set(q[0],q[1],q[0]+q[2],q[1]+q[3]);
        texture.setAlpha(lit?255:Math.round(255*alpha));
        dst.set(u-w,v-h,u+w,v+h);c.drawBitmap(skin,src,dst,texture);
    }
    void draw(Canvas c,Fight f){
        if(editing||f.gulf==null){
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
        face(c,STICK,sx+pad.x*sr*.61f,sy+pad.y*sr*.61f,.53f*sr,.53f*sr,finger[0]>=0);
        for(int key:ACTIONS){
            boolean pressed=finger[key]>=0;
            boolean ready=!editing&&(key==Fight.LINK?f.linkReady():key==Fight.BURST&&f.power>=f.specialCost());
            float z=pressed?.90f:1;
            face(c,key,x[key],y[key],rx[key]*z,ry[key]*z,pressed||ready||drag==key);
            if(ready){p.setColor(key==Fight.LINK?BLUE:GOLD);c.drawCircle(x[key],y[key]+ry[key]*.74f,.047f*step,p);}
        }
        }
        if(!editing)face(c,PAUSE_BUTTON,x[PAUSE_BUTTON],y[PAUSE_BUTTON],pauseRadius,pauseRadius,false);
    }
}
