package com.familyforce.essa.tv;

/** Animation keys indexed by simulation age. Hit stop holds the exact contact pose. */
final class StrikeMotion {
    private StrikeMotion(){}
    static final int READY=0, LOAD=1, EXTEND=2, KICK=3, AIR=11;
    static final int SHORT=16, JAB=17, KNEE=18, UNFOLD=19,
        WIND=20, TURN=21, DRIVE=22, CROSS=23, COUNT=24;

    // At age 7 the far arm lands. As it returns the near shoulder starts the cross.
    private static final int[] BOX={
        READY,WIND,WIND,SHORT,SHORT,SHORT,EXTEND,JAB,JAB,SHORT,
        TURN,DRIVE,CROSS,CROSS,DRIVE,DRIVE,TURN,TURN,READY,READY
    };
    private static final int[] LEG={
        READY,WIND,WIND,READY,KNEE,KNEE,KNEE,UNFOLD,UNFOLD,UNFOLD,
        KICK,KICK,KICK,KICK,UNFOLD,UNFOLD,UNFOLD,KNEE,KNEE,KNEE,
        KNEE,READY,READY,READY,READY,READY,READY
    };
    static int key(int action,int age,boolean airborneArt){
        if(action==Fight.PUNCH)return BOX[age];
        if(action==Fight.KICK)return LEG[age];
        if(age<3)return LOAD;
        if(age<6)return READY;
        if(age<11)return KNEE;
        if(age<15)return UNFOLD;
        if(age<21)return airborneArt?AIR:KICK;
        if(age<24)return UNFOLD;
        if(age<29)return KNEE;
        return age<32?READY:LOAD;
    }

    // Short weight transfer and recovery. Never changes the fighter's lane or reach.
    private static final int[] HAND_SHIFT={
        0,-3,-5,-5,-3,0,2,8,6,1,1,5,11,10,7,4,2,1,0,0
    };
    private static final int[] FOOT_SHIFT={
        0,-3,-5,-5,-5,-4,-3,-2,0,2,5,6,6,5,4,3,2,1,0,-1,-2,-2,-1,0,0,0,0
    };
    static float shift(Fight f){
        int delta=f.action==Fight.PUNCH?HAND_SHIFT[f.age]:f.action==Fight.KICK?FOOT_SHIFT[f.age]:0;
        return f.face*delta*f.hero.scale;
    }
}
