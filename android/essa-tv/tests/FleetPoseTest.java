package com.familyforce.essa.tv;

/** Independent reference coordinates from original rigs and new extended frames. */
final class FleetPoseTest {
    public static void main(String[] args){
        int[][] ports={{777,339,339},{1116,372,372},{1116,372,372},{678,350,402},
                       {679,412,412},{1177,457,457},{1177,457,457},{1081,356,404}};
        // Observed offsets of open muzzle centres from keel / eye / core
        // in native action-page pixels. Do not derive from Key metadata.
        float[][] fired={{900-92*2.18f,443-57*2.18f,443-57*2.18f},
            {1163-20*2.02f,366+2.02f,366+2.02f},{1163-20*2.02f,366+2.02f,366+2.02f},
            {896-147*1.83f,386-17*1.83f,386+11*1.83f},
            {679,412,412},{1240-52*2.78f,364+30*2.78f,364+30*2.78f},
            {1240-52*2.78f,364+30*2.78f,364+30*2.78f},
            {1292-134*1.83f,386-17*1.83f,386+11*1.83f}};
        int n=0;
        for(District d:new District[]{District.OCEAN,District.SKY})for(int size=1;size<=4;size++){
            Gulf g=RelayTest.game(d,size,0).gulf;
            for(int i=0;i<4;i++){
                Gulf.Bot b=g.spawn(i,1,976);
                int[] frame=FleetPose.box(g.route,i),port=ports[4*(g.route-1)+i];
                b.pattern=0;
                float prev=Float.MAX_VALUE;
                for(int tell=i==3?8:6;tell>=1;tell--){
                    b.tell=tell;
                    float offset=g.barrelX(b)-b.x;
                    if(offset>prev+.01f)throw new AssertionError("barrel reverses");
                    prev=offset;
                }
                int mask=0;
                for(int t=0;t<80;t++){
                    g.tick=200+t;b.age=150+t;
                    b.tell=Math.max(0,55-t);
                    b.shotTick=t>=55?255:0;
                    int key=FleetKeys.index(g,b);
                    if(key!=FleetKeys.index(g,b))throw new AssertionError("drawing changes pose");
                    mask|=1<<(key+1);
                    if(t==55&&key!=2)throw new AssertionError("wrong contact");
                }
                if(mask!=31)throw new AssertionError("missing pose");
                b.shotTick=0;
                for(int k=0;k<8;k++){
                    b.count=k&1;b.carrier=(k&2)>0;b.rear=(k&4)>0;
                    float h=g.rail*(i==3?1.93f:b.carrier?1.51f:i==0?1.23f:1.18f);
                    float x=(g.barrelX(b)-b.x)*(b.rear?-1:1)*frame[3]/h+frame[0]+frame[2]*.5f;
                    float y=(g.barrelY(b)-b.y+(i==3?h:g.rail+h*.5f))*frame[3]/h+frame[1];
                    if(Math.abs(x-port[0])>.01f||Math.abs(y-port[1+b.count])>.01f)throw new AssertionError(d+" "+i);
                    float[] ref=fired[4*(g.route-1)+i];
                    for(int phase=0;phase<2;phase++){
                        b.tell=phase==0?1:0;b.shotTick=phase==1?g.tick:0;
                        float sx=(g.barrelX(b)-b.x)*(b.rear?-1:1)*frame[3]/h+frame[0]+frame[2]*.5f;
                        float sy=(g.barrelY(b)-b.y+(i==3?h:g.rail+h*.5f))*frame[3]/h+frame[1];
                        if(Math.abs(sx-ref[0])>.01f||Math.abs(sy-ref[1+b.count])>.01f)
                            throw new AssertionError("muzzle "+i+" "+sx+" "+sy);
                    }
                    b.shotTick=0;n++;
                }
            }
        }
        System.out.println("PASS "+n+" idle + 512 sight/fire transforms, both directions and boss ports");
    }
}
