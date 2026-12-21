package com.familyforce.essa.tv;

/** Drawn action frames in the native sheets. Each pose is registered around
 * the keel, eye, jet intake or reactor, independent of the moving weapon.
 * Coordinates are shared by the renderer, warning sight and projectile. */
final class FleetKeys {
    static final String[] FILES={"surf02","air02","twin19","twin20"};
    static final class Key {
        final int page,l,t,r,b;
        final float scale,x,y,tip,upper,lower;
        Key(int page,int l,int t,int r,int b,float scale,int ax,int ay,int px,int py,int gun,int upper,int lower){
            this.page=page;this.l=l;this.t=t;this.r=r;this.b=b;
            this.scale=scale;
            x=px-scale*(ax-l);y=py-scale*(ay-t);
            tip=x+(gun-l)*scale;
            this.upper=y+(upper-t)*scale;this.lower=y+(lower-t)*scale;
        }
    }
    // First two keys are load and brace, then extension and recovery.
    static final Key[] SKI={
        new Key(0,735,246,875,356,2.18f,805,346,900,443,751,304,304),
        new Key(0,928,234,1063,356,2.18f,996,346,900,443,943,292,292),
        new Key(0,1077,238,1258,356,2.18f,1189,346,900,443,1097,289,289),
        new Key(0,1305,233,1442,356,2.18f,1374,346,900,443,1322,290,290)};
    static final Key[] SUB={
        new Key(0,717,376,878,483,2.02f,750,428,1163,366,730,429,429),
        new Key(0,910,359,1070,483,2.02f,943,428,1163,366,923,429,429),
        new Key(0,1103,359,1264,502,2.02f,1136,428,1163,366,1116,429,429),
        new Key(0,1295,376,1456,483,2.02f,1328,428,1163,366,1308,429,429)};
    static final Key[] JET={
        new Key(1,710,245,878,361,2.62f,722,326,679,412,722,326,326),
        new Key(1,904,245,1072,365,2.62f,916,326,679,412,916,326,326),
        new Key(1,1098,253,1266,365,2.62f,1110,326,679,412,1110,326,326),
        new Key(1,1292,242,1463,362,2.62f,1304,326,679,412,1304,326,326)};
    static final Key[] UAV={
        new Key(1,721,371,878,483,2.78f,778,430,1240,364,756,460,460),
        new Key(1,910,370,1073,483,2.78f,971,430,1240,364,950,460,460),
        new Key(1,1096,370,1270,483,2.78f,1165,430,1240,364,1113,460,460),
        new Key(1,1292,370,1463,483,2.78f,1357,430,1240,364,1337,460,460)};
    static final Key[] SHIP={
        new Key(2,602,300,794,433,1.83f,709,376,896,386,620,358,388),
        new Key(3,587,296,795,424,1.83f,715,370,896,386,605,353,381),
        new Key(3,808,285,1057,424,1.83f,974,370,896,386,827,353,381),
        new Key(2,810,289,1065,433,1.83f,976,376,896,386,829,358,388)};
    static final Key[] FORT={
        new Key(2,1088,299,1312,433,1.83f,1206,377,1292,386,1106,359,388),
        new Key(3,1094,290,1316,424,1.83f,1217,370,1292,386,1112,353,381),
        new Key(3,1332,285,1586,424,1.83f,1485,370,1292,386,1351,353,381),
        new Key(2,1331,292,1576,433,1.83f,1469,377,1292,386,1349,359,388)};
    private static final Key[][][] SETS={{SKI,SUB,SUB,SHIP},{JET,UAV,UAV,FORT}};
    static Key[] frames(int route,int kind){return SETS[route-1][kind];}

    // One timeline in simulation ticks, never a timer advanced by drawing.
    // -1 returns to the fully articulated cruising rig between attacks.
    static int index(Gulf g,Gulf.Bot bot){
        boolean boss=bot==g.boss;
        if(bot.tell>0){
            if(bot.tell<= (boss?8:6))return 2;
            if(bot.tell<= (boss?19:16))return 1;
            if(bot.tell<= (boss?28:24))return 0;
            return -1;
        }
        if(boss&&g.beam>0&&bot.pattern==3)return g.beam>5?2:3;
        int event=Math.max(bot.shotTick,bot.releaseTick);
        if(event>0){
            int elapsed=g.tick-event;
            if(elapsed>=0&&elapsed< (boss?4:3))return 2;
            if(elapsed>=0&&elapsed< (boss?9:11))return 3;
            if(elapsed>=0&&elapsed< (boss?15:17))return 0;
        }
        if(bot.ram){
            // Bank out of the lunge rather than freezing the attack key.
            int run=g.tick-bot.releaseTick;
            return run<19?2:run<26?1:run<34?0:-1;
        }
        if(bot.hit>0)return boss?0:3;
        if(!boss){
            // Fast pass on entry and a second bank on changing lanes.
            int t=bot.age;
            if(t>=5&&t<21)return t<13?0:1;
            if(bot.k==1&&t>=102&&t<119)return t<110?1:0;
        }
        return -1;
    }
    // How many native pixels of the telescoping tube are still sheathed.
    // The lip and its warning light move together up to the contact tick.
    static int sleeve(Gulf g,Gulf.Bot b){
        if(b.tell<=1||b.pattern!=0)return 0;
        int length=b==g.boss?27:b.k!=0?(g.route==2?20:0):g.route==1?20:0;
        float t=(b.tell-1)/(b==g.boss?7f:5f);
        return Math.round(length*MarketMotion.ease(t));
    }
    static Key key(Gulf g,Gulf.Bot b){
        int i=index(g,b);
        return i<0?null:frames(g.route,b.k)[i];
    }
}
