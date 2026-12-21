package com.familyforce.essa.tv;

import static com.familyforce.essa.tv.Fight.*;
import static com.familyforce.essa.tv.GulfTest.check;

final class Runtime38Test {
    static void combat(){
        for(int sign:new int[]{-1,1}){
            check(twinRange(100,104*sign,134)&&!twinRange(100,105*sign,134),"twin base");
            check(twinRange(178,88*sign,134)&&!twinRange(178,89*sign,134),"rounded corner");
            check(!twinRange(179,0,134)&&!twinRange(-47,0,134),"reach");
            for(District d:District.ALL)if(!d.vehicle())for(Hero h:Hero.ALL)
                for(int move:new int[]{PUNCH,KICK}){
                    Fight f=WalkTest.setup(d,h,sign);
                    f.dx=sign;for(int n=0;n<8;n++)f.step();
                    f.press(move);f.step();
                    check(f.age==0&&f.plantWeight()==1,"contact "+h+" age "+f.age);
                    f.step();
                    check(f.age==1&&f.plantWeight()==1,"support held for second pose");
                    float previous=1;
                    for(int n=0;n<3;n++){
                        f.step();
                        check(f.plantWeight()<previous,"release");previous=f.plantWeight();
                    }
                    check(previous==0,"offset cleared");
                }
        }
        Fight f=new Fight();f.lineup(Hero.ALL,4);f.start(false);
        Enemy a=f.foes[0],b=f.foes[1];
        a.spawn(550,421,100,false,0);b.spawn(700,570,100,false,0);
        a.state=WINDUP;a.age=12;
        check(!f.canCommit(b),"stagger");a.age++;
        check(f.canCommit(b),"separate lanes");
        b.y=530;check(!f.canCommit(b),"stacked lanes");
        int normal=f.warningTicks(24);f.elite=true;
        check(f.warningTicks(24)<normal&&f.warningTicks(10)>=14,"reaction window");
        for(int i=1;i<4;i++)f.team[i].health=0;
        b.y=570;check(!f.canCommit(b)&&f.warningTicks(24)==normal,"last hero");
    }
    static void vehicles(){
        for(District d:District.ALL)if(d.vehicle())for(int index=0;index<4;index++){
            GulfTest.route=d;
            Gulf g=GulfTest.run(index,4).gulf;
            for(Gulf.Driver p:g.team)p.pickups=p.seat==index?0:4;
            check(g.nextSeat()==index,"catch-up seat");
            Gulf.Prop contested=new Gulf.Prop();
            contested.x=700;contested.y=g.team[index].y;
            Gulf.Driver adjacent=g.team[(index+1)%4];
            float old=adjacent.y;
            adjacent.y=contested.y;
            check(g.laneClaim(contested)==index,"priority before bumper");
            adjacent.y=old;
            check(g.laneClaim(contested)==-1,"no cross-lane capture");
            float y=g.lanes[1];
            g.prop(g.traps,Gulf.RAMP,1120,y,0);
            g.prop(g.traps,Gulf.MINE,1400,y,0);
            for(Gulf.Prop h:g.traps)check(h.hp==0||h.kind!=Gulf.MINE,"landing clearance");
            g.prop(g.items,Gulf.SHIELD,1450,y,0);
            int count=0;
            for(Gulf.Prop i:g.items)if(i.hp>0&&i.kind==Gulf.SHIELD){
                check(!g.blocked(i.x,i.y),"shield on trap");count++;
            }
            check(count==1,"shield retained");
            g=GulfTest.run(index,4).gulf;
            Crew.Input stick=new Crew.Input();
            for(int dir:new int[]{1,-1}){
                stick.right=dir==1;stick.left=!stick.right;
                for(int n=0;n<80;n++){stick.drive(g.team[index]);g.step();}
                check(g.team[index].offset==(dir==1?114:-100),"steer limits");
            }
        }
        GulfTest.route=District.GULF;
    }
    public static void main(String[] args){
        combat();vehicles();
        MixBus mix=new MixBus(2);
        for(int i=0;i<128;i++)check(mix.trigger(0,1,1,1,3),"boss cue");
        check(!mix.trigger(1,1,1,1,1),"fire cannot steal");
        System.out.println("PASS 96 attack transitions, twin edges, stagger, reaction, 12 vehicle setups, voice priority");
    }
}
