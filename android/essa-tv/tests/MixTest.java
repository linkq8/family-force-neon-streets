package com.familyforce.essa.tv;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;
import java.nio.file.Files;
import java.nio.file.Paths;

public class MixTest {
    private static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);}
    private static ShortBuffer pcm(String dir,String name,int skip)throws Exception{
        byte[] b=Files.readAllBytes(Paths.get(dir,name));
        return ByteBuffer.wrap(b,skip,b.length-skip).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
    }
    private static void peaks(){
        MixBus b=new MixBus(2);
        short[] block=new short[MixBus.FRAMES*2];
        b.clips[0]=new short[4000];
        // A 9 ms burst ends within the first block even with fractional resampling.
        b.clips[1]=new short[289];
        java.util.Arrays.fill(b.clips[0],(short)10000);
        java.util.Arrays.fill(b.clips[1],(short)-30000);
        b.trigger(0,1,.5f,1);
        check(b.mix(block)&&block[0]==10000&&block[1]==5000,"normal level");
        for(int i=0;i<7;i++)b.trigger(1,1,.5f,1);
        check(b.mix(block)&&block[0]<-29198,"peak");
        for(int i=0;i<block.length;i+=2){
            check(Math.abs(block[i])<=29200,"overload");
            check(Math.abs(block[i]-2*block[i+1])<=1,"linked stereo");
        }
        check(b.mix(block)&&block[0]>0&&block[0]<5000,"smooth release");
        for(int i=0;i<7;i++)check(b.mix(block),"recovery");
        check(block[0]==10000&&block[1]==5000,"recovered level");
        b.trigger(1,2,1,1);b.mix(block);b.silence();b.trigger(0,1,1,1);
        check(b.mix(block)&&block[0]==10000,"silence resets gain");
        System.out.println("PASS stereo peak control, headroom, release and reset");
    }
    public static void main(String[] a)throws Exception{
        peaks();
        String[] names={"confirm","punch","damage","kick","victory","move","guard","parry","ready","gate","alert","quake","defeat","air","titan","smash","blizzard","sky"};
        MixBus bus=new MixBus(names.length);short[] out=new short[960];
        check(!bus.mix(out),"cold start");
        for(int k=0;k<names.length;k++){
            ShortBuffer data=pcm(a[0],names[k]+".wav",44);
            bus.clips[k]=new short[data.remaining()];data.get(bus.clips[k]);
            bus.trigger(k,.5f,0,k%2==0?.87f:1.3f);
            int blocks=0,peak=0;
            while(bus.mix(out)){
                for(int i=0;i<out.length;i+=2){
                    check(out[i+1]==0,"pan");
                    peak=Math.max(peak,Math.abs(out[i]));
                }
                check(++blocks<200,"voice lifetime");
            }
            check(peak>3000,"silent FX "+names[k]);
        }
        for(int k=0;k<MixBus.SONGS.length;k++){
            String song=MixBus.SONGS[k];
            ShortBuffer data=pcm(a[0],song+".pcm",0);
            check(data.remaining()%2==0&&data.remaining()>=48000*40,song);
            bus.songs[k]=data;bus.select(song);
            int blanks=0;
            for(int i=0;i<data.remaining()/960+8;i++){
                check(bus.mix(out),"stream");
                int peak=0;for(short x:out)peak=Math.max(peak,Math.abs(x));
                if(peak==0)blanks++;
            }
            check(blanks<2,"loop silence "+song);
            System.out.println("PASS loop "+song+" silent blocks="+blanks);
        }
        for(int pass=0;pass<1200;pass++){
            if(pass%23==0)bus.select(MixBus.SONGS[pass%6]);
            bus.trigger(pass%names.length,.58f,.45f,1.0f);
            check(bus.mix(out),"polyphony");
            for(short x:out)check(Math.abs(x)<=29200,"mixed peak");
            if(pass%90==0){
                bus.silence();check(!bus.mix(out),"mute");
                bus.select("stage_market");check(bus.mix(out),"resume");
            }
        }
        System.out.println("PASS 18 effects, six loops, stereo pan, rapid cues, stop/restart");
    }
}
