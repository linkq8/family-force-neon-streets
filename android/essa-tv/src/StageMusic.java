package com.familyforce.essa.tv;

import android.content.res.AssetManager;
import android.content.res.AssetFileDescriptor;
import java.io.FileInputStream;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Process;
import android.util.Log;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;
import java.util.concurrent.locks.LockSupport;

/** One streaming output for every stage and effect. Losing the audio service
 * invalidates the sink only. The mixer retains its current cue and loop cursor. */
final class StageMusic implements Runnable {
    private final AssetManager assets;
    private final String[] clips;
    private final MixBus bus;
    void accent(int ms){bus.accent(ms);}
    void call(int id){bus.call(clips.length-4+id);}
    void intensity(float intensity){bus.intensity=Math.max(0,Math.min(1,intensity));}
    private final Thread worker;
    private volatile boolean closing;
    private volatile AudioTrack sink;
    // Read-only output counters for the on-device performance probe.
    int underruns(){
        AudioTrack active=sink;
        return active==null?0:active.getUnderrunCount();
    }
    private String requested;
    StageMusic(AssetManager assets,String[] clips){
        this.assets=assets;this.clips=clips;
        bus=new MixBus(clips.length);
        worker=new Thread(this,"Arcade output");
    }
    synchronized void prepare(){
        if(!closing&&worker.getState()==Thread.State.NEW)worker.start();
    }
    private ShortBuffer read(String file,int offset)throws IOException{
        try(InputStream in=assets.open(file,AssetManager.ACCESS_STREAMING)){
            int bytes=in.available();
            if(bytes<=offset+2||(bytes&1)!=0)throw new IOException(file);
            byte[] data=new byte[bytes];
            for(int pos=0;pos<bytes;){
                int n=in.read(data,pos,bytes-pos);
                if(n<1)throw new IOException(file);
                pos+=n;
            }
            return ByteBuffer.wrap(data,offset,bytes-offset).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
        }
    }
    // PCM entries are stored uncompressed. Keep their pages reclaimable
    // instead of permanently copying the entire soundtrack onto the Java heap.
    private ShortBuffer score(String name)throws IOException{
        try(AssetFileDescriptor fd=assets.openFd(name);
            FileInputStream input=new FileInputStream(fd.getFileDescriptor())){
            long bytes=fd.getLength();
            if(bytes<4||(bytes&1)!=0||bytes>Integer.MAX_VALUE)throw new IOException(name);
            MappedByteBuffer pages=input.getChannel().map(FileChannel.MapMode.READ_ONLY,fd.getStartOffset(),bytes);
            // Fault in once on the loading thread, before the first audio deadline.
            return pages.load().order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
        }catch(IOException|UnsupportedOperationException ex){
            // Alternate asset providers can expose only compressed streams.
            return read(name,0);
        }
    }
    void select(String name){
        prepare();
        if(name.equals(requested))return;
        requested=name;bus.select(name);LockSupport.unpark(worker);
        if(Log.isLoggable("ArcadeMix",Log.DEBUG))Log.d("ArcadeMix","music "+name);
    }
    void play(int id,float l,float r,float pitch){
        prepare();bus.trigger(id,l,r,pitch);LockSupport.unpark(worker);
        if(Log.isLoggable("ArcadeMix",Log.DEBUG))Log.d("ArcadeMix",clips[id]+" "+l+" "+r+" "+pitch);
    }
    void stop(){
        if(requested!=null&&Log.isLoggable("ArcadeMix",Log.DEBUG))Log.d("ArcadeMix","music stop");
        requested=null;bus.silence();LockSupport.unpark(worker);
    }
    void release(){closing=true;LockSupport.unpark(worker);}
    private AudioTrack open(){
        int stereo=AudioFormat.CHANNEL_OUT_STEREO,pcm=AudioFormat.ENCODING_PCM_16BIT;
        int min=AudioTrack.getMinBufferSize(MixBus.HZ,stereo,pcm);
        AudioTrack output=new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(new AudioFormat.Builder().setSampleRate(MixBus.HZ).setChannelMask(stereo)
                .setEncoding(pcm).build()).setTransferMode(AudioTrack.MODE_STREAM)
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .setBufferSizeInBytes(Math.max(min*2,4*MixBus.FRAMES*4)).build();
        // Reserve capacity for slow devices but don't queue that entire capacity
        // ahead of new hits. The audio service enforces the route's minimum.
        if(output.getState()==AudioTrack.STATE_INITIALIZED)
            output.setBufferSizeInFrames(MixBus.OutputWindow.TARGET+MixBus.FRAMES);
        return output;
    }
    @Override public void run(){
        try{
            for(int i=0;i<clips.length;i++){
                ShortBuffer b=read(clips[i]+".wav",44);
                bus.clips[i]=new short[b.remaining()];b.get(bus.clips[i]);
            }
            for(int i=0;i<MixBus.SONGS.length&&!closing;i++){
                String file=MixBus.SONGS[i]+".pcm";
                bus.songs[i]=score(file);
                if(MixBus.layered(i)){
                    bus.stems[i]=score("Score/"+file);
                    if(bus.stems[i].limit()*2!=bus.songs[i].limit())throw new IOException("Stem length "+file);
                }
            }
        }catch(IOException ex){Log.e("EssaTV","Missing audio data",ex);return;}
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO);
        // Submit 2.5 ms slices. A full sink holds at most one uncommitted slice ahead of a new cue.
        final int slice=MixBus.FRAMES/4;
        short[] block=new short[slice*2];
        int retry=100;
        while(!closing){
            sink=null;
            boolean playing=false;
            MixBus.OutputWindow window=new MixBus.OutputWindow();
            int previousUnderruns=0,checks=0;
            try{
                while(!closing){
                    if(!bus.mix(block)){
                        if(playing){sink.pause();sink.flush();playing=false;}
                        LockSupport.park();continue;
                    }
                    if(sink==null){
                        sink=open();
                        if(sink.getState()!=AudioTrack.STATE_INITIALIZED)throw new IllegalStateException("unavailable");
                        previousUnderruns=sink.getUnderrunCount();
                        Log.i("EssaTV","Output connected 48000 stereo");
                    }
                    int pos=0;
                    if(!playing){
                        // Prime the device before it starts pulling stereo samples.
                        pos=sink.write(block,0,block.length,AudioTrack.WRITE_NON_BLOCKING);
                        if(pos<0)throw new IllegalStateException("prime "+pos);
                        sink.play();playing=true;
                    }
                    long stalled=0;
                    while(pos<block.length&&!closing){
                        int n=sink.write(block,pos,block.length-pos,AudioTrack.WRITE_NON_BLOCKING);
                        if(n<0)throw new IllegalStateException("write "+n);
                        if(n==0){
                            // A full device buffer is normal. A dead service can leave it full indefinitely.
                            long now=android.os.SystemClock.elapsedRealtime();
                            if(stalled==0)stalled=now;
                            else if(now-stalled>1000)throw new IllegalStateException("output stalled");
                            LockSupport.parkNanos(1_000_000L);
                        }else{
                            stalled=0;pos+=n;
                        }
                    }
                    retry=100;
                    // Grow in one-block increments only when the current route
                    // actually starves. Never reopen or flush to change latency.
                    if(++checks>=MixBus.HZ/(10*slice)){
                        int current=sink.getUnderrunCount();
                        int size=sink.getBufferSizeInFrames();
                        int desired=window.adjust(size,sink.getBufferCapacityInFrames(),current>previousUnderruns);
                        if(desired!=size)sink.setBufferSizeInFrames(desired);
                        previousUnderruns=current;checks=0;
                    }
                }
            }catch(RuntimeException error){
                if(!closing)Log.w("EssaTV","Reconnecting output "+error);
            }finally{
                AudioTrack old=sink;
                sink=null;
                if(old!=null)try{old.release();}catch(RuntimeException ignored){}
            }
            if(!closing){
                android.os.SystemClock.sleep(retry);
                retry=Math.min(2000,retry*2);
            }
        }
    }
}
