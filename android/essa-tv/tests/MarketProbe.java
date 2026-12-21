package com.familyforce.essa.tv;

import android.graphics.Canvas;
import android.graphics.HardwareRenderer;
import android.graphics.PixelFormat;
import android.graphics.RenderNode;
import android.hardware.HardwareBuffer;
import android.media.AudioTrack;
import android.media.Image;
import android.media.ImageReader;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Process;
import android.view.KeyEvent;

import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;

import static com.familyforce.essa.tv.EssaActivity.Arena.*;
import static android.view.KeyEvent.*;

/** Pre-package test: drive production input, clock, renderer, stage progression and audio.
 * No APK, gameplay state edits, shell input in the hot loop or synthetic audio replay. */
final class MarketProbe {
    static final long SECOND=1_000_000_000L;
    static final int LIMIT=9000;
    private static void check(boolean ok,String what){
        if(!ok)throw new AssertionError(what);
    }
    private static Field field(Class<?> cls,String name)throws Exception{
        Field f=cls.getDeclaredField(name);f.setAccessible(true);return f;
    }
    static void tap(EssaActivity.Arena v,int button){
        v.key(new KeyEvent(ACTION_DOWN,button));v.key(new KeyEvent(ACTION_UP,button));
    }

    // The same decisions as FightTest, through the crew's axes and mapped buttons.
    static void drive(EssaActivity.Arena v){
        Fight leader=v.f;
        for(int i=0;i<leader.players;i++){
            Crew.Input pad=v.crew.input[i];
            Fight h=leader.team[i];
            if(leader.travel){pad.x=1;pad.y=0;continue;}
            if(leader.sundae()&&leader.bossWave()){
                Fight.Enemy boss=leader.foes[0];
                boolean block=boss.state==Fight.WINDUP&&boss.wind-boss.age<=22||boss.state==Fight.STRIKE&&boss.age<9;
                pad.key(h,KEYCODE_BUTTON_L1,block);
                if(block)continue;
            }
            if(h.action!=Fight.FREE||leader.transition>0||h.health<=0)continue;
            Fight.Enemy foe=null;
            for(Fight.Enemy e:leader.foes)if(e.hp>0&&(foe==null||Math.abs(e.x-h.x)<Math.abs(foe.x-h.x)))foe=e;
            if(leader.players>1&&leader.foes[i%2].hp>0)foe=leader.foes[i%2];
            if(foe==null)continue;
            pad.x=Math.abs(foe.x-h.x)>122?Math.signum(foe.x-h.x):0;
            pad.y=Math.abs(foe.y-h.y)>28?Math.signum(foe.y-h.y):0;
            if(leader.street!=null)for(Bazaar.Part p:leader.street.things)
                if(p.id==Bazaar.BAR&&p.hp>0&&Math.abs(h.x-p.x)<76&&Math.abs(h.y-p.y)<31&&(p.x-h.x)*pad.x>0){
                    pad.key(h,KEYCODE_BUTTON_Y,true);pad.key(h,KEYCODE_BUTTON_Y,false);break;
                }
            if(pad.x==0&&pad.y==0){
                int key=leader.players>1&&h.linkReady()?KEYCODE_BUTTON_R2:h.power==100?KEYCODE_BUTTON_R1:
                    leader.players>1?KEYCODE_BUTTON_L2:h.chain%3==2?KEYCODE_BUTTON_Y:KEYCODE_BUTTON_X;
                pad.key(h,key,true);pad.key(h,key,false);
            }
        }
    }

    static final class Output {
        final StageMusic engine;
        final AudioTrack track;
        final Field sink=field(StageMusic.class,"sink"),requested=field(StageMusic.class,"requested");
        final MixBus bus;
        final Field voice=field(MixBus.class,"serial"),cue=field(MixBus.class,"current");
        final int[] head;
        final int first,underruns,firstVoice;
        final long zero;
        final StringBuilder rows=new StringBuilder("elapsed_ns,wave,audio_frames,underruns,fx_count,current_track,source_frame\n");
        boolean sundae,gulf;
        int stageSong=-1;
        int last,stops,changes,fx,market,boss;
        double worst,rate;
        long when;
        Output(StageMusic e)throws Exception{
            engine=e;track=RenderProbe.awaitOutput(engine,null);
            bus=(MixBus)field(StageMusic.class,"bus").get(e);
            head=(int[])field(MixBus.class,"head").get(bus);
            synchronized(bus){firstVoice=voice.getInt(bus);}
            first=track.getPlaybackHeadPosition();underruns=track.getUnderrunCount();
            zero=System.nanoTime();when=zero;
        }
        void sample(int wave,boolean force)throws Exception{
            if(!force&&System.nanoTime()-when<250_000_000L)return;
            // A stalled Android audio service can replace the sink between samples.
            // Keep the trace and fail continuity, rather than losing the entire run.
            if(sink.get(engine)!=track){changes++;return;}
            int cursor;
            try{cursor=track.getPlaybackHeadPosition()-first;}
            catch(IllegalStateException disconnected){changes++;return;}
            long now=System.nanoTime(),elapsed=now-zero;
            if(sink.get(engine)!=track||track.getPlayState()!=AudioTrack.PLAYSTATE_PLAYING)changes++;
            if(cursor<=last&&now-when>200_000_000L)stops++;
            int active,offset;
            synchronized(bus){
                active=cue.getInt(bus);
                offset=active<0?-1:head[active]/2;
                fx=voice.getInt(bus)-firstVoice;
            }
            if(gulf){
                if(active==8||active==12||active==13)market++;if(active==9)boss++;
            }else{
                if(active==(stageSong>=0?stageSong:sundae?6:1))market++;
                if(active==(sundae?7:5))boss++;
            }
            if(elapsed>500_000_000L)worst=Math.max(worst,Math.abs(cursor/48.0-elapsed/1e6));
            rows.append(elapsed).append(',').append(wave).append(',').append(cursor).append(',')
                .append(track.getUnderrunCount()-underruns).append(',').append(fx).append(',')
                .append(active).append(',').append(offset).append('\n');
            last=cursor;when=now;rate=cursor/(elapsed/1e9*MixBus.HZ);
        }
        void report(String tag)throws Exception{
            int misses=sink.get(engine)==track?track.getUnderrunCount()-underruns:-1;
            try(PrintWriter p=new PrintWriter(new FileOutputStream(RenderProbe.ROOT+tag+"-sound.csv"))){p.print(rows);}
            System.out.printf(Locale.US,"SOUND elapsed=%.3f played=%.3f rate=%.5f maxSkewMs=%.2f underruns=%d stalls=%d changed=%d marketSamples=%d bossSamples=%d effects=%d%n",
                (when-zero)/1e9,last/48000.,rate,worst,misses,stops,changes,market,boss,fx);
            check(misses==0&&stops==0&&changes==0&&market>0&&boss>0&&fx>20&&Math.abs(rate-1)<.01&&worst<100,"audio continuity");
        }
    }
    private static void showMenu(EssaActivity.Arena v,RenderNode root,HardwareRenderer gpu,int count)throws Exception{
        for(int i=0;i<count;i++){
            v.tick();
            v.onDraw(root.beginRecording());root.endRecording();
            gpu.createRenderRequest().syncAndDraw();Thread.sleep(17);
        }
    }
    static void run(EssaActivity.Arena v,int players)throws Exception{
        check(players>=1&&players<=4,"players");
        String tag="market"+players;
        final long[] arrival=new long[LIMIT],submitted=new long[LIMIT],draw=new long[LIMIT];
        final int[] waves=new int[LIMIT],health=new int[LIMIT],score=new int[LIMIT];
        final boolean[] skipped=new boolean[LIMIT];
        final AtomicInteger seen=new AtomicInteger();
        HardwareRenderer gpu=new HardwareRenderer();
        RenderNode root=new RenderNode("market-run");
        root.setPosition(0,0,1280,720);
        HandlerThread worker=new HandlerThread("Reader",Process.THREAD_PRIORITY_DISPLAY);worker.start();
        try(ImageReader screen=ImageReader.newInstance(1280,720,PixelFormat.RGBA_8888,4,
                HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE|HardwareBuffer.USAGE_GPU_COLOR_OUTPUT)){
            screen.setOnImageAvailableListener(reader->{
                try(Image im=reader.acquireNextImage()){
                    if(im!=null){arrival[seen.get()]=System.nanoTime();seen.incrementAndGet();}
                }
            },new Handler(worker.getLooper()));
            gpu.setSurface(screen.getSurface());gpu.setContentRoot(root);gpu.setOpaque(true);gpu.start();
            v.resume();
            RenderProbe.awaitOutput(v.audio.tracks,null);
            showMenu(v,root,gpu,45);
            tap(v,KEYCODE_BUTTON_A);check(v.screen==ROSTER,"roster");
            showMenu(v,root,gpu,20);
            tap(v,KEYCODE_DPAD_RIGHT);
            for(int k=1;k<players;k++)check(v.crew.join(30+k),"join");
            showMenu(v,root,gpu,30);
            tap(v,KEYCODE_BUTTON_A);check(v.screen==SELECT&&v.f.hero==Hero.ADAM,"district select");
            // Display each menu, as on device. No stage frames are excluded.
            showMenu(v,root,gpu,45);
            Thread.sleep(80);int prefix=seen.get();
            tap(v,KEYCODE_BUTTON_A);
            check(v.screen==INTRO&&v.f.market()&&v.f.players==players,"market start");
            Output output=new Output(v.audio.tracks);
            int n=0,drops=0,steps=0,visited=0,reduced=0,lastWave=-1;
            long origin=System.nanoTime(),deadline=origin;
            final long period=16_666_667L;
            System.out.println("RUN "+players+"P");
            while(n<LIMIT-100&&v.screen!=RESULT){
                long now;
                while((now=System.nanoTime())<deadline)LockSupport.parkNanos(deadline-now);
                output.sample(v.f.wave,false);
                submitted[n]=now-origin;
                int ticks=v.pacing.advance(now,v.screen==GAME);
                for(int k=0;k<ticks;k++){
                    if(v.screen==GAME)drive(v);
                    v.tick();steps++;
                }
                if(v.f.wave!=lastWave){
                    lastWave=v.f.wave;visited|=1<<lastWave;
                    System.out.println("WAVE "+lastWave+" hp="+v.f.health+" score="+v.f.score+" cue="+output.requested.get(v.audio.tracks));
                }
                waves[n]=v.f.wave;health[n]=v.f.health;score[n]=v.f.score;
                if(v.pacing.lighter)reduced++;
                v.onDraw(root.beginRecording());root.endRecording();
                draw[n]=System.nanoTime()-now;
                int status=gpu.createRenderRequest().syncAndDraw();
                check((status&~9)==0,"render status "+status);
                if((status&8)!=0){skipped[n]=true;drops++;}
                n++;
                deadline=Math.max(now,deadline+period);
            }
            output.sample(v.f.wave,true);
            int beforeWin=output.last;
            for(int j=0;j<100&&seen.get()<prefix+n-drops;j++)Thread.sleep(10);
            // The result screen intentionally stops music and starts the victory effect.
            Thread.sleep(280);
            output.sample(v.f.wave,true);
            System.out.println("VICTORY playbackFrames="+(output.last-beforeWin));
            int got=seen.get()-prefix;
            check(got>1,"no output");
            long[] intervals=new long[got-1];
            int longFrames=0;
            for(int i=1;i<got;i++){
                long gap=arrival[prefix+i]-arrival[prefix+i-1];intervals[i-1]=gap;
                if(gap>25_000_000L)longFrames++;
            }
            try(PrintWriter log=new PrintWriter(new FileOutputStream(RenderProbe.ROOT+tag+"-frames.csv"))){
                log.println("index,submit_ns,draw_ns,wave,hp,score,skipped,delivery_ns");
                // A frame skipped by RenderThread has no matching reader buffer.
                int j=0;
                for(int i=0;i<n;i++){
                    String delivery=!skipped[i]&&j<got?Long.toString(arrival[prefix+j++]-origin):"";
                    log.println(i+","+submitted[i]+","+draw[i]+","+waves[i]+","+health[i]+","+score[i]+","+skipped[i]+","+delivery);
                }
                while(j<got)log.println(",,,,,,,"+(arrival[prefix+j++]-origin));
            }
            Arrays.sort(intervals);Arrays.sort(draw,0,n);
            int len=got-1;
            double fps=len*1e9/(arrival[prefix+len]-arrival[prefix]);
            System.out.printf(Locale.US,"RESULT players=%d won=%s waves=%d kills=%d score=%d hp=%d ticks=%d elapsed=%.3f%n",
                players,v.f.won,visited,v.f.defeated,v.f.score,v.f.health,steps,submitted[n-1]/1e9);
            System.out.printf(Locale.US,"VIDEO frames=%d delivered=%d dropped=%d fps=%.3f p50=%.2f p95=%.2f p99=%.2f maxMs=%.2f over25=%d drawP95=%.2f reduced=%d%n",
                n,got,drops,fps,intervals[len/2]/1e6,intervals[len*95/100]/1e6,intervals[len*99/100]/1e6,
                intervals[len-1]/1e6,longFrames,draw[n*95/100]/1e6,reduced);
            check(v.f.won&&v.screen==RESULT&&visited==15&&v.f.defeated==8,"incomplete run");
            RenderProbe.capture(v,tag+"-clear");
            output.report(tag);
            check(output.last>beforeWin,"victory playback");
            check(fps>=59.5&&drops==0&&got==n&&intervals[len*99/100]<=21_000_000L&&intervals[len-1]<=33_500_000L,"unstable frame delivery");
            System.out.println("PASS MARKET 60 AND AUDIO");
        }finally{gpu.destroy();worker.quitSafely();worker.join();}
    }
}
