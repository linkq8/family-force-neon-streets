package com.familyforce.essa.tv;
import java.nio.*;

public final class ScoreAheadTest {
    public static void main(String[] args)throws Exception{
        ScoreAhead ahead=new ScoreAhead();
        ShortBuffer song=ByteBuffer.allocateDirect(12*MixBus.HZ).asShortBuffer();
        ShortBuffer stem=ByteBuffer.allocateDirect(6*MixBus.HZ).asShortBuffer();
        for(int i=0;i<MixBus.SONGS.length;i++){
            boolean layer=MixBus.layered(i);
            int bytes=ahead.bind(i,song,layer?stem:null);
            if(bytes!=(layer?6:4)*2*MixBus.HZ)throw new AssertionError("intro size");
        }
        for(District route:District.ALL){
            String expected=route.vehicle()?"boss_gulf":route==District.SUNDAE?"boss_sundae":"boss";
            if(!expected.equals(ScoreAhead.encounter(route.track)))throw new AssertionError(route);
        }
        if(ScoreAhead.encounter("menu")!=null||ScoreAhead.encounter("boss")!=null)
            throw new AssertionError("non-stage routing");
        if(new ScoreAhead().bind(0,ShortBuffer.allocate(32),null)!=0)
            throw new AssertionError("heap fallback");
        ahead.start();
        try{
            for(String key:MixBus.SONGS)ahead.cue(key);
            ahead.cue("stage_harbor");
            long until=System.nanoTime()+3_000_000_000L;
            while(!"stage_harbor".equals(ahead.completed)&&System.nanoTime()<until)Thread.sleep(5);
            if(!"stage_harbor".equals(ahead.completed)||stem.position()!=0||song.position()!=0)
                throw new AssertionError("score change");
        }finally{ahead.close();}
        System.out.println("PASS bounded startup, encounter routing, stems, heap fallback, cancellation and cursors");
    }
}
