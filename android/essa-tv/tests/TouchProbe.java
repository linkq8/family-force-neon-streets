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
        String key=name.equals("compact")?"wide.":name+".";
        check(pad.profile.equals(key),"window profile");
        check(pad.centerX(Fight.QUICK)==0&&pad.centerY(Fight.QUICK)==0,"no combo slot");
        menu(900,514);check(pad.editing,"enter pad editor");
        tap(w*.07f,h*.15f);tap(w*.25f,h*.15f);tap(w*.41f,h*.15f);tap(w*.58f,h*.15f);
        check(!pad.vibrate&&a.prefs.getFloat(key+"size",0)>1&&a.prefs.getFloat(key+"alpha",0)>.84f
                &&!a.prefs.getBoolean(key+"float",true),"profile settings");
        send(ACTION_DOWN,11,pad.centerX(Fight.PUNCH),pad.centerY(Fight.PUNCH));
        send(ACTION_MOVE,11,w*.55f,h*.50f);send(ACTION_UP,11,w*.55f,h*.50f);
        check(Math.abs(pad.centerX(Fight.PUNCH)-w*.55f)<2,"drag punch");
        if(name.equals("inner"))capture("layout");
        a.layout(0,0,w==1280?2160:1280,w==1280?1856:720);
        check(pad.vibrate&&!pad.profile.equals(key),"profile isolated");
        a.layout(0,0,w,h);
        check(!pad.vibrate&&Math.abs(pad.centerX(Fight.PUNCH)-w*.55f)<2,"drag saved");
        tap(w*.75f,h*.15f);check(pad.vibrate&&pad.centerX(Fight.PUNCH)>w*.7f,"defaults restored");
        tap(w*.92f,h*.15f);check(!pad.editing,"exit editor");
        boolean enabled=a.audio.enabled;
        menu(884,260);check(enabled!=a.audio.enabled,"toggle");
        menu(884,260);menu(884,603);check(a.crt,"CRT on");menu(884,603);check(!a.crt,"CRT off");menu(884,664);check(a.screen==HOME&&enabled==a.audio.enabled,"settings back");
        menu(190,375);check(a.screen==ROSTER&&a.crew.ids[0]==TouchPad.DEVICE,"touch P1");
        menu(991,676);check(a.screen==HOME,"roster back");
        menu(190,375);menu(480,250);check(a.crew.picks[0]==Hero.ADAM,"pick Adam");
        menu(1160,675);check(a.screen==SELECT,"ready");
        menu(340,676);check(a.screen==ROSTER,"select back");
        menu(1160,675);menu(225,PICK_TOP+35+stage*PICK_PITCH);menu(160,676);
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
        menu(855,664);menu(620,300);check(a.screen==GAME,"resume");
        key(TouchPad.PAUSE_BUTTON);menu(620,510);check(a.screen==HOME,"home from pause");
        System.out.println("PASS "+name+" "+w+"x"+h+" stage="+stage+" nav + move + punch + pointer reorder + guard + cancel + live resize + pause");
    }

    private void road(String name,int w,int h,int index)throws Exception{
        a.layout(0,0,w,h);
        menu(190,375);menu(120,250);menu(1160,675);
        check(a.screen==SELECT,"Gulf selection");
        for(int i=0;i<DISTRICTS.length;i++){
            menu(250,PICK_TOP+i*PICK_PITCH+30);
            check(a.choice==i,"selector row "+i);
        }
        menu(250,PICK_TOP+index*PICK_PITCH+30);
        if(w==1280)capture(name+"-select");
        menu(160,676);menu(642,660);
        check(a.screen==GAME&&a.f.gulf!=null&&a.stage==index,"drive start");
        Gulf g=a.f.gulf;
        Gulf.Driver car=g.team[0];
        float x=w*.17f,y=h*.65f,r=w*.8f;
        send(ACTION_DOWN,8,x,y);
        send(ACTION_POINTER_DOWN|(1<<ACTION_POINTER_INDEX_SHIFT),8,x,y,3,r,y);
        send(ACTION_MOVE,3,r,y-100*pad.scale,8,x,y-60*pad.scale);
        for(int i=0;i<15;i++)a.tick();
        check(car.y<490&&car.z>70&&car.round>=2,"steer fire and jump");
        send(ACTION_POINTER_UP,8,x,y,3,r,y);
        a.tick();check(car.fire&&!car.drag,"steer released");
        send(ACTION_CANCEL,3,r,y);a.tick();check(!car.fire,"cancel firing");
        for(int i=0;i<90;i++)a.tick();
        capture(name);
        if(index==2&&w==1280){
            // Isolated render fixture. No writes to the live route or save.
            Fight scene=new Fight();scene.district=District.GULF;scene.start(false);
            Gulf preview=scene.gulf;
            preview.prop(preview.traps,Gulf.RAMP,455,511,0);
            preview.prop(preview.traps,Gulf.MINE,728,511,0);
            preview.prop(preview.traps,Gulf.BAR,990,511,0);
            preview.prop(preview.traps,Gulf.CRATE,352,636,0);
            preview.prop(preview.traps,Gulf.BARREL,826,636,0);
            preview.prop(preview.traps,Gulf.OIL,1120,636,0);
            for(Gulf.Prop item:preview.items)item.hp=0;
            for(int j=0;j<7;j++)preview.prop(preview.items,Gulf.RAPID+j,438+115*j,349,0);
            boolean old=a.touch.visible;
            a.touch.visible=false;
            a.f.gulf=preview;
            try{capture("projection");}finally{a.f.gulf=g;a.touch.visible=old;}
        }
        int at=g.tick;key(TouchPad.PAUSE_BUTTON);a.tick();
        check(a.screen==PAUSE&&at==g.tick,"road freeze");menu(622,300);
        check(a.screen==GAME&&!car.fire,"resume");
        key(TouchPad.PAUSE_BUTTON);menu(622,376);
        check(a.screen==INTRO&&a.f.gulf.tick==0,"road restart");
        menu(642,660);
        for(int i=0;i<11500&&a.screen==GAME;i++){
            if(i%6==0)GulfTest.drive(a.f.gulf,a.crew);
            a.touch.visible=false;
            a.tick();
            if(w==1280&&a.f.breakup.age==86)capture(name+"-burst");
            if(w==1280&&(i==458||i==2460||i==4210||i==g.duration+300))capture(name+"-"+i);
        }
        check(a.screen==RESULT&&a.f.won,"road clear");
        a.screenAge=26;menu(229,470);
        if(index==8){
            check(a.screen==INTRO&&a.f.district==District.SKY,"replay final");
        }else check(a.screen==INTRO&&a.f.gulf==null&&a.f.district==District.ALL[index+1],"next after road");
        menu(640,660);key(TouchPad.PAUSE_BUTTON);menu(620,510);
        check(a.screen==HOME,"exit transit");
        System.out.println("PASS "+name+" selection, driving, jump, fire, cancel, pause, retry, victory, exit");
    }
    void street(String profile,int w,int h)throws Exception{
        a.layout(0,0,w,h);
        menu(190,375);menu(120,250);menu(1160,675);
        menu(240,PICK_TOP+28);
        int mode=a.marketLevel;
        for(int i=1;i<=4;i++){menu(820,299);check(a.marketLevel==(mode+i)%4,"cycle difficulty");}
        menu(160,676);menu(640,650);
        Fight f=a.f;check(a.screen==GAME&&f.street!=null,"market selected");
        float x=pad.centerX(Fight.BLOCK),y=pad.centerY(Fight.BLOCK);
        float px=pad.centerX(Fight.PUNCH),py=pad.centerY(Fight.PUNCH);
        send(ACTION_DOWN,3,x,y);
        for(int t=0;t<19;t++)a.tick();
        Bazaar.Part pipe=f.street.hand[0];
        check(pipe!=null&&pipe.id==Bazaar.PIPE,"hold guard to pick up");
        capture("street-"+profile);
        send(ACTION_POINTER_DOWN|(1<<ACTION_POINTER_INDEX_SHIFT),3,x,y,6,px,py);a.tick();
        check(pipe.airborne&&f.street.hand[0]==null,"throw via second finger");
        send(ACTION_CANCEL,3,x,y,6,px,py);a.tick();check(!f.guard,"guard cancel");
        key(TouchPad.PAUSE_BUTTON);menu(620,510);check(a.screen==HOME,"exit market");
        System.out.println("PASS "+profile+" difficulty via scene + guard pickup + punch throw + release");
    }
    static void run(EssaActivity.Arena arena)throws Exception{
        TouchProbe p=new TouchProbe(arena);
        p.street("cover",2376,968);
        p.street("inner",2160,1856);
        p.exercise("cover",2376,968,0);
        p.exercise("inner",2160,1856,1);
        p.exercise("compact",1280,720,0);
        for(int index:new int[]{2,5,8}){
            String route=District.ALL[index].name().toLowerCase(java.util.Locale.US);
            p.road(route+"-cover",2376,968,index);
            p.road(route+"-inner",2160,1856,index);
            p.road(route,1280,720,index);
        }
        for(int i=0;i<9;i++){
            p.menu(188,450);p.menu(1150,678);
            check(arena.screen==SELECT&&arena.trainingMode,"drill list");
            p.menu(240,PICK_TOP+20+(i+1)*arena.pitch());
            if(i==5)p.capture("drills");
            p.menu(160,676);
            for(int t=0;t<140;t++)arena.tick();
            check(arena.screen==GAME&&arena.f.bossPractice&&arena.f.bossWave()&&arena.f.district==District.ALL[i],"boss drill "+i);
            if(i==6){
                for(int n=0;n<38;n++)arena.tick();
                p.capture("relay");
            }
            if(i==6||i==8||i==5)p.capture("drill-"+i);
            p.key(TouchPad.PAUSE_BUTTON);p.menu(620,510);
        }
        System.out.println("PASS all 9 direct boss drills");
        p.menu(188,450);p.menu(1150,678);p.menu(160,676);
        check(arena.screen==GAME&&arena.f.practice,"training");
        for(int k:new int[]{Fight.PUNCH,Fight.KICK,Fight.LEAP,Fight.DASH,Fight.BURST,Fight.LINK}){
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
        p.menu(1130,679);p.menu(160,676);
        p.key(Fight.PUNCH);arena.key(new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_BUTTON_Y));
        check(arena.f.buffer==Fight.PUNCH&&arena.f.team[1].buffer==Fight.KICK&&arena.touch.visible,"independent attacks");
        System.out.println("PASS training + combat buttons + handoff + results + touch and controller co-op");
    }
}
