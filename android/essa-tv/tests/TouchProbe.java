package com.familyforce.essa.tv;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import java.io.FileOutputStream;

import static android.view.MotionEvent.*;
import static com.familyforce.essa.tv.EssaActivity.Arena.*;

/** Real Android dispatch, independent pointer IDs, no activity or installed package required. */
final class TouchProbe {
    private final EssaActivity.Arena a;
    private final TouchPad pad;
    private long down;
    private TouchProbe(EssaActivity.Arena arena){a=arena;pad=a.touch;}
    private static void check(boolean ok,String message){
        if(!ok)throw new AssertionError(message);
    }
    private void send(int action,float... idsXY){
        int count=idsXY.length/3;
        PointerProperties[] props=new PointerProperties[count];
        PointerCoords[] coords=new PointerCoords[count];
        for(int i=0;i<count;i++){
            props[i]=new PointerProperties();props[i].id=(int)idsXY[3*i];
            props[i].toolType=TOOL_TYPE_FINGER;
            coords[i]=new PointerCoords();coords[i].x=idsXY[3*i+1];coords[i].y=idsXY[3*i+2];
            coords[i].pressure=coords[i].size=1;
        }
        long time=SystemClock.uptimeMillis();
        if(action==ACTION_DOWN)down=time;
        MotionEvent e=MotionEvent.obtain(down,time,action,count,props,coords,0,0,1,1,0,0,InputDevice.SOURCE_TOUCHSCREEN,0);
        try{check(a.dispatchTouchEvent(e),"event consumed "+action);}finally{e.recycle();}
    }
    private void tap(float x,float y){
        send(ACTION_DOWN,13,x,y);send(ACTION_UP,13,x,y);
    }
    private void key(int k){tap(pad.centerX(k),pad.centerY(k));}
    private void menu(float x,float y){
        float scale=Math.min(a.getWidth()/1280f,a.getHeight()/720f);
        tap((a.getWidth()-1280*scale)/2+x*scale,pad.offsetY(a.screen)+y*scale);
    }
    private void capture(String name)throws Exception{
        Bitmap b=Bitmap.createBitmap(a.getWidth(),a.getHeight(),Bitmap.Config.ARGB_8888);
        a.onDraw(new Canvas(b));
        try(FileOutputStream os=new FileOutputStream(RenderProbe.ROOT+"touch-"+name+".png")){
            check(b.compress(Bitmap.CompressFormat.PNG,100,os),"capture");
        }finally{b.recycle();}
    }
    private void exercise(String name,int w,int h,int stage)throws Exception{
        a.layout(0,0,w,h);
        check(a.screen==HOME,"home");
        if(w*9!=h*16){tap(4,4);check(a.screen==HOME,"gutter");}
        menu(168,533);check(a.screen==GUIDE,"settings");
        boolean enabled=a.audio.enabled;
        menu(884,260);check(enabled!=a.audio.enabled,"toggle");
        menu(884,260);menu(884,455);check(a.screen==HOME&&enabled==a.audio.enabled,"settings back");
        menu(190,375);check(a.screen==ROSTER&&a.crew.ids[0]==TouchPad.DEVICE,"touch P1");
        menu(991,676);check(a.screen==HOME,"roster back");
        menu(190,375);menu(480,250);check(a.crew.picks[0]==Hero.ADAM,"pick Adam");
        menu(1160,675);check(a.screen==SELECT,"ready");
        menu(340,676);check(a.screen==ROSTER,"select back");
        menu(1160,675);menu(225,267+stage*79);menu(160,676);
        check(a.screen==INTRO&&a.f.district==District.ALL[stage],"start");
        menu(640,650);check(a.screen==GAME,"skip stage card");
        capture(name);
        Fight f=a.f;
        float initial=f.x,sx=pad.centerX(0),sy=pad.centerY(0),px=pad.centerX(Fight.PUNCH),py=pad.centerY(Fight.PUNCH);
        send(ACTION_DOWN,19,sx,sy);
        send(ACTION_MOVE,19,sx+125,sy);
        a.tick();check(f.dx>.8f&&f.x>initial,"stick movement");
        send(ACTION_POINTER_DOWN|(1<<ACTION_POINTER_INDEX_SHIFT),19,sx+125,sy,7,px,py);
        a.tick();check(f.action==Fight.PUNCH&&f.dx>.8f,"moving punch");
        send(ACTION_MOVE,7,px,py,19,sx-140,sy);
        send(ACTION_POINTER_UP,7,px,py,19,sx-140,sy);
        a.tick();check(f.dx<-.8f&&f.buffer==0,"release attack without cancelling stick or repeating punch");
        send(ACTION_UP,19,sx-140,sy);a.tick();check(f.dx==0,"release");
        float gx=pad.centerX(Fight.BLOCK),gy=pad.centerY(Fight.BLOCK);
        send(ACTION_DOWN,21,gx,gy);a.tick();check(f.guard,"guard");
        send(ACTION_CANCEL,21,gx,gy);a.tick();check(!f.guard,"cancel");
        send(ACTION_DOWN,8,sx+65,sy);send(ACTION_POINTER_DOWN|(1<<ACTION_POINTER_INDEX_SHIFT),8,sx+65,sy,3,gx,gy);
        send(ACTION_POINTER_UP,8,sx+65,sy,3,gx,gy);a.tick();check(f.guard&&f.dx==0,"lift stick first");
        int clock=f.clock;
        a.layout(0,0,w==2376?2160:2376,w==2376?1856:968);
        send(ACTION_UP,3,gx,gy);a.tick();
        check(!f.guard&&f.dx==0&&f.clock>clock&&a.screen==GAME,"resize in combat");
        key(TouchPad.PAUSE_BUTTON);check(a.screen==PAUSE,"pause");
        menu(620,442);check(a.screen==GUIDE,"controls");
        menu(855,450);menu(620,300);check(a.screen==GAME,"resume");
        key(TouchPad.PAUSE_BUTTON);menu(620,510);check(a.screen==HOME,"home from pause");
        System.out.println("PASS "+name+" "+w+"x"+h+" stage="+stage+" nav + move + punch + pointer reorder + guard + cancel + live resize + pause");
    }

    static void run(EssaActivity.Arena arena)throws Exception{
        TouchProbe p=new TouchProbe(arena);
        p.exercise("cover",2376,968,0);
        p.exercise("inner",2160,1856,1);
        p.exercise("compact",1280,720,0);
        p.menu(188,450);p.menu(1150,678);
        check(arena.screen==GAME&&arena.f.practice,"training");
        for(int k:new int[]{Fight.PUNCH,Fight.KICK,Fight.LEAP,Fight.DASH,Fight.BURST,Fight.QUICK,Fight.LINK}){
            p.key(k);check(arena.f.buffer==k,"button "+k);arena.f.buffer=0;
        }
        p.key(Fight.BLOCK);arena.tick();check(arena.f.guard,"short parry");
        arena.tick();check(!arena.f.guard,"no stuck parry");
        arena.key(new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_BUTTON_X));
        check(!arena.touch.visible&&arena.f.buffer==Fight.PUNCH,"controller handoff");
        p.key(Fight.KICK);check(arena.touch.visible&&arena.f.buffer==Fight.KICK,"touch handoff");
        arena.screen=RESULT;arena.screenAge=0;
        p.menu(240,545);check(arena.screen==RESULT,"result debounce");
        arena.screenAge=25;p.menu(240,545);check(arena.screen==HOME,"result home");
        p.menu(190,455);
        arena.key(new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_BUTTON_A));
        check(arena.crew.size==2&&arena.crew.ids[0]==TouchPad.DEVICE,"touch + pad join");
        p.menu(1130,679);
        p.key(Fight.PUNCH);arena.key(new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_BUTTON_Y));
        check(arena.f.buffer==Fight.PUNCH&&arena.f.team[1].buffer==Fight.KICK&&arena.touch.visible,"independent attacks");
        System.out.println("PASS training + combat buttons + handoff + results + touch and controller co-op");
    }
}
