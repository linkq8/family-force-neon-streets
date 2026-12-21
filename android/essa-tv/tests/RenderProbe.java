package com.familyforce.essa.tv;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.content.res.AssetManager;
import android.graphics.*;
import android.os.Looper;
import android.media.AudioTrack;
import android.media.ImageReader;
import android.media.Image;
import android.hardware.HardwareBuffer;
import java.io.*;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.concurrent.locks.LockSupport;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Process;

/** Emulator-only harness. Exercises the renderer without building or installing a package. */
public class RenderProbe {
    static final String ROOT="/data/local/tmp/ff-";
    static void capture(EssaActivity.Arena view,String name)throws Exception{
        Bitmap b=Bitmap.createBitmap(1280,720,Bitmap.Config.ARGB_8888);
        view.onDraw(new Canvas(b));
        try(FileOutputStream os=new FileOutputStream(ROOT+name+".png")){
            if(!b.compress(Bitmap.CompressFormat.PNG,95,os))throw new IOException(name);
        }
        b.recycle();
        System.out.println("captured "+name);
    }
    // Separate reference pass with actors off camera. No production flag,
    // no extra simulation ticks. Keep the ordinary four-player frames too.
    static void scenery(EssaActivity.Arena view)throws Exception{
        Fight f=view.f;
        float[] x=new float[f.players+f.foes.length];
        for(int i=0;i<f.players;i++){x[i]=f.team[i].x;f.team[i].x=-1800;}
        for(int i=0;i<f.foes.length;i++){x[f.players+i]=f.foes[i].x;f.foes[i].x=-1800;}
        int seats=f.players;
        int[] hp=new int[f.foes.length];
        for(int i=0;i<hp.length;i++){hp[i]=f.foes[i].hp;f.foes[i].hp=0;}
        f.players=1; // Suppress the arrows for offscreen seats.
        try{capture(view,"layout"+f.wave);}
        finally{
            f.players=seats;
            for(int i=0;i<hp.length;i++)f.foes[i].hp=hp[i];
            for(int i=0;i<f.players;i++)f.team[i].x=x[i];
            for(int i=0;i<f.foes.length;i++)f.foes[i].x=x[f.players+i];
        }
    }
    // HardwareRenderer normally queues frames to RenderThread. Consume buffers
    // on a separate thread and time the delivered images, not just submissions.
    static void measure(EssaActivity.Arena v,int count,int frames)throws Exception{
        v.crew.reset(1,Hero.ADAM);
        for(int i=1;i<count;i++)v.crew.join(1+i);
        v.f.lineup(v.crew.picks,v.crew.size);v.display.load(District.MARKET);
        v.f.start(true);v.screen=EssaActivity.Arena.GAME;
        if(count>0)v.audio.music("stage_market");else v.audio.stop();
        RenderNode root=new RenderNode("market");
        root.setPosition(0,0,1280,720);
        HardwareRenderer renderer=new HardwareRenderer();
        HandlerThread receiver=new HandlerThread("Image consumer",Process.THREAD_PRIORITY_DISPLAY);
        receiver.start();
        try(ImageReader framesOut=ImageReader.newInstance(1280,720,PixelFormat.RGBA_8888,4,
                HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE|HardwareBuffer.USAGE_GPU_COLOR_OUTPUT)){
            final int warm=90;
            final long[] arrival=new long[frames+warm];
            java.util.concurrent.atomic.AtomicInteger received=new java.util.concurrent.atomic.AtomicInteger();
            framesOut.setOnImageAvailableListener(reader->{
                try(Image image=reader.acquireNextImage()){
                    if(image!=null){
                        int index=received.get();
                        arrival[index]=System.nanoTime();
                        received.incrementAndGet();
                    }
                }
            },new Handler(receiver.getLooper()));
            renderer.setSurface(framesOut.getSurface());renderer.setContentRoot(root);
            renderer.setOpaque(true);renderer.start();
            int light=0,busy=0,skipped=0,initial=0;
            long[] draw=new long[frames];
            v.pacing.reset();
            long deadline=System.nanoTime();
            int startIndex=0;
            for(int i=-warm;i<frames;i++){
                long start;
                while((start=System.nanoTime())<deadline)LockSupport.parkNanos(deadline-start);
                if(i==0){initial=v.audio.tracks.underruns();startIndex=received.get();}
                if(count>0){
                    if(i%72==0)for(int k=0;k<count;k++)v.f.team[k].press(Fight.QUICK);
                    if(i==frames/2)v.audio.music("boss");
                    int steps=v.pacing.advance(start,true);
                    for(int k=0;k<steps;k++)v.tick();
                    if(i>=0&&v.pacing.lighter)light++;
                    if(i>=0&&v.pacing.busy)busy++;
                }
                Canvas c=root.beginRecording();
                if(count==0)c.drawColor((i&1)==0?Color.BLUE:Color.BLACK);else v.onDraw(c);
                root.endRecording();
                if(i>=0)draw[i]=System.nanoTime()-start;
                int status=renderer.createRenderRequest().syncAndDraw();
                if((status&~9)!=0)throw new AssertionError("render status "+status);
                if((status&8)!=0)skipped++;
                deadline=Math.max(start,deadline+16666667);
            }
            for(int j=0;j<100&&received.get()<frames+warm-skipped;j++)Thread.sleep(10);
            int n=received.get(),miss=frames+warm-n;
            if(n-startIndex<2)throw new AssertionError("no buffers");
            long[] gaps=new long[n-startIndex-1];int longFrames=0;
            for(int i=0;i<gaps.length;i++){
                gaps[i]=arrival[startIndex+i+1]-arrival[startIndex+i];
                if(gaps[i]>25000000)longFrames++;
            }
            long duration=arrival[n-1]-arrival[startIndex];
            Arrays.sort(draw);Arrays.sort(gaps);
            System.out.printf(java.util.Locale.US,"GPU %dP frames=%d delivered=%d fps=%.2f gapP50=%.2fms gapP95=%.2fms gapP99=%.2fms worst=%.2fms over25=%d drawP95=%.2fms missing=%d%n",count,frames,n-startIndex,1e9*gaps.length/duration,gaps[gaps.length/2]/1e6,gaps[gaps.length*95/100]/1e6,gaps[gaps.length*99/100]/1e6,gaps[gaps.length-1]/1e6,longFrames,draw[frames*95/100]/1e6,miss);
            System.out.println("dropped="+skipped+" light="+light+" busy="+busy+" audioUnderruns="+(v.audio.tracks.underruns()-initial));
            framesOut.setOnImageAvailableListener(null,null);
        }finally{renderer.destroy();receiver.quitSafely();receiver.join();}
    }
    static AudioTrack awaitOutput(StageMusic engine,AudioTrack previous)throws Exception{
        java.lang.reflect.Field f=StageMusic.class.getDeclaredField("sink");f.setAccessible(true);
        for(int i=0;i<300;i++){
            AudioTrack output=(AudioTrack)f.get(engine);
            if(output!=null&&output!=previous&&output.getPlayState()==AudioTrack.PLAYSTATE_PLAYING
                &&output.getPlaybackHeadPosition()>4800)return output;
            Thread.sleep(50);
        }
        throw new AssertionError("no audio output");
    }
    static void recover(EssaActivity.Audio audio)throws Exception{
        // Invalidate only the probe's own sink. Do not restart a system service.
        audio.music("stage_market");
        AudioTrack old=awaitOutput(audio.tracks,null);
        old.release();
        AudioTrack fresh=awaitOutput(audio.tracks,old);
        int start=fresh.getPlaybackHeadPosition();
        audio.play(EssaActivity.Audio.HIT);Thread.sleep(300);
        int end=fresh.getPlaybackHeadPosition();
        if(end<=start)throw new AssertionError("stalled output");
        System.out.println("PASS playback recovery "+start+" -> "+end);
    }
    private static void play(Context context,EssaActivity.Arena view)throws Exception{
        int type=android.view.WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        Context shell=context.createPackageContext("com.android.shell",0);
        android.view.Display display=shell.getSystemService(android.hardware.display.DisplayManager.class).getDisplay(0);
        Context window=shell.createWindowContext(display,type,null);
        android.view.WindowManager wm=window.getSystemService(android.view.WindowManager.class);
        android.widget.FrameLayout panel=new android.widget.FrameLayout(window){
            @Override public boolean dispatchKeyEvent(android.view.KeyEvent e){
                return view.key(e)||super.dispatchKeyEvent(e);
            }
            @Override public boolean dispatchGenericMotionEvent(android.view.MotionEvent e){
                if(e.isFromSource(android.view.InputDevice.SOURCE_JOYSTICK)){view.stick(e);return true;}
                return super.dispatchGenericMotionEvent(e);
            }
        };
        panel.addView(view,new android.widget.FrameLayout.LayoutParams(-1,-1));
        android.view.WindowManager.LayoutParams lp=new android.view.WindowManager.LayoutParams(-1,-1,type,
            android.view.WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|
            android.view.WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED|
            android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,PixelFormat.OPAQUE);
        lp.packageName=shell.getPackageName();lp.setTitle("Family Force • Runtime 44");
        lp.preferredRefreshRate=60;lp.setFitInsetsTypes(0);
        wm.addView(panel,lp);view.requestFocus();view.resume();
        System.out.println("READY campaign21");
        Looper.loop();
    }
    static void campaign(EssaActivity.Arena v,int players)throws Exception{
        v.resume();v.touch.visible=false;
        v.crew.reset(-1,players==1?Hero.SHAIKHA:Hero.ESSA);
        for(int i=1;i<players;i++)if(!v.crew.join(24+i))throw new AssertionError("join");
        v.screen=EssaActivity.Arena.SELECT;v.stage=v.choice=0;
        int cleared=0,expected=0;
        for(int i=0;i<9;i++){
            if(i>0)for(int n=0;n<27;n++)v.tick();
            MarketProbe.tap(v,66);
            if(v.screen!=EssaActivity.Arena.INTRO||v.stage!=i||v.f.players!=players)throw new AssertionError("stage "+i+" "+v.stage+" "+v.screen);
            if(i>0&&!v.bridge)throw new AssertionError("missing transfer");
            if(v.f.carry!=(expected&7)||v.f.sourceSeat!=(expected>>>3)||
                    v.prefs.getInt("next."+v.saveSlot,0)!=0)
                throw new AssertionError("award consumption "+i);
            System.out.println("TRANSFER "+i+" award="+v.f.carry+" seat="+v.f.sourceSeat);
            for(int n=0;n<30;n++)v.tick();
            if(players==1&&i>0)capture(v,"bridge-"+i);
            MarketProbe.tap(v,66);
            boolean core=false,entered=false;
            for(int n=0;v.screen==EssaActivity.Arena.GAME&&n<16000;n++){
                if(v.f.gulf!=null){if(n%6==0)GulfTest.drive(v.f.gulf,v.crew);}
                else MarketProbe.drive(v);
                v.tick();
                if(n==142&&players==4)capture(v,"team-"+i);
                if(!entered&&v.f.checkpoint>0&&!v.f.won){
                    if(v.prefs.getString(v.saveSlot,"").isEmpty())throw new AssertionError("missing save");
                    entered=true;
                }
                if(v.f.breakup.age==47&&!core){
                    if(players==1)capture(v,"chain-"+i);
                    core=true;
                }
            }
            System.out.println("TOUR "+players+"P "+v.f.district+" won="+v.f.won+" kills="+v.f.defeated+" grade="+v.f.grade()+" score="+v.f.score);
            if(!v.f.won||!core||!entered||v.screen!=EssaActivity.Arena.RESULT||!v.prefs.getString(v.saveSlot,"").isEmpty())
                throw new AssertionError("completion "+i+" "+v.f.won+" "+core+" "+entered);
            for(int seat=0;seat<players;seat++){
                if(v.records[i*4+v.f.team[seat].hero.ordinal()]!=v.f.score)throw new AssertionError("personal best");
            }
            expected=v.f.parcel();
            if(i<8&&v.prefs.getInt("next."+v.slot(i+1),0)!=expected)
                throw new AssertionError("pending award "+i);
            if(v.unlocked()!=(i==8))throw new AssertionError("early difficulty");
            if(i==7||i==8)capture(v,"rank-"+players+"-"+i);
            cleared++;
        }
        v.screen=EssaActivity.Arena.GUIDE;v.previous=EssaActivity.Arena.HOME;v.choice=6;v.screenAge=60;
        String normal=v.slot(0);
        for(int k=0;k<4&&!v.expert;k++)MarketProbe.tap(v,66);
        if(!v.expert||normal.equals(v.slot(0))||v.records[v.f.hero.ordinal()]!=0)throw new AssertionError("expert isolation");
        capture(v,"expert-"+players);
        v.screen=EssaActivity.Arena.SELECT;v.choice=2;v.screenAge=60;
        capture(v,"select-"+players);
        System.out.println("PASS unlock, personal stage records and separate expert progression");
        System.out.println("PASS "+cleared+" stages, eight bridges and saved routes "+players+"P");
    }
    static void update()throws Exception{
        org.json.JSONArray releases=new org.json.JSONArray(new String(java.nio.file.Files.readAllBytes(
            java.nio.file.Paths.get(ROOT+"releases.json")),java.nio.charset.StandardCharsets.UTF_8));
        String latest="2.7.0";
        for(String v:new String[]{"1.0.0","2.2.0","2.3.0","2.3.1","2.4.0","2.5.0","2.5.1","2.6.0","2.6.1","2.7.0","2.7.1"}){
            com.familyforce.updates.ReleasePolicy.Candidate c=com.familyforce.updates.ReleasePolicy.choose(releases,v,null);
            boolean old=com.familyforce.updates.ReleasePolicy.compare(latest,v)>0;
            if(old!=(c!=null)||old&&(!c.version.equals(latest)||c.sha.length()!=64||
                !com.familyforce.updates.ReleasePolicy.allowedDownload(c.url)))throw new AssertionError(v);
            System.out.println("PASS installed "+v+" => "+(old?c.version:"no downgrade"));
        }
    }
    static void run(String[] args)throws Exception{
        Looper.prepareMainLooper();
        if(Typeface.DEFAULT==null)Typeface.class.getMethod("loadPreinstalledSystemFontMap").invoke(null);
        Class<?> t=Class.forName("android.app.ActivityThread");
        Object at=t.getMethod("systemMain").invoke(null);
        Context context=(Context)t.getMethod("getSystemContext").invoke(at);
        AssetManager assets=AssetManager.class.getConstructor().newInstance();
        int id=(int)AssetManager.class.getMethod("addAssetPath",String.class).invoke(assets,ROOT+"data.zip");
        if(id==0)throw new IOException("asset container");
        if(args[0].equals("intro")){new IntroProbe().run(context,assets);return;}
        if(args[0].equals("sound")){
            EssaActivity.Audio audio=new EssaActivity.Audio(assets);
            try{
                recover(audio);
                AudioTrack before=awaitOutput(audio.tracks,null);
                int start=before.getPlaybackHeadPosition();
                System.out.println("recording window open");
                long first=System.nanoTime();
                int k=0;
                while(System.nanoTime()-first<40_000_000_000L){
                    if(k%6==0)audio.music(MixBus.SONGS[(k/6)%6]);
                    audio.play(k%18,320+160*(k%5),1);
                    Thread.sleep(280);
                    k++;
                }
                AudioTrack after=awaitOutput(audio.tracks,null);
                if(before==after&&after.getPlaybackHeadPosition()<=start)throw new AssertionError("stalled playback");
                System.out.println("PASS streaming blocks, effects="+k+" outputFrames="+after.getPlaybackHeadPosition()+
                        " underruns="+audio.tracks.underruns()+" sameOutput="+(before==after));
            }finally{audio.release();}
            return;
        }
        java.util.Map<String,Object> saved=new java.util.HashMap<>();
        final boolean interactive=args[0].equals("play");
        if(interactive){
            File previous=new File(ROOT+"session.json");
            if(previous.isFile()&&previous.length()<65536){
                org.json.JSONObject json=new org.json.JSONObject(new String(java.nio.file.Files.readAllBytes(previous.toPath()),
                    java.nio.charset.StandardCharsets.UTF_8));
                for(java.util.Iterator<String> it=json.keys();it.hasNext();){
                    String key=it.next();saved.put(key,json.get(key));
                }
            }
        }
        Object editor=Proxy.newProxyInstance(RenderProbe.class.getClassLoader(),
            new Class[]{SharedPreferences.Editor.class},(o,m,a)->{
                if(m.getName().equals("apply")){
                    if(interactive)System.out.println("FF21-SAVE "+new org.json.JSONObject(saved));
                    return null;
                }
                if(m.getName().equals("remove"))saved.remove(a[0]);
                if(m.getName().startsWith("put"))saved.put((String)a[0],a[1]);
                return o;
            });
        SharedPreferences settings=(SharedPreferences)Proxy.newProxyInstance(RenderProbe.class.getClassLoader(),
            new Class[]{SharedPreferences.class},(o,m,a)->m.getName().equals("edit")?editor:saved.getOrDefault(a[0],a[1]));
        if(args[0].equals("panel")){
            PanelProbe.run(context,assets,settings,args);return;
        }
        EssaActivity.Arena view=new EssaActivity.Arena(new ContextWrapper(context){
            @Override public AssetManager getAssets(){return assets;}
        },settings);
        try{
            view.attach(new Art(assets));view.layout(0,0,1280,720);
            if(args[0].equals("street")){
                view.resume();view.touch.visible=false;
                view.crew.reset(-1,Hero.ESSA);
                for(int i=1;i<4;i++)if(!view.crew.join(24+i))throw new AssertionError("join");
                view.screen=EssaActivity.Arena.SELECT;view.stage=view.choice=0;
                MarketProbe.tap(view,66);
                for(int step=0;step<36;step++)view.tick();
                MarketProbe.tap(view,66);
                int mask=0,layouts=0;
                for(int step=0;step<8000&&view.screen==EssaActivity.Arena.GAME;step++){
                    Fight f=view.f;
                    if(f.street.age>=(f.wave==2?47:2)&&(layouts&(1<<f.wave))==0&&view.reveal==0){
                        scenery(view);layouts|=1<<f.wave;
                    }
                    if(f.street.age>=(f.wave==0?6:f.wave==1?44:62)&&(mask&(1<<f.wave))==0&&view.reveal==0){
                        capture(view,"street"+f.wave);mask|=1<<f.wave;
                    }
                    MarketProbe.drive(view);view.tick();
                }
                if(mask!=15||layouts!=15||!view.f.won)throw new AssertionError("four waves "+mask);
                return;
            }
            if(args[0].equals("tour")){campaign(view,Integer.parseInt(args[1]));return;}
            if(args[0].equals("updater")){update();return;}
            if(interactive){
                if(args.length>1&&!args[1].equals("home"))
                    view.stage=District.valueOf(args[1].toUpperCase(java.util.Locale.ROOT)).ordinal();
                play(context,view);return;
            }
            if(args[0].equals("touch")){TouchProbe.run(view);return;}
            if(args[0].equals("gallery")){
                view.screen=EssaActivity.Arena.GAME;
                Fight f=view.f;
                f.hero=Hero.ESSA;f.district=District.SUNDAE;view.display.load(f.district);f.start(false);
                for(int wave:new int[]{0,4,6}){
                    f.wave=wave;f.scroll=wave*280;for(Fight.Enemy e:f.foes)e.spawn(0,0,0,false,0);f.court.spawn(f);f.noticeTicks=0;
                    for(int i=0;i<94;i++)f.step();
                    capture(view,"court"+wave);
                }
                f.district=District.MARKET;view.display.load(f.district);f.start(false);
                f.noticeTicks=0;f.moving=true;f.x=636;
                for(int i=0;i<24;i++){
                    f.face=i<12?1:-1;f.walk=(i%12)/12f;
                    capture(view,"step"+i);
                }
                return;
            }
            if(args[0].equals("market")){
                Process.setThreadPriority(Process.THREAD_PRIORITY_DISPLAY);
                MarketProbe.run(view,Integer.parseInt(args[1]));
                return;
            }
            if(args[0].equals("flat")){
                Process.setThreadPriority(Process.THREAD_PRIORITY_DISPLAY);
                measure(view,0,Integer.parseInt(args[1]));
                return;
            }
            view.audio.music("menu");
            if(args.length<2){
                view.screenAge=35;capture(view,"home");
                view.crew.reset(1,Hero.ADAM);
                view.screen=EssaActivity.Arena.ROSTER;capture(view,"roster");
                for(int i=1;i<4;i++)view.crew.join(1+i);
                capture(view,"team");
            }
            recover(view.audio);
            Process.setThreadPriority(Process.THREAD_PRIORITY_DISPLAY);
            measure(view,0,Math.min(300,Integer.parseInt(args[0])));
            measure(view,1,Integer.parseInt(args[0]));measure(view,4,Integer.parseInt(args[0]));
            if(args.length<2)capture(view,"play");
        }finally{view.audio.release();}
    }
    public static void main(String[] args){
        try{run(args);System.out.println("PASS renderer");System.exit(0);}
        catch(Throwable ex){ex.printStackTrace();System.exit(1);}
    }
}
