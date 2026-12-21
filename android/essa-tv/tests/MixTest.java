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
        MixBus speech=new MixBus(5);short[] wave=new short[MixBus.FRAMES*2];
        speech.clips[4]=new short[6000];
        for(int n=0;n<4;n++){
            ShortBuffer line=pcm(a[0],"Districts/call"+n+".wav",44);
            speech.clips[n]=new short[line.remaining()];line.get(speech.clips[n]);
            speech.call(n);long cue=speech.cueFrame;check(speech.mix(wave),"first block");speech.call(n);
            check(speech.cueFrame==cue,"voice cooldown");
            for(int j=0;j<8;j++)speech.trigger(4,1,1,1);
            int peak=0,blocks=0;
            while(speech.mix(wave)){
                for(short v:wave)peak=Math.max(peak,Math.abs((int)v));
                check(++blocks<250,"call ends");
            }
            check(peak>500&&peak<=29200&&blocks>35,"speech despite eight busy voices");
            speech.silence();
        }
        System.out.println("PASS four calls, reserved channel, cooldown, peak and reset");
        MixBus.OutputWindow window=new MixBus.OutputWindow();
        int size=window.adjust(1440,2000,true);
        check(size==1920,"one block of recovery");
        for(int i=0;i<9;i++)check(window.adjust(size,2000,false)==size,"recovery hold");
        size=window.adjust(size,2000,true);
        check(size==2000,"capacity and timer reset");
        for(int i=1;i<=50;i++){
            size=window.adjust(size,2000,false);
            check(size==Math.max(1200,2000-240*(i/10)),"gradual latency recovery");
        }
        check(window.adjust(960,960,false)==960,"small device buffer");
        System.out.println("PASS bounded output recovery and gradual return to 25 ms");
        String[] names={"confirm","punch","damage","kick","victory","move","guard","parry","ready","gate","alert","quake","defeat","air","titan","smash","blizzard","sky","Bazaar/fx1","Bazaar/fx2","Bazaar/fx3","Bazaar/fx4","Bazaar/fx5","Bazaar/fx6","Bazaar/fx7","Bazaar/fx8"};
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
        bus.intensity=.36f;
        for(int k=0;k<MixBus.SONGS.length;k++){
            String song=MixBus.SONGS[k];
            ShortBuffer data=pcm(a[0],song+".pcm",0);
            check(data.remaining()%2==0&&data.remaining()>=48000*(song.equals("win")?30:40),song);
            if(MixBus.layered(k)){
                bus.stems[k]=pcm(a[0],"Score/"+song+".pcm",0);
                check(bus.stems[k].limit()*2==data.limit(),"sync "+song);
            }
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
            if(pass%23==0)bus.select(MixBus.SONGS[pass%MixBus.SONGS.length]);
            bus.trigger(pass%names.length,.58f,.45f,1.0f);
            check(bus.mix(out),"polyphony");
            for(short x:out)check(Math.abs(x)<=29200,"mixed peak");
            if(pass%90==0){
                bus.silence();check(!bus.mix(out),"mute");
                bus.select("stage_market");check(bus.mix(out),"resume");
            }
        }
        for(int round=0;round<32;round++){
            bus.select(round%2==0?"boss_sundae":"boss");
            check(bus.mix(out),"boss clock");
            bus.select(round%2==0?"win":"loss");
            bus.trigger(4,.78f,.78f,1);
            long first=bus.cueFrame;
            for(int i=0;i<36;i++)check(bus.mix(out),"continuous victory cue");
            bus.trigger(0,.2f,.2f,1);
            check(bus.cueFrame-first==36*MixBus.FRAMES,"continuous output cursor");
        }
        System.out.println("PASS continuous boss-to-result transition and cue clock");
        System.out.println("PASS 26 effects, 14 loops, stereo pan, rapid cues, stop/restart");
    }
}
