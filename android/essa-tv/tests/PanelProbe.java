package com.familyforce.essa.tv;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.content.res.AssetManager;
import android.graphics.Canvas;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.SystemClock;
import android.os.Trace;
import android.media.AudioTimestamp;
import android.view.*;
import android.widget.FrameLayout;
import java.io.*;
import java.util.*;
import java.util.concurrent.locks.LockSupport;
import static android.view.KeyEvent.*;
import static com.familyforce.essa.tv.EssaActivity.Arena.*;

/** Test only. Android TV emulator window, with the production ViewRoot and vsync. */
final class PanelProbe extends FrameLayout implements Choreographer.FrameCallback {
    static final int LIMIT=21000;
    final int count,flatFrames;
    final boolean sundae,gulf;
    final int destination;
    final EssaActivity.Arena v;
    final long[] sync=new long[LIMIT],start=new long[LIMIT],end=new long[LIMIT],
            draw=new long[LIMIT];
    // Work on the game thread only. GPU submission and display are measured separately.
    final long[] logicNs=new long[LIMIT],recordNs=new long[LIMIT],cpuNs=new long[LIMIT];
    final int[] wave=new int[LIMIT],fx=new int[LIMIT],ticks=new int[LIMIT];
    final Handler handler=new Handler(Looper.getMainLooper());
    final Choreographer choreographer=Choreographer.getInstance();
    int pre=-150,n=-1,mask;
    MarketProbe.Output output;
    long offset;
    final long[] headNs=new long[LIMIT],head=new long[LIMIT],cue=new long[LIMIT],
            stamp=new long[LIMIT],stampNs=new long[LIMIT];
    final AudioTimestamp timestamp=new AudioTimestamp();
    int observed;
    private void beforeDrawing(){
        int i=n;
        if(i<0||draw[i]!=0)return;
        draw[i]=System.nanoTime();
        if(output==null)return;
        try{
            synchronized(output.bus){
                int serial=output.voice.getInt(output.bus);
                if(serial!=observed){
                    cue[i]=output.bus.cueFrame;
                    observed=serial;
                }
            }
            if(output.sink.get(output.engine)!=output.track){output.changes++;return;}
            head[i]=output.track.getPlaybackHeadPosition();
            headNs[i]=System.nanoTime()+offset;
            if(cue[i]!=0&&output.track.getTimestamp(timestamp)){
                stamp[i]=timestamp.framePosition;
                stampNs[i]=timestamp.nanoTime+offset;
            }
        }catch(IllegalAccessException e){throw new AssertionError(e);}
        catch(IllegalStateException disconnected){output.changes++;}
    }
    PanelProbe(Context ctx,AssetManager assets,SharedPreferences prefs,String[] args)throws Exception{
        super(ctx);
        count=Integer.parseInt(args[1]);
        District route=count==0||args.length<3?District.MARKET:District.valueOf(args[2].toUpperCase(Locale.ROOT));
        destination=route.ordinal();
        sundae=route==District.SUNDAE;
        gulf=route.vehicle();
        flatFrames=count==0&&args.length>=3?Integer.parseInt(args[2]):2160;
        if(count>0){
            v=new EssaActivity.Arena(new ContextWrapper(ctx){
                @Override public AssetManager getAssets(){return assets;}
            },prefs){
                @Override public void doFrame(long time){
                    int index=PanelProbe.this.n;
                    if(index<0){super.doFrame(time);return;}
                    long cpu=android.os.Debug.threadCpuTimeNanos(),begin=System.nanoTime();
                    super.doFrame(time);
                    logicNs[index]=System.nanoTime()-begin;
                    cpuNs[index]=android.os.Debug.threadCpuTimeNanos()-cpu;
                }
                @Override protected void onDraw(Canvas canvas){
                    int index=PanelProbe.this.n;
                    if(index<0){super.onDraw(canvas);return;}
                    long cpu=android.os.Debug.threadCpuTimeNanos(),begin=System.nanoTime();
                    super.onDraw(canvas);
                    recordNs[index]=System.nanoTime()-begin;
                    cpuNs[index]+=android.os.Debug.threadCpuTimeNanos()-cpu;
                }
            };
            v.attach(new Art(assets));
            addView(v,new LayoutParams(-1,-1));
        }else v=null;
    }
    static void run(Context ctx,AssetManager assets,SharedPreferences prefs,String[] args)throws Exception{
        Process.setThreadPriority(Process.THREAD_PRIORITY_DISPLAY);
        int type=WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        Context shell=ctx.createPackageContext("com.android.shell",0);
        Display screen=shell.getSystemService(android.hardware.display.DisplayManager.class).getDisplay(0);
        Context window=shell.createWindowContext(screen,type,null);
        WindowManager wm=window.getSystemService(WindowManager.class);
        PanelProbe panel=new PanelProbe(window,assets,prefs,args);
        WindowManager.LayoutParams lp=new WindowManager.LayoutParams(-1,-1,type,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED|
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,PixelFormat.OPAQUE);
        lp.packageName=shell.getPackageName();
        lp.setTitle("FFMarketPanel");
        lp.preferredRefreshRate=60;
        lp.setFitInsetsTypes(0);
        wm.addView(panel,lp);
        // Parent display lists can be reused while children redraw. Observe
        // the window traversal itself, independently of parent dispatchDraw.
        panel.getViewTreeObserver().addOnDrawListener(panel::beforeDrawing);
        panel.choreographer.postFrameCallback(panel);
        if(panel.v!=null)panel.v.resume();
        panel.handler.postDelayed(()->{System.err.println("probe timeout");System.exit(2);},350000);
        Looper.loop();
    }
    @Override protected void dispatchDraw(Canvas c){
        if(v==null)c.drawColor(((n+pre)&1)==0?0xff101428:0xff141830);
        else super.dispatchDraw(c);
    }
    @Override public void doFrame(long time){
        try{
            if(pre<0){
                if(pre==-80){
                    System.out.println("PANEL "+getWidth()+"x"+getHeight()+" gpu="+isHardwareAccelerated()+" hz="+getDisplay().getRefreshRate());
                    if(!isHardwareAccelerated()||getWidth()!=1280||getHeight()!=720)throw new AssertionError("window geometry");
                }
                if(v!=null){
                    if(pre==-100)MarketProbe.tap(v,KEYCODE_BUTTON_A);
                    if(pre==-80){
                        MarketProbe.tap(v,KEYCODE_DPAD_RIGHT);
                        for(int k=1;k<count;k++)if(!v.crew.join(30+k))throw new AssertionError("join");
                    }
                    if(pre==-45)MarketProbe.tap(v,KEYCODE_BUTTON_A);
                    if(pre>=-32&&pre< -32+destination*3&&(pre+32)%3==0)MarketProbe.tap(v,KEYCODE_DPAD_DOWN);
                }else invalidate();
                pre++;choreographer.postFrameCallback(this);return;
            }
            if(n<0){
                if(v!=null){
                    MarketProbe.tap(v,KEYCODE_BUTTON_A);
                    if(v.stage!=destination||v.screen!=INTRO||v.f.district!=District.ALL[destination]||v.f.hero!=Hero.ADAM||v.f.players!=count)throw new AssertionError("stage");
                    output=new MarketProbe.Output(v.audio.tracks);output.sundae=sundae;output.gulf=gulf;
                    output.stageSong=java.util.Arrays.asList(MixBus.SONGS).indexOf(v.f.district.track);
                    System.out.println("ROUTE "+v.f.district.name()+" song="+output.stageSong+" foes="+v.f.totalFoes());
                    if(gulf)System.out.println("VEHICLE "+v.f.district.title);
                    observed=output.voice.getInt(output.bus);
                    System.out.println("AUDIO bufferFrames="+output.track.getBufferSizeInFrames()+
                            " capacity="+output.track.getBufferCapacityInFrames());
                }
                offset=SystemClock.elapsedRealtimeNanos()-System.nanoTime();
                System.out.println("BEGIN boot="+SystemClock.elapsedRealtimeNanos()+" players="+count);
                Trace.beginAsyncSection("FFMarket",1);
            }
            if(n>=LIMIT-3)throw new AssertionError("timeout");
            if(v==null?n+1>=flatFrames:v.screen==RESULT){
                Trace.endAsyncSection("FFMarket",1);
                if(output!=null)output.sample(v.f.wave,true);
                // Keep the flat layer submitting until SurfaceFlinger has presented
                // the last measured frame and returned its fence.
                if(v==null)drain(10);
                handler.postDelayed(this::finish,350);
                return;
            }
            int i=++n;
            sync[i]=time;start[i]=System.nanoTime();
            if(v!=null){
                output.sample(v.f.wave,false);
                wave[i]=v.f.wave;ticks[i]=v.f.clock;fx[i]=v.f.hitSound;mask|=1<<wave[i];
                if(v.screen==GAME){
                    if(gulf){
                        if(i%6==0)GulfTest.drive(v.f.gulf,v.crew);
                    }else MarketProbe.drive(v);
                }
            }else invalidate();
            end[i]=System.nanoTime();
            choreographer.postFrameCallback(this);
        }catch(Throwable t){fail(t);}
    }
    private void drain(int left){
        if(left>0)choreographer.postFrameCallback(t->{invalidate();drain(left-1);});
    }
    static void fail(Throwable t){t.printStackTrace();System.exit(1);}
    void finish(){
        try{
            if(v!=null){output.sample(v.f.wave,true);v.suspend();}
            int missing=0,over=0;
            long[] gaps=new long[n],work=new long[n+1];
            try(PrintWriter file=new PrintWriter(new FileOutputStream(RenderProbe.ROOT+"panel.csv"))){
                file.println("index,vsync,begin,inputEnd,draw,wave,ticks,hits,head_ns,head,cue,stamp_ns,stamp,logic_ns,record_ns,cpu_ns");
                for(int i=0;i<=n;i++){
                    if(draw[i]==0)missing++;
                    if(i>0){gaps[i-1]=sync[i]-sync[i-1];if(gaps[i-1]>25000000)over++;}
                    if(draw[i]!=0)work[i]=draw[i]-end[i];
                    file.println(i+","+(sync[i]+offset)+","+(start[i]+offset)+","+(end[i]+offset)+","+(draw[i]==0?0:draw[i]+offset)+","+wave[i]+","+ticks[i]+","+fx[i]+","+headNs[i]+","+head[i]+","+cue[i]+","+stampNs[i]+","+stamp[i]+","+logicNs[i]+","+recordNs[i]+","+cpuNs[i]);
                }
            }
            Arrays.sort(gaps);Arrays.sort(work);
            double rate=n*1e9/(sync[n]-sync[0]);
            System.out.printf(Locale.US,"VSYNC n=%d fps=%.3f missedDraw=%d over25=%d p99=%.2f worst=%.2f toDrawP99=%.2f toDrawMax=%.2f%n",
                n+1,rate,missing,over,gaps[n*99/100]/1e6,gaps[n-1]/1e6,work[n*99/100]/1e6,work[n]/1e6);
            if(v!=null){
                System.out.println("RESULT won="+v.f.won+" mask="+mask+" defeats="+v.f.defeated+" score="+v.f.score);
                if(!v.f.won||mask!=(sundae?127:15)||(gulf?v.f.gulf.boss==null||v.f.gulf.boss.hp>0:v.f.defeated!=v.f.totalFoes()))throw new AssertionError("incomplete");
                RenderProbe.capture(v,"panel-clear");
                output.report("panel");
                v.audio.release();
            }
            if(rate<59.5||missing!=0||gaps[n*99/100]>21000000L||gaps[n-1]>33500000L)throw new AssertionError("vsync delivery");
            System.out.println("PASS callbacks (review actual display trace separately)");
            System.exit(0);
        }catch(Throwable t){fail(t);}
    }
}
