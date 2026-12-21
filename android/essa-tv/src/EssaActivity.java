package com.familyforce.essa.tv;

import android.app.Activity;
import android.content.*;
import android.content.res.AssetManager;
import android.graphics.*;
import android.hardware.input.InputManager;

import android.os.Bundle;
import android.widget.*;
import android.view.*;

import static android.view.KeyEvent.*;

public final class EssaActivity extends Activity implements InputManager.InputDeviceListener {
    private Arena arena;
    private InputManager manager;
    private FrameLayout root;
    private OpeningPlayer intro;
    private boolean artRequested;
    private TextView skip;

    private void playIntro(){
        if(intro!=null)return;
        try {

            arena.cinema=true;arena.restartFrames();arena.audio.stop();arena.resetControls();
            OpeningPlayer view=new OpeningPlayer(this,getAssets(),arena.audio.enabled,this::finishIntro);
            intro=view;
            root.addView(view,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
            skip=new TextView(this);
            skip.setText(arena.touch.visible?"  TAP TO SKIP  ":"  ✕   SKIP  ");skip.setTextColor(Color.WHITE);skip.setTextSize(16);
            skip.setBackgroundColor(0xb0091024);
            FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2,Gravity.END|Gravity.BOTTOM);
            lp.setMargins(0,0,66,42);root.addView(skip,lp);
            view.open(android.net.Uri.parse("android.resource://"+getPackageName()+"/"+
                    getResources().getIdentifier("opening","raw",getPackageName())));
        }catch(Exception ex){android.util.Log.w("EssaTV","Opening skipped",ex);finishIntro();}
    }
    private void finishIntro(){
        if(intro!=null){
            OpeningPlayer old=intro;intro=null;old.close();root.removeView(old);
        }
        if(skip!=null){root.removeView(skip);skip=null;}
        arena.cinema=false;arena.invalidate();arena.requestFocus();arena.syncMusic();
        if(arena.active){
            requestArtOnce();
            arena.restartFrames();
        }
    }
    @Override public void onCreate(Bundle bundle){
        super.onCreate(bundle);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN |
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        WindowManager.LayoutParams params=getWindow().getAttributes();
        params.preferredRefreshRate=60f;
        getWindow().setAttributes(params);
        manager=getSystemService(InputManager.class);
        arena=new Arena(this,getSharedPreferences("arcade",MODE_PRIVATE));
        root=new FrameLayout(this);root.setBackgroundColor(Color.BLACK);root.addView(arena);setContentView(root);
        playIntro();
    }
    private void requestArtOnce(){
        if(artRequested||arena.cinema||isFinishing()||isDestroyed())return;
        artRequested=true;
        arena.audio.tracks.prepare();
        AssetManager assets=getAssets();
        new Thread(()->{
            try{
                Art art=new Art(assets);
                runOnUiThread(()->{if(!isDestroyed()&&!isFinishing())arena.attach(art);});
            }catch(Exception e){
                android.util.Log.e("EssaTV","Cannot load game art",e);
                runOnUiThread(this::finish);
            }
        },"Arcade art").start();
    }
    @Override public void onResume(){
        super.onResume();manager.registerInputDeviceListener(this,null);arena.resume();requestArtOnce();
    }
    @Override public void onPause(){
        manager.unregisterInputDeviceListener(this);arena.suspend();finishIntro();super.onPause();
    }
    @Override public void onDestroy(){arena.audio.release();super.onDestroy();}
    @Override public void onInputDeviceRemoved(int id){
        int seat=arena.crew.seat(id);
        if(seat<0)return;
        arena.invalidate();
        if(arena.screen==Arena.ROSTER&&seat>0){arena.crew.leave(seat);return;}
        arena.crew.ids[seat]=Crew.NONE;arena.disconnected=true;arena.pause();
    }
    @Override public void onInputDeviceAdded(int id){}
    @Override public void onInputDeviceChanged(int id){}
    @Override public boolean dispatchTouchEvent(MotionEvent event){
        // The video SurfaceView can occupy only part of a foldable's window.
        if(intro!=null){
            if(event.getActionMasked()==MotionEvent.ACTION_UP){
                arena.touch.visible=true;
                finishIntro();
            }
            return true;
        }
        return super.dispatchTouchEvent(event);
    }
    @Override public boolean dispatchKeyEvent(KeyEvent event){
        if(intro!=null){
            int k=event.getKeyCode();
            if(k==KEYCODE_VOLUME_DOWN||k==KEYCODE_VOLUME_UP||k==KEYCODE_VOLUME_MUTE)return super.dispatchKeyEvent(event);
            if(event.getAction()==KeyEvent.ACTION_DOWN&&(k==KEYCODE_BUTTON_A||k==KEYCODE_BACK||k==KEYCODE_ENTER||
                k==KEYCODE_DPAD_CENTER||k==KEYCODE_BUTTON_START||k==KEYCODE_SPACE))finishIntro();
            return true;
        }
        if(arena!=null&&arena.key(event))return true;
        return super.dispatchKeyEvent(event);
    }
    @Override public boolean dispatchGenericMotionEvent(MotionEvent event){
        if(arena!=null&&event.isFromSource(InputDevice.SOURCE_CLASS_JOYSTICK)){
            if(intro==null)arena.stick(event);return true;
        }
        return super.dispatchGenericMotionEvent(event);
    }
    static final class Audio implements Gulf.Output {
        final StageMusic tracks;
        static final int CONFIRM=0, HIT=1, DAMAGE=2, KICK=3, WIN=4, MOVE=5, GUARD=6,
            PARRY=7, FULL=8, GATE=9, ALERT=10, QUAKE=11, KO=12, AIR=13, SPECIAL=14;
        private static final String[] CLIPS={"confirm","punch","damage","kick","victory","move",
            "guard","parry","ready","gate","alert","quake","defeat","air","titan","smash","blizzard","sky"};
        boolean enabled=true;
        Audio(AssetManager assets){
            String[] names=java.util.Arrays.copyOf(CLIPS,CLIPS.length+Gulf.SOUNDS.length+12);
            for(int i=0;i<4;i++)names[names.length-4+i]="Districts/call"+i;
            for(int i=0;i<Gulf.SOUNDS.length;i++)names[CLIPS.length+i]="Gulf/"+Gulf.SOUNDS[i];
            for(int i=0;i<8;i++)names[CLIPS.length+Gulf.SOUNDS.length+i]="Bazaar/fx"+(i+1);
            tracks=new StageMusic(assets,names);
        }
        void explosion(Breakup b){
            if(!enabled||!b.pulse())return;
            boolean core=b.age==Breakup.CORE;
            float pan=Fight.clamp((b.cx(b.index)-640)/1350,-.38f,.38f);
            float gain=core?.90f:b.phase()==0?.41f:b.phase()==1?.53f:.62f;
            float pitch=core?.73f:1.22f-.14f*b.phase()+(b.index%3)*.045f;
            tracks.play(CLIPS.length+Gulf.BLAST,gain*(1-Math.max(0,pan)),gain*(1+Math.min(0,pan)),pitch,3);
            if(core){tracks.accent(420);tracks.play(CLIPS.length+Gulf.FINISH,.57f,.57f,.94f,3);}
            else if(b.index==0)tracks.accent(225);
        }
        private int blastIndex;
        private static final float[] BLAST_PITCH={.93f,1.09f,.85f,1.02f,.95f,1.13f};
        public void cue(int index){
            if(!enabled)return;
            if(index==Gulf.BLAST){
                float pitch=BLAST_PITCH[blastIndex];
                blastIndex=(blastIndex+1)%BLAST_PITCH.length;
                tracks.play(CLIPS.length+index,.78f,.78f,pitch);
            }else{
                boolean gun=index>=Gulf.GUN;
                int priority=gun?0:index==Gulf.WARN||index==Gulf.CHARGE||index==Gulf.HURT?2:1;
                float gain=gun?.62f:index==Gulf.HIT?.74f:1;
                tracks.play(CLIPS.length+index,gain,gain,1,priority);
            }
        }
        private static final int[] MARKET_FX={HIT,KICK,DAMAGE,GUARD,PARRY,SPECIAL,SPECIAL+1,SPECIAL+2,SPECIAL+3};
        void contacts(Fight leader,Bazaar.Contacts events){
            events.end(leader);
            for(int i=0;i<events.count.length;i++)if(events.count[i]>0)
                play(MARKET_FX[i],events.x[i],events.pitch[i]);
        }
        void play(int i){play(i,640,1);}
        void play(int i,float x,float pitch){
            if(!enabled)return;
            float pan=Fight.clamp((x-640)/1280,-.42f,.42f);
            float gain=i==AIR?.23f:i==MOVE?.26f:i==WIN?.78f:i==ALERT?.38f:.58f;
            float l=gain*(1-Math.max(0,pan)),r=gain*(1+Math.min(0,pan));
            tracks.play(i,l,r,pitch,i==AIR?0:i==ALERT||i==PARRY||i==DAMAGE?2:1);
        }
        void music(String next){if(next.equals("menu"))tracks.intensity(0);if(enabled)tracks.select(next);else stop();}
        void stop(){tracks.stop();}
        void release(){tracks.release();}
    }

    static class Arena extends View implements Choreographer.FrameCallback {
        static final int HOME=0,GUIDE=1,INTRO=2,GAME=3,PAUSE=4,RESULT=5,SELECT=6,ROSTER=7;
        static final String[] HOME_ROWS={"PLAY","TRAINING","SETTINGS","EXIT"};
        static final String[] PAUSE_ROWS={"RESUME","RESTART","CONTROLS","MAIN MENU"};
        static final String[] GUIDE_ROWS={"BUTTON LAYOUT","SOUND","MOTION & RUMBLE","PLAY INTRO","GITHUB UPDATES","TOUCH LAYOUT","SUIT COLOR","CRT FILTER","BACK"};
        static final int PICK_TOP=177,PICK_PITCH=50;
        static final String[] DISTRICTS=new String[District.ALL.length];
        static final String[] DRILLS=new String[District.ALL.length+1];
        static {
            DRILLS[0]="FREE TRAINING";
            for(District d:District.ALL){
                DISTRICTS[d.ordinal()]=d.mini;
                DRILLS[d.ordinal()+1]="0"+(d.ordinal()+1)+"    /    "+d.names[2];
            }
        }
        int pitch(){return trainingMode?45:PICK_PITCH;}
        static final String[] NEXT_ROWS={"NEXT STAGE","REPLAY STAGE","MAIN MENU"};
        static final String[] RETRY_ROWS={"RETRY CHECKPOINT","MAIN MENU"};
        static final String[] END_ROWS={"PLAY AGAIN","MAIN MENU"};
        final Fight f=new Fight();
        final int[] best=new int[Hero.ALL.length];
        final Audio audio;
        DisplayArt display;
        final Paint loading=new Paint(Paint.ANTI_ALIAS_FLAG);
        int medals,cleared,contracts;
        boolean expert;
        int marketLevel=1;
        void difficulty(int d){
            marketLevel=(marketLevel+d+4)%4;
            prefs.edit().putInt("marketDifficulty",marketLevel).apply();
            loadRecords();audio.play(Audio.MOVE);invalidate();
        }
        String mode(int route){return route==0?"m43."+marketLevel+".":"";}
        final int[] records=new int[36];
        boolean unlocked(){return cleared==511;}
        String rankKey(int index){return mode(index/4)+(expert?"elite.best.":"arcade.best.")+index;}
        void loadRecords(){
            for(int i=0;i<records.length;i++)records[i]=prefs.getInt(rankKey(i),0);
        }
        String stageKey(){return mode(stage)+(f.elite?"elite.":"")+f.district.asset;}
        static final String[] SUITS={"ORIGINAL","SAPPHIRE","AMBER","DUSK"};
        final SharedPreferences prefs;
        int reveal;
        int screen,choice,previous,animation,screenAge,high,stage,menuDevice=Crew.NONE;
        boolean trainingMode,legacy,shake,disconnected,record;
        String lastInput="Press a button";
        boolean cinema,crt;
        int gain, gainAge, dodgeAge, counterAge;
        float gainX,gainY;
        private boolean active;
        final Crew crew=new Crew();
        final TouchPad touch;
        private int latch;
        final FrameClock pacing=new FrameClock();
        Arena(Context context,SharedPreferences settings){
            super(context);setFocusable(true);requestFocus();
            loading.setTextAlign(Paint.Align.CENTER);loading.setTextSize(26);loading.setColor(0xffffc633);
            touch=new TouchPad(context.getPackageManager().hasSystemFeature(
                    android.content.pm.PackageManager.FEATURE_TOUCHSCREEN));
            prefs=settings;touch.bind(prefs);
            stage=Math.max(0,Math.min(District.ALL.length-1,prefs.getInt("lastRoute",0)));
            cleared=prefs.getInt("cleared",0)&511;
            contracts=prefs.getInt("contracts",0)&511;
            marketLevel=Math.max(0,Math.min(3,prefs.getInt("marketDifficulty",1)));
            expert=unlocked()&&prefs.getBoolean("expert",false);loadRecords();
            medals=prefs.getInt("districtMedals",0)&0x7ffffff;
            f.suit=Math.max(0,Math.min(Math.min(3,(Integer.bitCount(medals)+Integer.bitCount(contracts))/3),prefs.getInt("suit",0)));
            f.hero=Hero.saved(prefs.getString("hero","ESSA"));
            for(Hero h:Hero.ALL)best[h.ordinal()]=prefs.getInt(h.scoreKey,0);
            high=best[f.hero.ordinal()];
            crt=prefs.getBoolean("crt",false);legacy=prefs.getBoolean("legacy",false);shake=prefs.getBoolean("shake",true);
            audio=new Audio(context.getAssets());audio.enabled=prefs.getBoolean("sound",true);
        }
        void attach(Art art){
            touch.skin=art.padSkin;display=new DisplayArt(this,art);
            restartFrames();syncMusic();invalidate();
        }
        void restartFrames(){
            pacing.reset();
            Choreographer frames=Choreographer.getInstance();
            frames.removeFrameCallback(this);
            if(active&&!cinema&&display!=null)frames.postFrameCallback(this);
        }
        void resume(){
            active=true;restartFrames();syncMusic();
        }
        void suspend(){
            active=false;pause();audio.stop();Choreographer.getInstance().removeFrameCallback(this);
        }
        void pause(){
            if(screen==GAME||screen==INTRO)change(PAUSE);
            resetControls();
        }
        private void resetControls(){
            crew.clear();touch.clear();latch=0;
            if(f.gulf!=null)f.gulf.clear();
            for(int i=0;i<f.players;i++){
                Fight h=f.team[i];h.guard=false;h.dx=h.dy=0;h.buffer=0;
            }
        }
        private void syncMusic(){
            if(display==null||cinema||!active||screen==PAUSE||(screen==GUIDE&&previous==PAUSE)){audio.stop();return;}
            if(screen==HOME)android.util.Log.i("EssaTV","menu ready");
            if(screen!=GAME)audio.tracks.intensity(0);
            audio.music(screen==RESULT?(f.won?"win":"loss"):screen==GAME||screen==INTRO?f.song():"menu");
        }
        private void change(int next){
            if(next!=INTRO)bridge=false;
            previous=screen;screen=next;choice=screenAge=0;invalidate();resetControls();
            syncMusic();
            if(next==RESULT&&active&&audio.enabled){
                if(f.gulf!=null)audio.cue(f.won?Gulf.WON:Gulf.LOST);
                else audio.play(f.won?Audio.WIN:Audio.DAMAGE);
            }
            report();
        }
        private void report(){
            android.util.Log.i("EssaTV","screen="+screen+" district="+f.district+" wave="+f.wave+
                " travel="+f.travel+" cleared="+f.won+" score="+f.score+" hp="+f.health+" hero="+f.hero);
        }
        String saveSlot;
        int persisted;
        boolean continuing,bridge;
        String slot(int district){return mode(district)+(expert?"elite.":"")+RunSave.key(district,crew.picks,crew.size);}
        private void checkpoint(){
            if(saveSlot==null||f.checkpoint<=persisted||f.won||f.lost)return;
            String bytes=RunSave.encode(f);
            if(!bytes.isEmpty()){
                prefs.edit().putString(saveSlot,bytes).putInt("lastRoute",stage).apply();
                persisted=f.checkpoint;
            }
        }
        private void start(boolean training){
            pacing.reset();
            f.district=training?District.MARKET:District.ALL[stage];
            f.lineup(crew.picks,crew.size);
            display.load(f.district);
            f.elite=expert&&!training&&!trainingMode;
            f.marketLevel=stage==0&&!trainingMode&&!training?marketLevel:-1;
            if(f.marketLevel>=0)f.elite=f.marketLevel==3;
            f.start(training);
            continuing=false;persisted=0;
            saveSlot=trainingMode||training?null:slot(stage);
            if(saveSlot!=null){
                if(screen==PAUSE){
                    prefs.edit().remove(saveSlot).apply();
                }else{
                    continuing=RunSave.load(f,prefs.getString(saveSlot,""));
                    if(continuing)persisted=f.checkpoint;
                }
            }
            if(saveSlot!=null){
                String parcel="next."+saveSlot;
                int grant=prefs.getInt(parcel,0);
                if(grant!=0){
                    // A checkpoint supersedes the award. Direct selection and retries
                    // deliberately start without it, even after exiting the result screen.
                    prefs.edit().remove(parcel).apply();
                    if(bridge&&!continuing)f.receive(grant);
                }
            }
            if(trainingMode&&!training)f.trainBoss();
            reveal=0;record=false;
            if(f.gulf!=null)f.gulf.audio=audio;
            high=prefs.getInt(stageKey(),0);
            change(trainingMode?GAME:INTRO);
        }
        String[] rows(){
            switch(screen){
                case PAUSE:return PAUSE_ROWS;
                case GUIDE:return GUIDE_ROWS;
                case RESULT:return f.bossPractice?END_ROWS:f.lost&&f.checkpoint>0?RETRY_ROWS:f.won&&stage+1<District.ALL.length?NEXT_ROWS:END_ROWS;
                case SELECT:return trainingMode?DRILLS:DISTRICTS;
                default:return HOME_ROWS;
            }
        }
        private void back(){
            if(touch.editing){touch.editing=false;invalidate();return;}
            switch(screen){
                case GAME:case INTRO:pause();break;
                case PAUSE:change(GAME);break;
                case GUIDE:change(previous);choice=2;break;
                case SELECT:openRoster(trainingMode);break;
                case ROSTER:change(HOME);choice=trainingMode?1:0;break;
                case RESULT:change(HOME);break;
                case HOME:if(getContext() instanceof Activity)((Activity)getContext()).finish();else android.os.Process.killProcess(android.os.Process.myPid());break;
            }
        }
        private void openRoster(boolean training){
            if(screen==HOME){crew.reset(menuDevice,f.hero);disconnected=false;}
            trainingMode=training;
            change(ROSTER);choice=f.hero.ordinal();
        }
        private void confirm(){
            audio.play(Audio.CONFIRM);
            switch(screen){
                case HOME:
                    if(choice<2)openRoster(choice==1);
                    else if(choice==2)change(GUIDE);
                    else back();
                    break;
                case ROSTER:
                    f.hero=crew.picks[0];
                    prefs.edit().putString("hero",f.hero.name()).apply();
                    high=best[f.hero.ordinal()];
                    change(SELECT);choice=trainingMode?0:stage;
                    break;
                case SELECT:
                    if(trainingMode&&choice==0)start(true);
                    else{stage=choice-(trainingMode?1:0);start(false);}
                    break;
                case INTRO:change(GAME);break;
                case PAUSE:
                    if(choice==0)change(GAME);
                    else if(choice==1)start(f.practice);
                    else if(choice==2)change(GUIDE);
                    else change(HOME);
                    break;
                case GUIDE:
                    if(choice==0){legacy=!legacy;prefs.edit().putBoolean("legacy",legacy).apply();}
                    else if(choice==1){audio.enabled=!audio.enabled;prefs.edit().putBoolean("sound",audio.enabled).apply();syncMusic();}
                    else if(choice==2){shake=!shake;prefs.edit().putBoolean("shake",shake).apply();}
                    else if((choice==3||choice==4)&&!(getContext() instanceof EssaActivity)){
                        lastInput="APK ONLY";invalidate();
                    }
                    else if(choice==3)((EssaActivity)getContext()).playIntro();
                    else if(choice==4)getContext().startActivity(new android.content.Intent(getContext(),com.familyforce.updates.UpdateActivity.class));
                    else if(choice==5){if(touch.visible){touch.clear();touch.editing=true;invalidate();}}
                    else if(choice==6){
                        f.suit=(f.suit+1)%(Math.min(3,(Integer.bitCount(medals)+Integer.bitCount(contracts))/3)+1);
                        if(unlocked()&&f.suit==0&&previous!=PAUSE){expert=!expert;loadRecords();}
                        prefs.edit().putInt("suit",f.suit).putBoolean("expert",expert).apply();invalidate();
                    }else if(choice==7){
                        crt=!crt;prefs.edit().putBoolean("crt",crt).apply();invalidate();
                    }else back();
                    break;
                case RESULT:
                    if(choice==rows().length-1)change(HOME);
                    else{
                        if(rows()==RETRY_ROWS){pacing.reset();f.retry();change(GAME);if(f.bossWave())reveal=84;break;}
                        bridge=choice==0&&rows()==NEXT_ROWS;
                        if(bridge)stage++;
                        start(false);
                    }
                    break;
            }
        }
        private void moveCursor(int direction){
            invalidate();
            int count=screen==ROSTER?Hero.ALL.length:rows().length;choice=(choice+count+direction)%count;audio.play(Audio.MOVE);
        }
        private void pick(int seat,int direction){
            crew.cycle(seat,direction);screenAge=0;invalidate();choice=crew.picks[0].ordinal();audio.play(Audio.MOVE);
        }
        private final int[] lastRumble={-100,-100,-100,-100};
        private static final int[] RUMBLE_MS={15,28,44,68},RUMBLE_FORCE={53,99,158,211};
        private void rumble(int i,int strength){
            if(!shake||animation-lastRumble[i]<5)return;
            lastRumble[i]=animation;
            if(crew.ids[i]==TouchPad.DEVICE){
                if(touch.vibrate&&strength>0)performHapticFeedback(strength>1?
                    android.view.HapticFeedbackConstants.LONG_PRESS:android.view.HapticFeedbackConstants.KEYBOARD_TAP);
                return;
            }
            InputDevice d=InputDevice.getDevice(crew.ids[i]);
            if(d==null)return;
            try{
                android.os.Vibrator v=d.getVibrator();
                if(v.hasVibrator())v.vibrate(android.os.VibrationEffect.createOneShot(RUMBLE_MS[strength],
                    v.hasAmplitudeControl()?RUMBLE_FORCE[strength]:android.os.VibrationEffect.DEFAULT_AMPLITUDE));
            }catch(SecurityException ignored){}
        }
        private void positionControls(WindowInsets insets){
            int l=0,t=0,r=0,b=0;
            if(insets!=null&&android.os.Build.VERSION.SDK_INT>=29){
                android.graphics.Insets safe=insets.getMandatorySystemGestureInsets();
                l=safe.left;t=safe.top;r=safe.right;b=safe.bottom;
            }
            if(insets!=null&&android.os.Build.VERSION.SDK_INT>=28&&insets.getDisplayCutout()!=null){
                DisplayCutout cut=insets.getDisplayCutout();
                l=Math.max(l,cut.getSafeInsetLeft());r=Math.max(r,cut.getSafeInsetRight());
                t=Math.max(t,cut.getSafeInsetTop());b=Math.max(b,cut.getSafeInsetBottom());
            }
            touch.layout(getWidth(),getHeight(),getResources().getDisplayMetrics().density,l,t,r,b);
            invalidate();
        }
        @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
            positionControls(getRootWindowInsets());
        }
        @Override public WindowInsets onApplyWindowInsets(WindowInsets insets){
            positionControls(insets);
            return super.onApplyWindowInsets(insets);
        }
        @Override protected void onConfigurationChanged(android.content.res.Configuration config){
            super.onConfigurationChanged(config);
            positionControls(getRootWindowInsets());
        }
        @Override public boolean onTouchEvent(MotionEvent event){
            if(cinema||display==null)return true;
            if(event.getActionMasked()==MotionEvent.ACTION_DOWN){
                touch.visible=true;invalidate();
            }
            if(touch.editing){touch.edit(event);invalidate();return true;}
            if(screen==GAME){
                if(touch.vibrate&&(event.getActionMasked()==MotionEvent.ACTION_DOWN||
                        event.getActionMasked()==MotionEvent.ACTION_POINTER_DOWN))
                    performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
                if(f.gulf!=null?touch.drive(f.gulf.team[0],event):touch.combat(f,event))pause();
                return true;
            }
            int target=touch.menu(this,event);
            if(target==TouchPad.NO_HIT)return true;
            if(target==TouchPad.LEVEL){difficulty(1);return true;}
            if(target==TouchPad.BACK){back();return true;}
            if(screen==HOME)menuDevice=TouchPad.DEVICE;
            if(screen==PAUSE&&disconnected&&target!=3){
                if(crew.ids[0]==Crew.NONE)crew.ids[0]=TouchPad.DEVICE;
                disconnected=crew.vacancy()>=0;
                if(disconnected)return true;
            }
            if(target==TouchPad.ACCEPT){confirm();return true;}
            if(screen==ROSTER){
                pick(0,target-crew.picks[0].ordinal());
            }else if(screen==SELECT){
                choice=target;audio.play(Audio.MOVE);
            }else{
                choice=target;
                if(screen==GUIDE)lastInput="TOUCH";
                confirm();
            }
            invalidate();return true;
        }
        private void usePad(){
            if(touch.visible){touch.clear();touch.visible=false;invalidate();}
        }
        void stick(MotionEvent e){
            if(display==null)return;
            // A TV may batch a short D-pad tap together with its release.
            if(screen!=GAME&&screen!=INTRO){
                for(int i=0;i<e.getHistorySize();i++){
                    axis(e,Pad.axis(e.getHistoricalAxisValue(MotionEvent.AXIS_X,i),e.getHistoricalAxisValue(MotionEvent.AXIS_HAT_X,i)),
                        Pad.axis(e.getHistoricalAxisValue(MotionEvent.AXIS_Y,i),e.getHistoricalAxisValue(MotionEvent.AXIS_HAT_Y,i)));
                }
            }
            int slot=crew.seat(e.getDeviceId());
            if(screen==GAME&&slot>=0){
                float l=Math.max(e.getAxisValue(MotionEvent.AXIS_LTRIGGER),e.getAxisValue(MotionEvent.AXIS_BRAKE));
                float r=Math.max(e.getAxisValue(MotionEvent.AXIS_RTRIGGER),e.getAxisValue(MotionEvent.AXIS_GAS));
                if(slot==0&&(l>.65f||r>.65f))usePad();
                if(f.gulf!=null)crew.input[slot].roadTrigger(r);
                else crew.input[slot].triggers(f.team[slot],l,r);
            }
            axis(e,Pad.axis(e.getAxisValue(MotionEvent.AXIS_X),e.getAxisValue(MotionEvent.AXIS_HAT_X)),
                Pad.axis(e.getAxisValue(MotionEvent.AXIS_Y),e.getAxisValue(MotionEvent.AXIS_HAT_Y)));
        }
        private void axis(MotionEvent e,float x,float y){
            int seat=crew.seat(e.getDeviceId());
            if((seat==0||screen==HOME)&&(Math.abs(x)>.4f||Math.abs(y)>.4f))usePad();
            if(screen==GAME||screen==INTRO){
                if(seat>=0){crew.input[seat].x=x;crew.input[seat].y=y;}
                return;
            }
            if(screen==ROSTER){
                invalidate();
                if(seat<0)return;
                Crew.Input pad=crew.input[seat];
                if(Math.abs(x)<.3f)pad.latch=0;
                else if(pad.latch==0&&Math.abs(x)>.55f){pad.latch=x>0?1:-1;pick(seat,pad.latch);}
                return;
            }
            if(Math.abs(y)<.3f)latch=0;
            else if(latch==0&&Math.abs(y)>.55f){latch=y>0?1:-1;moveCursor(latch);}
        }
        boolean key(KeyEvent e){
            InputDevice device=e.getDevice();
            boolean sony=device!=null&&(device.getVendorId()==0x054c||device.getName().contains("DualSense")||device.getName().equals("Wireless Controller"));
            int k=Pad.normalize(e.getKeyCode(),e.getScanCode(),legacy&&sony);
            boolean pressed=e.getAction()==ACTION_DOWN;
            if(touch.editing){if(pressed)back();return true;}
            if(k==KEYCODE_VOLUME_DOWN||k==KEYCODE_VOLUME_UP||k==KEYCODE_VOLUME_MUTE||k==KEYCODE_HOME)return false;
            if(display==null)return true;
            if(pressed&&e.getRepeatCount()>0)return true;
            int id=e.getDeviceId(),seat=crew.seat(id);
            boolean accept=k==KEYCODE_BUTTON_A||k==KEYCODE_ENTER||k==KEYCODE_DPAD_CENTER||k==KEYCODE_BUTTON_START;
            if(pressed&&screen==HOME)menuDevice=id;
            if(pressed&&(accept||Pad.action(k)!=0||k==KEYCODE_ESCAPE||k==KEYCODE_MENU||
                    (f.gulf!=null&&(k==KEYCODE_SHIFT_LEFT||k==KEYCODE_SHIFT_RIGHT))||k==KEYCODE_W||k==KEYCODE_A||k==KEYCODE_S||k==KEYCODE_D||
                    (k>=KEYCODE_DPAD_UP&&k<=KEYCODE_DPAD_RIGHT)||k==KEYCODE_P||k==KEYCODE_BUTTON_B)){
                // An unassigned pad can take over P1 in play. In the roster it still joins as P2.
                if(seat<0&&crew.ids[0]==TouchPad.DEVICE&&(screen==GAME||screen==INTRO||screen==PAUSE)){
                    crew.ids[0]=id;seat=0;
                }
                if(seat==0||screen==HOME)usePad();
            }
            if((screen==GAME||screen==INTRO)&&seat<0&&k!=KEYCODE_ESCAPE&&k!=KEYCODE_BACK)return true;
            if(disconnected&&screen!=HOME&&screen!=RESULT){
                if(pressed&&accept&&seat<0&&crew.vacancy()>=0){
                    crew.ids[crew.vacancy()]=id;disconnected=crew.vacancy()>=0;
                    if(!disconnected&&screen==PAUSE)change(GAME);
                    return true;
                }
                if(screen==PAUSE&&pressed&&(k==KEYCODE_BACK||k==KEYCODE_ESCAPE)){change(HOME);return true;}
                if(screen==PAUSE)return true;
            }
            if(screen==ROSTER){
                invalidate();
                if(!pressed)return true;
                if(seat<0){
                    if(accept&&crew.join(id)){screenAge=0;audio.play(Audio.CONFIRM);}
                    return true;
                }
                if(k==KEYCODE_DPAD_LEFT||k==KEYCODE_A){pick(seat,-1);return true;}
                if(k==KEYCODE_DPAD_RIGHT||k==KEYCODE_D){pick(seat,1);return true;}
                if(seat>0){
                    if(k==KEYCODE_BACK||k==KEYCODE_BUTTON_B)crew.leave(seat);
                    return true;
                }
            }
            if(pressed){
                if(screen==GUIDE)lastInput=keyCodeToString(k).replace("KEYCODE_","");
                if(screen==RESULT&&screenAge<24)return true;
            }
            if(k==KEYCODE_BACK||k==KEYCODE_ESCAPE){if(pressed)back();return true;}
            if(k==KEYCODE_BUTTON_START||k==KEYCODE_P||k==KEYCODE_MENU){
                if(pressed){if(screen==GAME)pause();else if(screen==PAUSE)change(GAME);else if(screen==GUIDE)back();else confirm();}
                return true;
            }
            if(screen!=GAME){
                if(!pressed)return true;
                if(k==KEYCODE_BUTTON_B){back();return true;}
                if(k==KEYCODE_ENTER||k==KEYCODE_DPAD_CENTER||k==KEYCODE_BUTTON_A||k==KEYCODE_SPACE){confirm();return true;}
                if(screen==INTRO)return true;
                if(screen==ROSTER)return true;
                if(screen==SELECT&&!trainingMode&&choice==0){
                    if(k==KEYCODE_DPAD_RIGHT||k==KEYCODE_D)difficulty(1);
                    if(k==KEYCODE_DPAD_LEFT||k==KEYCODE_A)difficulty(-1);
                }
                if(k==KEYCODE_DPAD_UP||k==KEYCODE_W)moveCursor(-1);
                if(k==KEYCODE_DPAD_DOWN||k==KEYCODE_S)moveCursor(1);
                return true;
            }
            if(seat>=0){
                if(f.gulf!=null)crew.input[seat].roadKey(f.team[seat],k,pressed);
                else crew.input[seat].key(f.team[seat],k,pressed);
            }
            return true;
        }
        private void result(){
            if(f.bossPractice){record=false;change(RESULT);return;}
            int award=f.medals()<<(3*f.district.ordinal());
            if((medals|award)!=medals){
                medals|=award;prefs.edit().putInt("districtMedals",medals).apply();
            }
            record=f.won&&f.score>high;
            if(f.won){
                SharedPreferences.Editor editor=prefs.edit();
                if(saveSlot!=null){
                    editor.remove(saveSlot);
                    if(stage+1<District.ALL.length){
                        String parcel="next."+slot(stage+1);
                        if(f.parcel()==0)editor.remove(parcel);else editor.putInt(parcel,f.parcel());
                    }
                }
                editor.putInt("lastRoute",Math.min(stage+1,District.ALL.length-1));
                if(record){high=f.score;editor.putInt(stageKey(),high);}
                cleared|=1<<stage;
                if(f.contract())contracts|=1<<stage;
                editor.putInt("cleared",cleared).putInt("contracts",contracts);
                for(int i=0;i<f.players;i++){
                    int idx=stage*4+f.team[i].hero.ordinal();
                    if(f.score>records[idx]){records[idx]=f.score;editor.putInt(rankKey(idx),f.score);}
                }
                if(f.score>best[f.hero.ordinal()]){
                    best[f.hero.ordinal()]=f.score;editor.putInt(f.hero.scoreKey,f.score);
                }
                editor.apply();
            }
            change(RESULT);
        }
        private void challenge(){
            reveal=84;audio.tracks.accent(340);syncMusic();audio.play(Audio.ALERT);
        }
        void tick(){
            if(screen!=GAME||screenAge==0)gainAge=dodgeAge=counterAge=0;
            int before=f.score, parry=f.parries,dodge=f.dodges,collected=f.secured;
            advanceArena();
            if(screen==GAME&&collected==0&&f.secured>=Fight.COOL)audio.play(Audio.CONFIRM,f.moduleX,1.17f);
            if(screen==GAME&&f.checkpoint>persisted&&saveSlot!=null)checkpoint();
            if(screen!=GAME||reveal>0)return;
            if(gainAge>0)--gainAge;
            if(dodgeAge>0)--dodgeAge;
            if(counterAge>0)--counterAge;
            if(f.score>before&&f.breakup.age==0){
                gain=(gainAge>22?gain:0)+f.score-before;gainAge=34;
                gainX=f.gulf==null?f.x+f.face*57:f.gulf.team[0].x+93;
                gainY=f.gulf==null?f.y-f.z-225*f.hero.scale:f.gulf.team[0].y-f.gulf.team[0].z-146;
            }
            if(f.parries>parry)counterAge=24;
            if(f.dodges>dodge)dodgeAge=24;
        }
        private void advanceArena(){
            animation++;screenAge++;
            if(screen==INTRO&&screenAge==1&&f.carry!=0)audio.play(Audio.FULL,640,1.13f);
            if(screen==INTRO&&screenAge>=(f.enhanced()||f.gulf!=null?270:96)){change(GAME);return;}
            if(screen!=GAME)return;
            if(reveal>0){reveal--;return;}
            if(shake&&(screenAge&1)==1&&(f.gulf!=null?f.gulf.finish>0&&f.gulf.finish<21:
                    f.breakup.age>0&&f.breakup.age<16))return;
            int calls=f.callSerial;
            if(f.gulf!=null){
                boolean boss=f.gulf.boss!=null;
                for(int i=0;i<f.players;i++){
                    Gulf.Driver p=f.gulf.team[i];
                    if(i==0&&touch.visible)touch.applyRoad(p);
                    else crew.input[i].drive(p);
                }
                f.step();
                if(audio.enabled&&calls!=f.callSerial)audio.tracks.call(f.callId);
                Gulf road=f.gulf;
                if(road.finish>0)audio.explosion(f.breakup);
                for(Gulf.Driver d:road.team)if(d.hurt==12||f.breakup.age==Breakup.CORE&&d.hp>0)
                    rumble(d.seat,d.hp==0||road.finish>0?3:2);
                if(!boss&&road.boss!=null)challenge();
                if(road.carrierBeat==128)audio.tracks.accent(470);
                float pressure=road.boss==null?.08f+road.section*.1f:.27f+road.boss.phase*.23f;
                for(Gulf.Driver d:road.team)if(d.hp>0&&d.hp<30){pressure+=.16f;break;}
                if(road.boss!=null)pressure=Math.max(pressure,.24f+.76f*(1-road.boss.hp/road.boss.max));
                if(road.carrierBeat>0)pressure=Math.max(pressure,.85f);
                audio.tracks.intensity(road.finish>0?0:pressure);
                if(f.won||f.lost)result();
                return;
            }
            for(int i=0;i<f.players;i++){
                if(i==0&&touch.visible)touch.apply(f);
                else crew.input[i].apply(f.team[i]);
            }
            int links=f.linkSound,boxes=f.crateSound;
            int prize=f.prize;
            int hits=f.hitSound,hurt=f.damageSound,power=f.specialSound,wave=f.wave;
            int previousStorm=f.storm,marketSound=f.street==null?0:f.street.serial;
            boolean traveling=f.travel,activeTick=f.freeze==0;
            int guards=f.guards,parries=f.parries,kos=f.defeated,meter=f.power;
            Bazaar.Contacts events=f.street==null?null:f.street.contacts;
            if(events!=null)events.begin(f);
            f.step();
            if(events!=null)audio.contacts(f,events);
            if(audio.enabled&&calls!=f.callSerial)audio.tracks.call(f.callId);
            if(f.street!=null&&f.street.serial!=marketSound&&f.street.sound>0)
                audio.play(Audio.CLIPS.length+Gulf.SOUNDS.length+f.street.sound-1,f.street.pan,1);
            if(f.district==District.RELAY&&f.storm>previousStorm){
                if(f.discharge()==151)audio.play(Audio.ALERT,640,1.1f);
                if(f.discharge()==210)audio.play(Audio.QUAKE,640,1.26f);
            }
            if(activeTick){
                audio.explosion(f.breakup);
                if(f.breakup.age==Breakup.CORE)for(int i=0;i<f.players;i++)rumble(i,3);
            }
            if(prize>1&&f.prize==0&&!f.travel)audio.play(Audio.CONFIRM,f.crateX,1.2f);
            if(boxes!=f.crateSound)audio.play(f.crateHits==2?Audio.GATE:Audio.GUARD,f.crateX,1.19f);
            if(links!=f.linkSound){
                audio.play(Audio.FULL,f.x,.78f);

            }
            for(int i=0;i<f.players;i++){
                Fight h=f.team[i];
                if(h.fxTicks==11&&activeTick){
                    rumble(i,h.chargedHit||h.linked?3:h.action==Fight.KICK?2:h.chain>1?1:0);
                    if(events==null&&i>0)audio.play(h.action==Fight.PUNCH?Audio.HIT:Audio.KICK,h.fx,h.impactPitch());
                }
                if(events==null&&i>0&&activeTick&&h.action==Fight.BURST&&h.age==0)audio.play(Audio.SPECIAL+h.hero.ordinal(),h.x,1);
            }
            if(traveling!=f.travel)report();
            if(activeTick&&!f.travel){
                if(f.age==2&&(f.action==Fight.DASH||f.action==Fight.LEAP||f.action==Fight.KICK||f.action==Fight.PUNCH))
                    audio.play(Audio.AIR,f.x,f.action==Fight.PUNCH?1.3f:.87f);
                for(Fight.Enemy e:f.foes)if(e.hp>0){
                    if(f.sundae()&&e.state==Fight.ENTRY&&e.age==e.wind-1)
                        audio.play(e.boss?Audio.QUAKE:Audio.GUARD,e.x,e.boss?.8f:1.3f);
                    if(e.state==Fight.WINDUP&&e.age==0)audio.play(Audio.ALERT,e.x,e.armored?.75f:1.2f);
                    if(e.pattern==Fight.SHOCK&&e.state==Fight.STRIKE&&e.age==7)audio.play(Audio.QUAKE,e.x,1);
                }
            }
            if(events==null&&hits!=f.hitSound)audio.play(f.action==Fight.PUNCH?Audio.HIT:Audio.KICK,f.fx,f.impactPitch());
            if(kos!=f.defeated)audio.play(Audio.KO,f.fx,1);
            if(events==null&&hurt!=f.damageSound)audio.play(Audio.DAMAGE,f.x,1);
            if(events==null&&power!=f.specialSound)audio.play(Audio.SPECIAL+f.hero.ordinal(),f.x,1);
            if(events==null&&guards!=f.guards)audio.play(Audio.GUARD);
            if(events==null&&parries!=f.parries)audio.play(Audio.PARRY);
            if(meter<100&&f.power==100)audio.play(Audio.FULL);
            else if(!traveling&&f.travel)audio.play(Audio.GATE);
            if(wave!=f.wave){
                if(f.bossWave())challenge();else syncMusic();
            }
            float level=0;
            if(!f.practice&&!f.travel){
                level=.02f+(f.wave>=3?.08f:0);
                for(Fight.Enemy e:f.foes)if(e.state==Fight.WINDUP||e.state==Fight.STRIKE)level+=.075f;
                for(int i=0;i<f.players;i++){
                    Fight h=f.team[i];
                    if(h.health>0&&h.health*10<h.hero.hp*3){level+=.12f;break;}
                }
                if(f.bossWave()){
                    int phase=Sundae.phase(f.foes[0]);
                    level+=phase==3?.56f:phase==2?.27f:.09f;
                }
            }
            if(f.bossWave()&&f.foes[0].hp>0&&f.foes[0].max>0)
                level=Math.max(level,.16f+.84f*(1-f.foes[0].hp/(float)f.foes[0].max));
            audio.tracks.intensity(f.breakup.age==0?level:0);
            if(f.won||f.lost)result();
        }
        @Override public void doFrame(long now){
            if(!active)return;
            if(cinema||display==null)return;
            int steps=pacing.advance(now,screen==GAME);
            pacing.drawing(System.nanoTime()-now,screen==GAME);
            for(int i=0;i<steps;i++)tick();
            // Animate the title at half cadence. Other menus can settle after the entry motion.
            if(steps>0&&(screen==GAME||screen==INTRO||screenAge<=24||
                    screen==PAUSE||screen==SELECT||screen==GUIDE||shake&&screen==HOME&&(animation&1)==0))invalidate();
            Choreographer.getInstance().postFrameCallback(this);
        }
        @Override protected void onDraw(Canvas canvas){
            if(display==null){
                canvas.drawColor(0xff0b1022);
                if(!cinema)canvas.drawText("LOADING…",getWidth()/2f,getHeight()/2f,loading);
                return;
            }
            if(touch.editing){touch.editor(canvas,f);return;}
            if(getWidth()*9!=getHeight()*16)canvas.drawColor(Color.BLACK);
            canvas.save();canvas.translate(touch.left,touch.offsetY(screen));
            canvas.scale(touch.scale,touch.scale);canvas.clipRect(0,0,1280,720);display.draw(canvas);canvas.restore();
            if(screen==GAME&&touch.visible)touch.draw(canvas,f);
        }
    }
}
