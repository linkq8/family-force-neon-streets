package com.familyforce.essa.tv;

import java.nio.ShortBuffer;
import java.util.concurrent.locks.LockSupport;

/** Prime only the first two seconds of each track at load time. Read the
 * active stage and its boss off the mixer thread, in cancellable chunks.
 * All reads use absolute indexes on independent, read-only views. */
final class ScoreAhead implements Runnable {
    private static final int INTRO=2*MixBus.HZ, CHUNK=MixBus.HZ/5;
    private final ShortBuffer[] pairs=new ShortBuffer[2*MixBus.SONGS.length];
    private final Thread thread=new Thread(this,"Score prefetch");
    private volatile boolean closed;
    private volatile String request;
    volatile String completed;
    private volatile int witness;
    static String encounter(String key){
        if(!key.startsWith("stage_"))return null;
        switch(key){
            case "stage_sundae":return "boss_sundae";
            case "stage_ocean":case "stage_sky":case "stage_gulf":return "boss_gulf";
            default:return "boss";
        }
    }
    private int touch(ShortBuffer samples,int start,int end){
        if(samples==null)return 0;
        end=Math.min(samples.limit(),end);
        if(start>=end)return 0;
        int mark=0;
        // A ZIP entry need not be page aligned. Also touch the final
        // sample so a trailing partial page is not left behind.
        for(int k=start;k<end;k+=2048)mark^=samples.get(k);
        witness=mark^samples.get(end-1);
        return end-start;
    }
    int bind(int index,ShortBuffer song,ShortBuffer stem){
        int pair=2*index;
        // The compressed-stream fallback has already read its heap bytes.
        if(song.isDirect())pairs[pair]=song.asReadOnlyBuffer();
        if(stem!=null&&stem.isDirect())pairs[pair+1]=stem.asReadOnlyBuffer();
        return 2*(touch(pairs[pair],0,2*INTRO)+touch(pairs[pair+1],0,INTRO));
    }
    private void warm(String key,int pair){
        ShortBuffer song=pairs[pair],stem=pairs[pair+1];
        int end=song!=null?song.limit()/2:stem!=null?stem.limit():0;
        for(int k=INTRO;k<end&&!closed&&key==request;k+=CHUNK){
            touch(song,2*k,2*(k+CHUNK));
            touch(stem,k,k+CHUNK);
            if(k+CHUNK<end)LockSupport.parkNanos(4_000_000L);
        }
    }
    void start(){
        if(closed)return;
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        thread.start();
    }
    void cue(String key){request=key;LockSupport.unpark(thread);}
    void close(){closed=true;LockSupport.unpark(thread);}
    private void warmTrack(String key,String track){
        for(int i=0;i<MixBus.SONGS.length;i++)if(MixBus.SONGS[i].equals(track)){
            warm(key,2*i);
            return;
        }
    }
    @Override public void run(){
        while(!closed){
            String key=request;
            if(key==completed){LockSupport.park();continue;}
            if(key!=null){
                warmTrack(key,key);
                warmTrack(key,encounter(key));
            }
            if(!closed&&key==request)completed=key;
        }
    }
}
