package com.familyforce.essa.tv;

/** Rendering is a pure function of distance and fixed-tick age, including mirrors and reflections. */
final class MarketMotion {
    private MarketMotion(){}
    // Each half starts at heel contact. Reuse only true passing phases between contacts.
    private static final int[] ESSA={12,13,14,15};
    private static final int[] FAMILY={8,9,9,10,12,11,13,13};
    private static final int[] LEFT={8,9,9,10,12,13,11,11};
    // Animation only. Fight advances phase by distance / stride and
    // Footwork uses the same distance for the stance foot. A longer
    // cycle keeps the support foot planted at the original map speed.
    private static final float WALK_CADENCE=.82f;
    static float stride(Hero hero){
        return (hero==Hero.ESSA?172f:239f*hero.scale)/WALK_CADENCE;
    }
    static int heroStep(Hero hero,float cycle,int face){
        if(hero==Hero.ESSA)return ESSA[(int)(cycle*4+.5f)&3];
        int i=(int)(cycle*8)&7;
        if(hero==Hero.ADAM)return 8+((int)(cycle*8+.5f)&7);
        return hero==Hero.SULAIMAN&&face<0?LEFT[i]:FAMILY[i];
    }
    // 16 lateral weight samples per cycle. These only move the upper body,
    // leaving the true opposite contacts and their foot heights untouched.
    private static final float[] SWAY={0,.36f,.68f,.91f,1,.91f,.68f,.36f,0,-.36f,-.68f,-.91f,-1,-.91f,-.68f,-.36f};
    static float sway(float cycle){
        float u=cycle*16;
        int i=(int)u;
        return SWAY[i&15]+(u-i)*(SWAY[(i+1)&15]-SWAY[i&15]);
    }
    static float lean(Fight h){
        if(h.action==Fight.FREE){
            if(h.walkingPose()||h.pivot>0)return 0;
            return .38f*(float)Math.sin(h.clock*.083+h.hero.ordinal());
        }
        if(h.action!=Fight.PUNCH&&h.action!=Fight.KICK)return 0;
        int hit=h.action==Fight.PUNCH?7:11;
        return -1.2f*pulse(h.age,0,3,hit)+2.45f*pulse(h.age,3,hit,hit+6)
            -.78f*pulse(h.age,hit+4,hit+7,h.duration);
    }
    // Two smooth rises per cycle. Keep sprites rigid, shadows at the floor.
    static float lift(float cycle){
        float u=cycle*2;
        u-=Math.floor(u);
        return 12*u*(1-u);
    }
    static float ease(float x){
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
