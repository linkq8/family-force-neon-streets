package com.familyforce.essa.tv;

/** Display timestamps in nanoseconds, simulation at 60 Hz regardless of TV refresh. */
final class FrameClock {
    private static final long UNIT=1_000_000_000L;
    private long last=-1, remainder, window;
    private int late, stable;
    boolean lighter, busy;

    void reset(){
        last=-1;remainder=window=0;late=stable=0;lighter=busy=false;
    }
    // The callback may already be late even if its vsync timestamp is perfectly
    // periodic. Save bandwidth on this frame instead of waiting for a missed period.
    void drawing(long lag,boolean gameplay){
        if(!gameplay)return;
        if(lag>=7_000_000L){lighter=true;stable=0;}
        if(lag>=12_000_000L)busy=true;
    }
    int advance(long now, boolean gameplay){
        if(last<0){last=now;return 0;}
        if(now<=last)return 0;
        long dt=now-last;
        last=now;
        if(gameplay){
            window+=dt;
            if(dt>25_000_000L){
                late++;
                // Reduce ambient load before the next one-second sample. Combat stays at 60 Hz.
                if(late>=3||dt>48_000_000L)busy=true;
                lighter=true;stable=0;
            }
            if(window>=UNIT){
                // Restore effects in two steps, with hysteresis to avoid flicker.
                if(late>=2){lighter=true;stable=0;}
                else{
                    if(++stable>=2)busy=false;
                    if(stable>=4)lighter=false;
                }
                late=0;window=0;
            }
        }else{window=0;late=stable=0;}
        // Carry rounding error, including the fractional 60 Hz interval. Never run a
        // long catch-up loop after the OS has suspended this activity.
        remainder+=Math.min(dt,100_000_000L)*60;
        int ticks=(int)((remainder+UNIT/2)/UNIT);
        remainder-=ticks*UNIT;
        return ticks;
    }
}
