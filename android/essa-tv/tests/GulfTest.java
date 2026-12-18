package com.familyforce.essa.tv;

import static java.lang.Math.*;
import static com.familyforce.essa.tv.Gulf.*;

final class GulfTest {
    static void check(boolean value,String label){if(!value)throw new AssertionError(label);}
    static District route=District.GULF;
    static Fight run(int first,int n){
        Fight f=new Fight();
        Hero[] roster=new Hero[n];
        for(int i=0;i<n;i++)roster[i]=Hero.ALL[(first+i)%4];
        f.lineup(roster,n);f.district=route;f.start(false);
        return f;
    }
    // Route through normal driving controls without changing health, damage or timing.
    static void drive(Gulf g,Crew crew){
        int assigned=0;
        for(Driver p:g.team){
            if(p.hp==0)continue;
            int pick=0;float top=-10000;boolean jump=false;
            for(int i=0;i<g.lanes.length;i++){
                int y=g.lanes[i];float score=-abs(p.y-y)*.2f;
                for(Prop h:g.items)if(h.hp>0&&h.x>p.x-55&&h.x<p.x+525&&abs(h.y-y)<36&&h.kind!=COIN){
                    score+=h.kind==GEAR&&g.level<4?290:h.kind==REPAIR&&p.hp<55?330:130;break;
                }
                for(Bot b:g.bots)if(b.hp>0&&b.x>p.x+110&&b.x<1320&&abs(y-g.rail-b.cy)<(b==g.boss?64:42)){
                    score+=b==g.boss?330:155-b.x*.033f;
                    if(b.tell>0&&b.tell<26&&b.pattern==0&&abs(b.ty-y)<60)score-=125;
                }
                for(Prop h:g.traps)if(h.hp>0&&h.x>p.x-58&&h.x<p.x+610&&h.kind!=RAMP){
                    if(abs(h.y-y)<40)score-=p.lock>21?300:65;
                    if(h.x-p.x<g.speed*24+45&&h.x>p.x+70&&abs(h.y-p.y)<56)jump=true;
                }
                if((assigned&(1<<i))!=0&&g.boss==null)score-=98;
                if(score>top){top=score;pick=i;}
            }
            assigned|=1<<pick;
            for(Shot s:g.shots)if(s.power>0&&s.owner<0&&s.x>p.x+80&&s.x<p.x+212&&abs(s.y-p.y+g.rail*.52f)<64)jump=true;
            Crew.Input input=crew.input[p.seat];
            float target=g.boss==null?g.lanes[pick]:g.boss.y;
            if(g.boss!=null&&g.boss.phase==2){target=g.lanes[1];jump=p.jump==0&&p.lock==0;}
            else if(g.boss==null&&p.seat==0){
                for(Prop h:g.traps)if(h.hp>0&&h.kind==RAMP&&h.x>p.x-72&&h.x<p.x+745){
                    target=h.y;jump=false;
                }
                if(p.ramp>0)target=p.y;
            }
            input.y=Fight.clamp((target-p.y)/27,-1,1);input.r2=true;input.hop=jump;
        }
    }
    static int race(int id,int n,int hz){
        Fight f=run(id,n);Gulf g=f.gulf;Crew c=new Crew();
        FrameClock clock=new FrameClock();int frame=0,mask=0,pulses=0;
        while(!f.won&&!f.lost&&frame<hz*200){
            int count=clock.advance(1_000_000_000L*frame++/hz,true);
            while(count-->0){
                if(g.tick%6==0)drive(g,c);
                for(Driver p:g.team)c.input[p.seat].drive(p);
                f.step();mask|=1<<f.wave;
                Breakup b=f.breakup;
                if(b.pulse()){
                    check(b.index==pulses&&b.age==Breakup.TIME[pulses],"one sound per explosion");
                    check(Float.isFinite(b.cx(b.index))&&b.cy(b.index)<=585,"blast coordinates");
                    pulses++;
                }
                if(g.route!=0)for(Shot s:g.shots)if(s.power>0&&s.owner<0&&s.age==1){
                    boolean matched=false;
                    for(Bot bot:g.bots)if(bot.shotTick==g.tick&&s.x==bot.firedX&&s.y==bot.firedY)matched=true;
                    check(matched,"enemy shot starts at the telegraphed muzzle");
                }
                for(Shot s:g.shots)if(s.power>0&&s.owner>=0){
                    Driver p=g.team[s.owner];
                    check(s.vy==0&&s.vx>0,"horizontal");
                    if(s.age==1)check((s.x==p.muzzleX(false)&&s.y==p.muzzleY(false))||(s.x==p.muzzleX(true)&&s.y==p.muzzleY(true)),"muzzle");
                }
            }
        }
        check(f.won&&mask==15&&g.boss.hp==0&&g.level>=3,"finish "+route+" "+id+" "+n+" "+g.tick+" "+g.level);
        check(pulses==10&&f.breakup.age==Breakup.END+1,"complete chain");
        for(Driver d:g.team)if(d.hp>0)check(d.jump==0&&d.z==0,"winner landed");
        int score=f.score;
        Save original=g.checkpoint;
        check(f.checkpoint==3&&original!=null&&"boss_gulf".equals(f.song()),"boss checkpoint");
        f.retry();
        check(f.breakup.age==0&&!f.breakup.pulse(),"retry cleared chain");
        check(f.gulf!=g&&f.gulf.tick==g.duration&&f.gulf.boss.hp==f.gulf.boss.max&&
            f.gulf.level==original.level&&f.score==original.score&&f.gulf.kills==original.kills,"checkpoint inventory");
        return score;
    }
    static void ports(){
        route=District.OCEAN;
        Gulf g=run(3,1).gulf;Driver d=g.team[0];
        int mask=0;
        d.fire=true;
        for(int i=0;i<12;i++){
            g.step();
            if(d.cool!=4)continue;
            mask|=1<<d.port;
            int dx=(d.port==1?1665:1673)-1169-271,dy=380+11*d.port-d.car.base;
            float x=d.x+d.scale*(dx*(float)cos(d.angle)-dy*(float)sin(d.angle));
            float y=d.y-d.z+d.bounce+d.scale*(dx*(float)sin(d.angle)+dy*(float)cos(d.angle));
            boolean found=false;
            for(Shot s:g.shots)if(s.power>0&&s.age==1&&abs(s.x-x)<.01&&abs(s.y-y)<.01)found=true;
            check(found,"rotary bore "+d.port);
        }
        check(mask==7,"all three barrels");route=District.GULF;
    }
    private static void districts(){
        Fight f=run(0,3);Gulf g=f.gulf;
        for(int i=0;i<FORKS.length;i++){
            g.tick=FORKS[i];g.routes();g.tick++;
            check(g.fork==i,"fork active");
            for(Driver p:g.team){
                p.x=200;p.y=g.lanes[p.seat==2?3:0];p.z=p.seat==2?0:48;
            }
            g.forkX=204;g.routes();g.routes();
            check(f.relics==i+1,"shared gate pays once");
            check(g.team[2].magnet>0&&g.team[0].weapon==BONUS[i]&&g.team[1].weapon==BONUS[i],"both routes");
        }
        g.tick=DURATION-1;f.step();check(g.checkpoint!=null,"titan checkpoint");
        f.retry();check(f.relics==3&&f.fallen,"keep gold but lose clean medal on retry");
        System.out.println("PASS all three road forks, co-op rewards, banked gold");
    }
    public static void main(String[] args){
        ports();districts();
        for(District district:District.ALL)if(district.vehicle()){
            route=district;Fight demo=run(0,1);Gulf road=demo.gulf;Driver pilot=road.team[0];
            boolean carrier=false,drop=false,sub=false,surfaced=false,wing=false,tracking=false,cover=false;
            Bot diver=null;
            for(int i=0;i<road.duration;i++){
                pilot.inv=500;demo.step();
                for(Bot robot:road.bots)if(robot.hp>0){
                    carrier|=robot.carrier;drop|=robot.carrier&&robot.age>92;
                    if(robot.sub>0&&diver==null)diver=robot;
                    sub|=robot.sub>0;surfaced|=robot==diver&&robot.sub==0;
                    wing|=robot.formation;
                }
                for(Shot shot:road.shots)tracking|=shot.power>0&&shot.owner<0&&shot.tracker>=0;
                cover|=pilot.cover>0;
            }
            check(road.route==0?carrier&&drop:road.route==1?sub&&surfaced:wing&&tracking&&cover,
                "route events "+district+" "+carrier+" "+drop+" "+sub+" "+surfaced+" "+wing+" "+tracking+" "+cover);
        }
        System.out.println("PASS carrier, diving and surfacing, V flight, limited tracking and cloud cover");
        for(District d:District.ALL)if(d.vehicle()){
        route=d;
        for(int n=1;n<=4;n++)for(int id=0;id<4;id++){
            int reference=race(id,n,60);
            check(race(id,n,30)==reference&&race(id,n,120)==reference,"frame independence");
        }
        System.out.println("PASS "+route+" 48 clears");}
        route=District.GULF;
        Fight f=run(0,1);Gulf g=f.gulf;Driver p=g.team[0];
        for(int t=0;t<11000&&!f.lost;t++)f.step();
        check(f.lost,"idle loss");f.start(false);g=f.gulf;p=g.team[0];
        check(p.hp==100&&g.tick==0&&g.score==0,"restart");
        g.prop(g.items,TRIPLE,p.x,p.y,0);f.step();check(p.weapon==TRIPLE,"upgrade");
        p.time=1;p.jumpRequest=true;p.fire=true;f.step();check(p.weapon==0&&p.z>0,"expire / jump");
        for(int t=0;t<12;t++)f.step();
        g.prop(g.traps,MINE,p.x,p.y,0);f.step();check(p.hp==100&&g.near==1,"mine hop");
        f.district=District.TRANSIT;f.start(false);check(f.gulf==null&&f.foes[0].hp>0,"next stage");
        System.out.println("PASS Gulf: 48 clears at 30/60/120Hz, 1-4P, 4 heroes, boss, muzzle, defeat, reset, upgrade, jump, transit");
    }
}
