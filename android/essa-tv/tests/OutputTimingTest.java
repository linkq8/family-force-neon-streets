package com.familyforce.essa.tv;
final class OutputTimingTest {
    static void check(boolean v){if(!v)throw new AssertionError();}
    public static void main(String[] x){
        OutputCadence cadence=new OutputCadence();long ns=1_000_000_000L;
        for(int t=0;t<300;t++)check(cadence.available(ns+=5_000_000L)==0);
        for(int t=0;t<8;t++)check(cadence.available(ns+=22_666_667L)==0);
        check(cadence.available(ns+=22_666_667L)==15_000_000L);
        check(cadence.retryNanos(ns+15_000_000L)==5_000_000L);
        check(cadence.retryNanos(ns+22_000_000L)==500_000L);
        check(cadence.available(ns+=45_000_000L)==0);
        check(cadence.retryNanos(ns)==1_000_000L);
        MixBus.OutputWindow win=new MixBus.OutputWindow();
        win.configure(720);
        for(int i=0;i<12;i++)check(win.adjust(720,3000,false)==720);
        check(win.adjust(720,3000,true)==1200);
        for(int i=0;i<200;i++)check(win.adjust(1200,3000,false)==1200);
        win.configure(2176);
        for(int i=0;i<30;i++)check(win.adjust(2176,3000,false)==2176);
        for(int i=0;i<30;i++)cadence.available(ns+=22_666_667L);
        check(cadence.available(ns+=22_666_667L)>16_000_000L);
        check(cadence.available(ns+=25_666_667L)==0);
        check(cadence.available(ns+=19_666_667L)==0);
        check(cadence.available(ns+=22_666_667L)==0);
        check(cadence.available(ns+=22_666_667L)>0);
        cadence.starved(ns);
        for(int i=0;i<500;i++)check(cadence.available(ns+=22_666_667L)==0);
        FrameClock c=new FrameClock();
        c.drawing(21_000_000L,false);check(!c.lighter&&!c.busy);
        c.drawing(10_000_000L,true);check(c.lighter&&!c.busy);
        c.drawing(14_000_000L,true);check(c.lighter&&c.busy);
        c.reset();check(!c.lighter&&!c.busy);
        System.out.println("PASS consumer timing, starvation fallback, fast routes, late-callback effect budget");
    }
}
