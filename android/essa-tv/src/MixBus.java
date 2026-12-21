package com.familyforce.essa.tv;

import java.nio.ShortBuffer;

/** One stereo bus. All sources are decoded before the render loop.
 * Commands are bounded, and never take a lock across file or device I/O. */
final class MixBus {
    static final int HZ=48000, FRAMES=480;
    // Check once per 100 ms. Back off immediately on
    // starvation, then shed 5 ms per second of uninterrupted playback.
    static final class OutputWindow {
        static final int TARGET=5*FRAMES/2;
        private int stable;
        private int goal=TARGET;
        void configure(int accepted){
            // A route can clamp to a larger minimum. Do not keep asking
            // AudioFlinger to shrink a buffer it cannot shrink.
            goal=accepted>0?accepted:TARGET;
        }
        int adjust(int size,int capacity,boolean starved){
            if(starved){
                goal=Math.max(goal,TARGET);
                stable=0;
                return Math.min(capacity,size+FRAMES);
            }
            if(size<=goal||++stable<10)return size;
            stable=0;
            return Math.max(goal,size-FRAMES/2);
        }
    }
    static final String[] SONGS={"menu","stage_market","stage_transit","stage_harbor","stage_palace","boss","stage_sundae","boss_sundae","stage_gulf","boss_gulf","win","loss","stage_ocean","stage_sky"};
    final ShortBuffer[] songs=new ShortBuffer[SONGS.length];
    final short[][] clips;
    private static final class Voice {
        int id,age,priority;
        float position,step,left,right;
    }
    private final Voice[] voices=new Voice[8];
    private final Voice[] sounding=new Voice[voices.length+1];
    private final int[] head=new int[SONGS.length];
    // Leave about 1 dB of headroom when several fighters hit on the same tick.
    private static final float CEILING=29200f;
    private final float[] mixBuffer=new float[FRAMES*2],envelope=new float[FRAMES];
    private float level=1;
    private int target=-1,current=-1,serial;
    // Output timeline in stereo frames. A cue always starts in the next mix block.
    private long mixedFrames;
    long cueFrame;
    private float gain;
    volatile float intensity;
    final ShortBuffer[] stems=new ShortBuffer[SONGS.length];
    private float layer;
    private final Voice speech=new Voice();
    private int quiet,callGap;
    synchronized void accent(int ms){quiet=Math.max(quiet,ms*(HZ/1000));}
    synchronized void call(int id){
        if(callGap>0||clips[id]==null)return;
        speech.id=id;speech.position=0;speech.step=32000f/HZ;
        speech.left=speech.right=.83f;
        callGap=HZ*26/10;accent(clips[id].length/32);
        cueFrame=mixedFrames;serial++;
    }
    static boolean layered(int i){return i==1||i>=5&&i<=9;}
    MixBus(int count){
        clips=new short[count][];
        for(int i=0;i<voices.length;i++)voices[i]=new Voice();
    }
    synchronized void select(String name){
        if(name==null){target=-1;return;}
        for(int i=0;i<SONGS.length;i++)if(name.equals(SONGS[i])){target=i;return;}
        throw new IllegalArgumentException(name);
    }
    synchronized void silence(){
        target=current=-1;gain=0;level=1;speech.step=0;quiet=callGap=0;
        for(Voice v:voices)v.step=0;
    }
    void trigger(int id,float left,float right,float pitch){
        trigger(id,left,right,pitch,1);
    }
    // Gunfire cannot evict a warning, a confirmed impact or a boss cue.
    // Reject before advancing the sample/serial clock for a dropped cue.
    synchronized boolean trigger(int id,float left,float right,float pitch,int priority){
        Voice v=voices[0];
        for(Voice q:voices){
            if(q.step==0){v=q;break;}
            if(q.priority<v.priority||q.priority==v.priority&&q.age<v.age)v=q;
        }
        if(v.step>0&&v.priority>priority)return false;
        v.priority=priority;
        cueFrame=mixedFrames;
        v.age=++serial;v.position=0;v.step=pitch*32000f/HZ;
        v.id=id;v.left=left;v.right=right;return true;
    }
    private void limit(short[] output){
        // Look ahead within the current block. Both channels share one
        // gain so the stereo image stays put. No extra buffer of output latency.
        float next=1;
        for(int i=output.length-2;i>=0;i-=2){
            float peak=Math.max(Math.abs(mixBuffer[i]),Math.abs(mixBuffer[i+1]));
            float safe=peak<=CEILING?1:CEILING/peak;
            next=Math.min(safe,next+1f/144);
            envelope[i/2]=next;
        }
        for(int i=0;i<output.length;i+=2){
            // Restore up to full gain over 65 ms, including across write boundaries.
            level=Math.min(envelope[i/2],level+1f/3120);
            output[i]=(short)(mixBuffer[i]*level);
            output[i+1]=(short)(mixBuffer[i+1]*level);
        }
    }
    synchronized boolean mix(short[] output){
        int count=0;
        for(Voice v:voices)if(v.step>0)sounding[count++]=v;
        if(speech.step>0)sounding[count++]=speech;
        if(count==0&&target<0&&current<0){level=1;return false;}
        final float targetLayer=intensity;
        for(int i=0;i<output.length;i+=2){
            if(callGap>0)callGap--;if(quiet>0)quiet--;
            layer+=(targetLayer-layer)*.00005482456f;
            float left=0,right=0;
            if(current!=target&&gain<=0){
                current=target;
                if(current>=0)head[current]=0;
                layer=0;
            }
            if(current>=0){
                boolean battle=layered(current);
                float volume=current!=target?0:quiet>0?.22f:battle?.51f:.48f;
                gain+=Math.max(-.0005f,Math.min(.0005f,volume-gain));
                ShortBuffer song=songs[current];
                int k=head[current];
                // One clock and one loop boundary for both the stereo track and its intensity layer.
                float pulse=battle?stems[current].get(k/2)*gain*layer:0;
                // Boss stems share the source clock. Let the last quarter push through the drums.
                if(current==5||current==7||current==9)pulse*=1+.26f*layer;
                left=pulse+gain*song.get(k++);right=pulse+gain*song.get(k++);
                head[current]=k==song.limit()?0:k;
            }
            for(int voice=0;voice<count;voice++){
                Voice v=sounding[voice];
                if(v.step==0)continue;
                short[] samples=clips[v.id];
                int j=(int)v.position;
                float x=samples[j]+(v.position-j)*(samples[j+1]-samples[j]);
                left+=x*v.left;right+=x*v.right;
                v.position+=v.step;
                if(v.position>=samples.length-1)v.step=0;
            }
            mixBuffer[i]=left;mixBuffer[i+1]=right;
        }
        limit(output);
        mixedFrames+=output.length/2;
        return true;
    }
}
