package com.familyforce.essa.tv;

/** Learn the consumer's cadence from successful writes after a full FIFO.
 * A typical phone pulls every 2-5 ms. Leave those devices alone. Large-burst
 * output paths can queue an entire extra tick if we mix the moment space opens.
 * Keep some audio queued, and let recent hits enter the rest of this burst. */
final class OutputCadence {
    private long last,period,disabledUntil;
    private int locked;
    private long jitter;
    void reset(){last=period=jitter=0;locked=0;}
    void starved(long now){reset();disabledUntil=now+12_000_000_000L;}
    // Do not wake the audio thread every millisecond between predictable
    // long pulls. Leave a full 2 ms for scheduler jitter. An effect can
    // always wake us sooner, and an underrun cancels prediction immediately.
    long retryNanos(long now){
        if(locked<8||now<disabledUntil||last>now)return 1_000_000L;
        return Math.max(500_000L,Math.min(5_000_000L,last+period-now-2_000_000L));
    }
    long available(long now){
        long dt=now-last;
        last=now;
        if(now<disabledUntil||dt<16_000_000||dt>26_000_000){
            locked=0;period=0;return 0;
        }
        // Preserve a trained period through a scheduling hiccup. Resume
        // just-in-time mixing only after two normal pulls. Starvation
        // still cancels prediction for the whole cooldown.
        long error=Math.abs(dt-period);
        // A single late wake must not erase a stable long-pull estimate.
        // Never defer this burst if the service arrived late.
        if(locked>=7&&error>2_000_000&&error<=5_000_000){
            // A late pull is often followed by an early one. Keep the lock,
            // but feed both immediately and retain the observed jitter.
            jitter=error;locked=7;return 0;
        }
        if(period==0||error>2_000_000){
            locked=1;period=dt;jitter=0;return 0;
        }
        jitter=Math.max(error,jitter*3/4);
        period+=(dt-period)/8;
        if(locked<8){locked++;return 0;}
        // On long, proven bursts leave a five millisecond mixing budget
        // plus measured jitter. Keep the conservative initial lock interval.
        if(locked<20)locked++;
        if(locked>=20&&period>=21_000_000L)
            return Math.min(period-5_000_000L-jitter,18_000_000L);
        // Keep at least 7 ms to generate and transfer the rest of a burst.
        return Math.min(period-7_000_000L-jitter,15_000_000L);
    }
}
