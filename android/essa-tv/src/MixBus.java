package com.familyforce.essa.tv;

import java.nio.ShortBuffer;

/** One stereo bus. All sources are decoded before the render loop.
 * Commands are bounded, and never take a lock across file or device I/O. */
final class MixBus {
    static final int HZ=48000, FRAMES=480;
    // One sample every 25 mixed blocks (250 ms). Back off immediately on
    // starvation, then shed 5 ms per second of uninterrupted playback.
    static final class OutputWindow {
        static final int TARGET=3*FRAMES;
        private int stable;
        int adjust(int size,int capacity,boolean starved){
            if(starved){
                stable=0;
                return Math.min(capacity,size+FRAMES);
            }
            if(size<=TARGET||++stable<4)return size;
            stable=0;
            return Math.max(TARGET,size-FRAMES/2);
        }
    }
    static final String[] SONGS={"menu","stage_market","stage_transit","stage_harbor","stage_palace","boss","stage_sundae","boss_sundae"};
    final ShortBuffer[] songs=new ShortBuffer[SONGS.length];
    final short[][] clips;
    private static final class Voice {
        int id,age;
        float position,step,left,right;
    }
    private final Voice[] voices=new Voice[8];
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
    final ShortBuffer[] stems=new ShortBuffer[2];
    private float layer;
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
        target=current=-1;gain=0;level=1;
        for(Voice v:voices)v.step=0;
    }
    // Transition directly to the result cue. A silent block between these two
    // operations would let the worker pause and flush the playback head.
    synchronized void finish(int id,float volume){
        silence();
        trigger(id,volume,volume,1);
    }
    synchronized void trigger(int id,float left,float right,float pitch){
        cueFrame=mixedFrames;
        Voice v=voices[0];
        for(Voice q:voices){
            if(q.step==0){v=q;break;}
            if(q.age<v.age)v=q;
        }
        v.age=++serial;v.position=0;v.step=pitch*32000f/HZ;
        v.id=id;v.left=left;v.right=right;
    }
    private void limit(short[] output){
        // Look ahead within the existing 10 ms block. Both channels share one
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
        boolean active=target>=0||current>=0;
        for(Voice v:voices)if(v.step>0)active=true;
        if(!active){level=1;return false;}
        final float targetLayer=intensity;
        for(int i=0;i<output.length;i+=2){
            layer+=(targetLayer-layer)/18240;
            float left=0,right=0;
            if(current!=target&&gain<=0)current=target;
            if(current>=0){
                float volume=current==target?.32f+(current>=6?-.09f:.055f)*layer:0;
                gain+=Math.max(-.0005f,Math.min(.0005f,volume-gain));
                ShortBuffer song=songs[current];
                int k=head[current];
                // Derive the 24 kHz rhythm cursor from stereo PCM, including after
                // looping or a device reconnect. No additional player or timer.
                float pulse=0;
                if(current>=6){
                    ShortBuffer stem=stems[current-6];
                    int idx=(k/4)%stem.limit();
                    pulse=stem.get(idx)*gain*layer*2;
                }
                left=pulse+gain*song.get(k++);right=pulse+gain*song.get(k++);
                head[current]=k==song.limit()?0:k;
            }
            for(Voice v:voices){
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
