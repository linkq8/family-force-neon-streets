package com.familyforce.essa.tv;

/** Rendering is a pure function of distance and fixed-tick age, including mirrors and reflections. */
final class MarketMotion {
    private MarketMotion(){}
    // Each half starts at heel contact. Reuse only true passing phases between contacts.
    private static final int[] ESSA={12,13,StrikeMotion.COUNT,14,15,StrikeMotion.COUNT+1};
    private static final int[] FAMILY={8,9,9,10,12,11,13,13};
    private static final int[] LEFT={8,9,9,10,12,13,11,11};
    static int heroStep(Hero hero,float cycle,int face){
        if(hero==Hero.ESSA)return ESSA[(int)(cycle*6)%6];
        int i=(int)(cycle*8)&7;
        if(hero==Hero.ADAM)return 8+i;
        return hero==Hero.SULAIMAN&&face<0?LEFT[i]:FAMILY[i];
    }
    // Two smooth rises per cycle. Keep sprites rigid, shadows at the floor.
    static float lift(float cycle){
        float u=cycle*2;
        u-=Math.floor(u);
        return 12*u*(1-u);
    }
    private static float ease(float x){
        x=Math.max(0,Math.min(1,x));
        return x*x*(3-2*x);
    }
    static float pulse(int t,int start,int peak,int end){
        return t<peak?ease((t-start)/(float)(peak-start)):ease((end-t)/(float)(end-peak));
    }
    static int enemyKey(Fight.Enemy e){
        int t=e.age;
        switch(e.state){
            case Fight.READY:return e.moving?4+((int)(e.walk*4)&3):0;
            case Fight.WINDUP:return t*3<e.wind*2?1:8;
            case Fight.STRIKE:return t<3?8:t<7?9:t<12?2:t<16?9:t<20?1:0;
            case Fight.RECOIL:return e.ice>0||t<(e.boss?7:10)?3:1;
            case Fight.FALL:return t<7?3:t<15?10:11;
            default:return 0;
        }
    }
    static float brace(Fight.Enemy e){
        return e.state==Fight.WINDUP?ease(e.age/(float)e.wind):1-ease(e.age/6f);
    }
}
