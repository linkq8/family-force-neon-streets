package com.familyforce.essa.tv;
/** Walk away from an isolated target, release, then deliberately return. */
public class WalkTest {
    static Fight setup(District d,Hero h,int target){
        Fight f=new Fight();f.district=d;f.hero=h;f.start(false);
        f.x=640;f.y=535;
        for(Fight.Enemy e:f.foes)e.spawn(0,0,0,false,0);
        f.foes[0].spawn(target==1?1150:130,535,100,false,0);
        f.foes[0].ice=900;f.foes[0].state=Fight.READY;
        f.tableLife=0;f.crateHits=2;
        return f;
    }
    public static void main(String[] args){
        int runs=0,turns=0,attacks=0;
        for(District d:District.ALL)if(!d.vehicle())for(Hero h:Hero.ALL)for(int target:new int[]{-1,1}){
            Fight f=setup(d,h,target);
            for(int t=0;t<158;t++){
                int dir=t<40?-target:t<100?0:t<140?target:0;
                float before=f.x;
                f.dx=dir;f.dy=0;f.step();
                if(f.moving!=(dir!=0)||Math.abs(f.x-before-dir*h.speed*5.9f)>.002f||dir!=0&&f.face!=dir)
                    throw new AssertionError(d+" "+h+" tick="+t+" face="+f.face+" dx="+(f.x-before));
                if(t>=40&&t<100&&f.face==target)turns++;
                if(t>=40&&t<100&&f.settling!=Math.max(0,43-t))throw new AssertionError("settle");
            }
            if(Math.abs(f.x-640)>.01)throw new AssertionError("drift");
            for(int move:new int[]{Fight.PUNCH,Fight.KICK})for(int dir:new int[]{0,-target}){
                f=setup(d,h,target);f.dx=-target;f.step();
                f.dx=0;f.step();f.dx=dir;f.press(move);f.step();
                if(f.face!=(dir==0?target:dir)||f.action!=move||f.settling!=0||f.walkingPose())
                    throw new AssertionError("attack facing or timing "+h);
                attacks++;
            }
            runs++;
        }
        if(turns!=0||runs!=48)throw new AssertionError("automatic turn");
        System.out.printf("%d routes. Unrequested turns over 60 ticks each = %d. Immediate attacks = %d%n",runs,turns,attacks);
    }
}
