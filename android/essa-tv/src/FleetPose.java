package com.familyforce.essa.tv;

/** Sheet coordinates in pixels. The same transform places gun ports, reticles and shots. */
final class FleetPose {
    // x,y,w,h, aperture x, upper y, lower y
    static final int[] SKI={755,237,286,216,777,339,339};
    static final int[] SUB={1102,246,308,228,1116,372,372};
    static final int[] SHIP={656,241,383,240,678,350,402};
    static final int[] JET={666,215,409,276,679,412,412};
    static final int[] UAV={1084,222,423,276,1177,457,457};
    static final int[] FORT={1060,231,411,260,1081,356,404};
    static final int[][] SEA={SKI,SUB,SUB,SHIP}, SKY={JET,UAV,UAV,FORT};
    static int[] box(int route,int kind){return (route==1?SEA:SKY)[kind];}
    static float height(Gulf g,Gulf.Bot b){
        return g.rail*(b==g.boss?1.93f:b.carrier?1.51f:b.k==0?1.23f:1.18f);
    }
    static float muzzleX(Gulf g,Gulf.Bot b){
        int[] r=box(g.route,b.k);
        FleetKeys.Key key=FleetKeys.key(g,b);
        float tip=key==null?r[4]:key.tip;
        if(key!=null&&FleetKeys.index(g,b)==2)tip+=key.scale*FleetKeys.sleeve(g,b);
        return b.x+(b.rear?-1:1)*(tip-r[0]-.5f*r[2])*height(g,b)/r[3];
    }
    static float muzzleY(Gulf g,Gulf.Bot b){
        int[] r=box(g.route,b.k);
        float h=height(g,b);
        int port=b==g.boss&&b.leftGun>0&&b.count%2==0?5:6;
        FleetKeys.Key key=FleetKeys.key(g,b);
        float bore=key==null?r[port]:port==5?key.upper:key.lower;
        return b.y-(b==g.boss?h:g.rail+.5f*h)+(bore-r[1])*h/r[3];
    }
}
