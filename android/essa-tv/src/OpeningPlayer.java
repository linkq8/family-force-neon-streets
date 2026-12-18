package com.familyforce.essa.tv;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Color;
import android.media.*;
import android.net.Uri;
import android.os.Process;
import android.util.Log;
import android.view.*;
import android.widget.FrameLayout;
import android.widget.VideoView;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.concurrent.locks.LockSupport;

/** One short local film. Decode before starting the clock, present by PTS,
 * and keep all codec waits off the main thread, including during a skip. */
final class OpeningPlayer extends FrameLayout implements SurfaceHolder.Callback {
    private final SurfaceView screen;
    private final AssetManager files;
    private final boolean audible;
    private final Runnable finish;
    private VideoView fallback;
    private Uri source;
    private boolean running;
    private volatile boolean closed;
    private static final int RATE=48000, SAMPLES=21*RATE, PREROLL=RATE/5;
    int frames,width,height,played,starved,stamps;
    long lastUs,maxSkewNs;
    boolean failed;

    OpeningPlayer(Context context,AssetManager assets,boolean sound,Runnable onEnd){
        super(context);
        files=assets;audible=sound;finish=onEnd;
        setBackgroundColor(Color.BLACK);
        screen=new SurfaceView(context);
        screen.getHolder().addCallback(this);
        addView(screen,new LayoutParams(-1,-1));
    }
    @Override protected void onMeasure(int w,int h){
        int x=MeasureSpec.getSize(w),y=MeasureSpec.getSize(h);
        if(x*9>y*16)x=y*16/9;else y=x*9/16;
        super.onMeasure(MeasureSpec.makeMeasureSpec(x,MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(y,MeasureSpec.EXACTLY));
    }
    void open(Uri movie){source=movie;startIfReady();}
    public void surfaceCreated(SurfaceHolder holder){startIfReady();}
    public void surfaceChanged(SurfaceHolder holder,int format,int w,int h){}
    public void surfaceDestroyed(SurfaceHolder holder){if(running&&!closed&&!failed)finish.run();}
    void close(){
        closed=true;
        screen.getHolder().removeCallback(this);
        if(fallback!=null)fallback.stopPlayback();
    }
    private void startIfReady(){
        Surface surface=screen.getHolder().getSurface();
        if(closed||running||source==null||!surface.isValid())return;
        running=true;
        new Thread(()->{
            try{
                Process.setThreadPriority(Process.THREAD_PRIORITY_DISPLAY);
                runFilm(surface);
                post(()->{if(!closed)finish.run();});
            }catch(Exception ex){
                if(!closed){
                    Log.w("EssaTV","Movie decoder unavailable",ex);
                    post(this::usePlatformPlayer);
                }
            }
        },"Opening decoder").start();
    }
    private void usePlatformPlayer(){
        if(closed)return;
        failed=true;
        if(frames>0){finish.run();return;}
        removeView(screen);
        fallback=new VideoView(getContext());
        addView(fallback,new LayoutParams(-1,-1,Gravity.CENTER));
        fallback.setOnPreparedListener(mp->{
            if(!closed){if(!audible)mp.setVolume(0,0);fallback.start();}
        });
        fallback.setOnCompletionListener(mp->{if(!closed)finish.run();});
        fallback.setOnErrorListener((mp,what,extra)->{if(!closed)finish.run();return true;});
        fallback.setVideoURI(source);
        postDelayed(()->{if(!closed&&!fallback.isPlaying())finish.run();},6000);
    }
    private AudioTrack sound()throws IOException{
        // Start the output with 200 ms of silence so a real audio timestamp
        // is available before the first visible frame. The movie stays 21 s.
        byte[] samples=new byte[4*(PREROLL+SAMPLES)];
        try(DataInputStream input=new DataInputStream(files.open("Sundae/opening.pcm"))){
            input.readFully(samples,4*PREROLL,4*SAMPLES);
        }
        AudioTrack track=new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE).build())
                .setAudioFormat(new AudioFormat.Builder().setSampleRate(RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(samples.length).build();
        if(track.write(samples,0,samples.length)!=samples.length){
            track.release();throw new IOException("Incomplete movie soundtrack");
        }
        return track;
    }
    private void waitFor(long ns){
        long left;
        while(!closed&&(left=ns-System.nanoTime())>0)LockSupport.parkNanos(Math.min(left,10000000L));
    }
    private void runFilm(Surface surface)throws IOException{
        MediaExtractor sourceFile=new MediaExtractor();
        AudioTrack audio=null;
        MediaCodec decoder=null;
        try{
            sourceFile.setDataSource(getContext(),source,null);
            int track=0;
            while(track<sourceFile.getTrackCount()&&!sourceFile.getTrackFormat(track)
                    .getString(MediaFormat.KEY_MIME).startsWith("video/"))track++;
            sourceFile.selectTrack(track);
            MediaFormat format=sourceFile.getTrackFormat(track);
            width=format.getInteger(MediaFormat.KEY_WIDTH);height=format.getInteger(MediaFormat.KEY_HEIGHT);
            // Request real-time decoding at the actual cadence, including on TV.
            format.setInteger(MediaFormat.KEY_PRIORITY,0);
            format.setFloat(MediaFormat.KEY_OPERATING_RATE,60f);
            decoder=MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME));
            decoder.configure(format,surface,null,0);
            decoder.start();
            if(audible)audio=sound();
            MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
            AudioTimestamp stamp=new AudioTimestamp();
            long origin=0,deadline=System.nanoTime()+5000000000L;
            boolean sentEnd=false;
            while(!closed){
                if(System.nanoTime()>deadline)throw new IOException("Movie decoder stalled");
                while(!sentEnd&&!closed){
                    int slot=decoder.dequeueInputBuffer(0);
                    if(slot<0)break;
                    ByteBuffer data=decoder.getInputBuffer(slot);
                    int n=sourceFile.readSampleData(data,0);
                    sentEnd=n<0;
                    decoder.queueInputBuffer(slot,0,Math.max(0,n),sentEnd?0:sourceFile.getSampleTime(),
                            sentEnd?MediaCodec.BUFFER_FLAG_END_OF_STREAM:0);
                    if(!sentEnd)sourceFile.advance();
                }
                int slot=decoder.dequeueOutputBuffer(info,3000);
                if(slot<0)continue;
                if(info.size>0){
                    if(frames==0){
                        if(closed)return;
                        origin=System.nanoTime()+60000000L;
                        if(audio!=null){
                            audio.play();
                            long begin=System.nanoTime();
                            origin=begin+200000000L;
                            while(!closed&&System.nanoTime()-begin<125000000L){
                                if(audio.getTimestamp(stamp)&&stamp.framePosition>0){
                                    origin=stamp.nanoTime+(PREROLL-stamp.framePosition)*1000000000L/RATE;
                                    break;
                                }
                                LockSupport.parkNanos(2000000L);
                            }
                        }
                    }
                    if(audio!=null&&frames%6==0&&audio.getTimestamp(stamp)&&stamp.framePosition>0){
                        long offset=stamp.nanoTime+(PREROLL-stamp.framePosition)*1000000000L/RATE-origin;
                        stamps++;
                        if(frames>30)maxSkewNs=Math.max(maxSkewNs,Math.abs(offset));
                        // Follow the device clock without sudden jumps after jittery timestamps.
                        if(Math.abs(offset)>16666667L){
                            long step=Math.abs(offset)>50000000L?4000000L:1000000L;
                            origin+=Math.max(-step,Math.min(step,offset));
                        }
                    }
                    lastUs=info.presentationTimeUs;
                    long target=origin+lastUs*1000;
                    waitFor(target-45000000L);
                    if(closed)return;
                    decoder.releaseOutputBuffer(slot,target);
                    frames++;
                    deadline=System.nanoTime()+2000000000L;
                }else decoder.releaseOutputBuffer(slot,false);
                if((info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0)break;
            }
            waitFor(origin+21000000000L);
            if(audio!=null){
                long until=System.nanoTime()+300000000L;
                while(!closed&&audio.getPlaybackHeadPosition()<SAMPLES+PREROLL&&System.nanoTime()<until)
                    LockSupport.parkNanos(4000000L);
                played=audio.getPlaybackHeadPosition()-PREROLL;
                starved=audio.getUnderrunCount();
            }
        }finally{
            if(audio!=null)audio.release();
            if(decoder!=null)decoder.release();
            sourceFile.release();
        }
    }
}
