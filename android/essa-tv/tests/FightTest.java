package com.familyforce.essa.tv;

import static com.familyforce.essa.tv.Fight.*;
import static android.view.KeyEvent.*;

final class FightTest {
    static int checks;
    static void check(boolean test,String msg){checks++;if(!test)throw new AssertionError(msg);}
    static void ticks(Fight f,int n){for(int i=0;i<n;i++)f.step();}
    static Fight target(int side){
        Fight f=new Fight(); f.start(true);f.x=640;
        f.foes[0].x=f.x+108*side;f.foes[0].y=f.y;
        return f;
    }
    static void strike(Fight f){
        Enemy e=f.foes[0];e.state=STRIKE;e.age=7;e.face=-1;f.step();
    }
    static void marketAnimation(){
        for(Hero hero:Hero.ALL)for(int face:new int[]{-1,1}){
            int mask=0;
            for(int i=0;i<240;i++){
                float phase=i/240f;
                int k=MarketMotion.heroStep(hero,phase,face);
                boolean valid=hero==Hero.ESSA?(k>=12&&k<=15):
                    k>=8&&k<=(hero==Hero.ADAM?15:13);
                check(valid,"walk source window");
                mask|=1<<k;
                check(k!=MarketMotion.heroStep(hero,(phase+.5f)%1,face),"opposite gait keys");
                float lift=MarketMotion.lift(phase);
                check(lift>=0&&lift<=3.001f,"ground clearance");
            }
            check(Integer.bitCount(mask)==(hero==Hero.ADAM?8:hero==Hero.ESSA?4:6),"selected stride count");
            check(MarketMotion.lift(0)==0&&MarketMotion.lift(.5f)==0,"heel contact");
        }
        for(int type=0;type<3;type++){
            Enemy e=new Enemy();e.type=type;e.boss=type==2;e.wind=27;
            int mask=0;
            for(int state:new int[]{READY,WINDUP,STRIKE,RECOIL,FALL}){
                e.state=state;
                for(int i=0;i<56;i++){
                    e.age=i;e.walk=(i%16)/16f;e.moving=state==READY&&i>0;
                    int k=MarketMotion.enemyKey(e);
                    check(k>=0&&k<12,"enemy window");mask|=1<<k;
                    if(state==STRIKE&&i==8)check(k==2,"enemy strike synced to damage");
                    if(state==FALL&&i>=15)check(k==11,"remain down");
                }
            }
            check(Integer.bitCount(mask)==12,"complete enemy animation set");
            e.state=WINDUP;e.age=e.wind;float end=MarketMotion.brace(e);
            e.state=STRIKE;e.age=0;check(end==MarketMotion.brace(e),"windup continuity");
            e.state=RECOIL;e.ice=10;e.age=14;check(MarketMotion.enemyKey(e)==3,"ice hold");
        }
    }
    static void strikeKeys(){
        for(Hero hero:Hero.ALL)for(int side:new int[]{-1,1})for(int action:new int[]{PUNCH,KICK,LEAP}){
            Fight f=target(side);f.hero=hero;f.press(action);
            int contacts=0,frames=0,mask=0,last=-1;
            for(int i=0;i<50;i++){
                boolean held=f.freeze>0;
                int score=f.score;
                f.step();
                if(f.action!=action)break;
                int key=StrikeMotion.key(action,f.age,hero==Hero.ESSA||hero==Hero.ADAM);
                check(key>=0&&key<StrikeMotion.COUNT&&!(key>=8&&key<16&&hero!=Hero.ESSA&&hero!=Hero.ADAM),"valid pose");
                if(held)check(key==last,"pose changed during hit stop");
                if(action==PUNCH&&f.age==8)check(key==StrikeMotion.JAB,"no heel snap after jab");
                if(action==PUNCH&&f.age>=6&&f.age<=14)check(key!=0,"unexpected guard reset");
                if(score!=f.score){
                    int expected=action==PUNCH?(contacts==0?StrikeMotion.JAB:StrikeMotion.CROSS):
                        action==LEAP&&(hero==Hero.ESSA||hero==Hero.ADAM)?StrikeMotion.AIR:StrikeMotion.KICK;
                    check(key==expected,"contact drawing");
                    contacts++;
                }
                if(!held)frames++;
                mask|=1<<key;
                last=key;
            }
            check(frames==(action==PUNCH?20:action==KICK?27:34),"strike duration");
            check(contacts==(action==PUNCH?2:1),"strike contacts");
            check(Integer.bitCount(mask)==(action==PUNCH?8:5),"unique drawings");
        }
    }
    static void testContact(){
        for(int side:new int[]{-1,1}){
            Fight f=target(side);
            f.press(PUNCH);ticks(f,7);
            check(f.score==0&&f.face==side,"windup");
            f.step();check(f.score==60,"jab");
            ticks(f,2);check(f.score==60,"no repeated contact during freeze");
            ticks(f,8);check(f.score==140&&f.chain==2,"double");
            f.press(KICK);ticks(f,31);
            check(f.score==480&&f.chain==3,"buffered kick finish");
            f=target(side);f.foes[0].y=625;f.y=438;f.press(KICK);ticks(f,15);
            check(f.score==0,"different lane");
            f=target(side);f.press(PUNCH);ticks(f,3);f.press(KICK);ticks(f,44);
            check(f.score==140,"early buffer expires");
        }
        Fight f=target(1);f.guard=true;strike(f);
        check(f.health==120&&f.foes[0].state==RECOIL,"timed parry");
        f=target(1);f.guard=true;ticks(f,15);strike(f);
        check(f.health==120&&f.foes[0].state==STRIKE,"late guard");
        f=target(1);f.press(LEAP);ticks(f,13);strike(f);check(f.health==120,"air evade");
        f=target(1);f.press(DASH);strike(f);check(f.health==120&&f.invincible>0,"dodge");
        ticks(f,36);f.foes[0].y=f.y;strike(f);check(f.health==110,"invulnerability expires");
        f=target(1);f.practice=false;f.power=50;f.foes[0].x=f.x+205;f.press(BURST);ticks(f,24);check(f.power==0&&f.score==460,"burst costs meter");
        f.press(BURST);ticks(f,28);check(f.score==460,"no unpaid burst");
        f=target(1);f.press(PUNCH);ticks(f,4);strike(f);ticks(f,40);check(f.score==0,"interruption");
    }
    static void roster(){
        check(Hero.saved("unknown")==Hero.ESSA,"safe save fallback");
        for(Hero hero:Hero.ALL){
            Fight f=target(1);
            f.hero=hero;f.start(true);
            check(f.health==hero.hp&&Hero.saved(hero.name())==hero,"hero load");
            Enemy foe=f.foes[0];foe.x=f.x+151;foe.y=f.y;
            f.press(BURST);ticks(f,13);
            check(foe.hp==999-hero.burstDamage&&f.notice.equals(hero.special),"special "+hero);
            check((foe.ice>0)==(hero==Hero.SHAIKHA),"freeze");
            if(hero==Hero.SHAIKHA){
                float saved=foe.x;ticks(f,43);
                check(foe.x==saved&&foe.ice>0,"freeze duration");
                ticks(f,40);check(foe.ice==0,"freeze expiry");
            }
            f.start(false);
            check(f.health==hero.hp&&foe.ice==0&&f.power==0,"fresh round");
            f.dx=1;float old=f.x;ticks(f,10);
            check(Math.abs(f.x-old-59*hero.speed)<.01f,"pace");
            f.start(true);foe.x=f.x+402;foe.y=f.y;f.press(BURST);ticks(f,13);
            check((foe.hp<999)==(hero==Hero.SULAIMAN),"long dash");
            f.start(true);foe.x=f.x-154;foe.y=f.y;f.dx=1;f.press(BURST);ticks(f,13);
            check((foe.hp<999)==(hero!=Hero.SULAIMAN),"rear coverage");
        }
    }
    static void controllers(){
        int[] keys={KEYCODE_BUTTON_X,KEYCODE_BUTTON_A,KEYCODE_BUTTON_B,KEYCODE_BUTTON_Y,KEYCODE_BUTTON_L1,KEYCODE_BUTTON_R1,KEYCODE_BUTTON_START};
        int[] standard={308,304,305,307,310,311,315},legacy={304,305,306,307,308,309,313};
        int[] actions={PUNCH,LEAP,DASH,KICK,BLOCK,BURST,FREE};
        for(int i=0;i<keys.length;i++){
            check(Pad.normalize(keys[i],standard[i],false)==keys[i],"native HID");
            check(Pad.normalize(KEYCODE_UNKNOWN,legacy[i],true)==keys[i],"fallback");
            check(Pad.action(keys[i])==actions[i],"button action");
        }
        check(Pad.axis(.1f,0)==0&&Pad.axis(1,0)==1&&Pad.axis(-1,1)==1,"stick dead zone and hat");
    }
    static Fight marketGate(int wave){
        Fight f=new Fight();f.start(false);
        if(wave>0){
            f.wave=wave-1;f.scroll=wave*280-1;f.travel=true;f.x=634;f.dx=1;
            f.step();f.dx=0;
        }
        check(f.wave==wave&&!f.travel,"market arrival");
        return f;
    }
    static Fight rush(int side){
        Fight f=marketGate(1);
        Enemy courier=f.foes[1];
        f.foes[0].x=f.x-320*side;
        courier.x=f.x+305*side;courier.y=f.y;courier.wait=f.rest=0;
        f.step();
        check(courier.state==WINDUP&&courier.pattern==RUSH,"courier tells");
        return f;
    }
    static Fight shock(){
        Fight f=marketGate(3);
        Enemy boss=f.foes[0];
        boss.hp=boss.max/2+4;boss.x=f.x+120;boss.y=f.y;
        f.rest=0;f.press(PUNCH);ticks(f,8);
        check(f.phaseTwo&&boss.hp<=boss.max/2&&boss.trail>boss.hp,"phase triggered by hit");
        for(int i=0;i<50&&boss.state!=WINDUP;i++)f.step();
        check(boss.armored&&boss.pattern==SHOCK&&boss.state==WINDUP,"phase two tell");
        return f;
    }
    static void market(){
        for(int side:new int[]{1,-1}){
            Fight f=rush(side);
            Enemy e=f.foes[1];
            float end=e.end;
            ticks(f,e.wind+7);
            check(f.health==MAX_HP,"no early contact");
            f.step();
            check(e.x==end&&f.health==110&&!f.clean&&f.healthTrail==120,"rush contact");
            ticks(f,30);check(f.healthTrail==110,"trail catches up");
            f=rush(side);e=f.foes[1];
            float lane=e.y;end=e.end;
            f.press(DASH);ticks(f,e.wind+8);
            check(e.x==end&&e.y==lane&&f.health==120,"locked lane, dodge");
            f=rush(side);e=f.foes[1];
            ticks(f,e.wind+4);f.guard=true;ticks(f,4);
            check(f.power==35&&e.state==RECOIL,"parry rush");
        }
        Fight f=shock();Enemy e=f.foes[0];
        ticks(f,e.wind-JUMP_CUE);f.press(LEAP);ticks(f,JUMP_CUE+8);
        check(f.z>32&&f.health==MAX_HP,"jump immediately on the cue");
        f=shock();e=f.foes[0];ticks(f,e.wind+8);
        check(f.health==MAX_HP-19,"shock damage");
        f=shock();e=f.foes[0];f.x=e.x+150;f.y=e.y+86;ticks(f,e.wind+8);
        check(f.health==MAX_HP,"outside ellipse inside bounding box");
        f=shock();e=f.foes[0];f.x=e.x+140;ticks(f,e.wind+8);
        check(f.health==MAX_HP-19,"rear shockwave");
        f=shock();e=f.foes[0];ticks(f,12);f.power=50;f.press(BURST);ticks(f,13);
        check(!e.armored&&e.state==RECOIL&&f.power==0,"special interrupts shock");
        f.start(true);ticks(f,480);
        check(!f.phaseTwo&&f.perfect==0&&f.foes[1].max==0&&f.health==120,"practice isolation");
        for(int wave:new int[]{0,2}){
            f=marketGate(wave);
            int arrivalScore=f.score;
            e=f.foes[0];e.hp=0;e.state=FALL;
            ticks(f,66);
            check(!e.visible()&&!f.travel&&f.transition==0,"wait for reinforcements");
            f.step();
            Enemy next=f.foes[wave==0?1:0];
            check(next.hp>0&&next.trail==next.hp&&next.wait>0,"fresh backup");
            for(Enemy target:f.foes){target.hp=0;target.state=FALL;}
            ticks(f,60);
            check(f.travel&&f.perfect==1&&f.score==arrivalScore+1500&&f.power==15,"flawless once");
        }
    }
    static void fork(){
        for(Hero h:Hero.ALL)for(int lane=0;lane<2;lane++){
            Fight f=new Fight(); f.hero=h; f.start(false);
            f.travel=true;f.scroll=279;f.x=520;f.dx=1;f.y=FORK-1+lane;
            f.health=h.hp-30;f.power=65;f.step();
            check(f.wave==1&&f.bonusTicks==78&&f.progress()==0,"arrival");
            ticks(f,5);
            check(f.health==h.hp-(lane==0?30:10)&&f.power==(lane==0?95:65),"lane reward once");
            f.travel=true;f.scroll=559;f.health=h.hp;f.power=100;f.step();
            check(f.score==500&&f.health==h.hp&&f.power==100,"full converts to score");
            f.won=true;f.perfect=3;f.bestChain=6;check(f.grade().equals("S"),"rank");
            f.start(false);check(f.bonusTicks==0&&f.defeated==0&&f.parries==0,"clean restart");
            f.travel=true;f.dx=0;f.dy=-1;f.y=438;f.step();check(!f.moving,"feet stop at boundary");
        }
    }
    static boolean blockBoss(Fight h){
        Enemy boss=h.foes[0];
        return boss.state==WINDUP&&boss.wind-boss.age<=22||boss.state==STRIKE&&boss.age<9;
    }
    static void mainLoop(){
        Fight f=new Fight();f.start(false);ticks(f,60*100);
        check(f.lost&&!f.won&&f.health==0,"lose");f.start(false);
        check(f.health==MAX_HP&&!f.lost&&f.score==0&&f.wave==0,"restart");
        for(Hero hero:Hero.ALL)for(District district:District.ALL){
            if(district.vehicle())continue; // GulfTest drives the road controls
          f.hero=hero;
          int firstScore=0,firstTime=0,firstHp=0;
          for(int fps:new int[]{30,60,120}){
            f.district=district;
            f.start(false);
            int carry=0,pulses=0,lockScore=-1;
            for(int frame=0;frame<fps*(f.sundae()?300:120)&&!f.won&&!f.lost;frame++){
                carry+=60;
                while(carry>=fps){
                    carry-=fps;
                    if(f.travel){f.dx=1;f.dy=0;}
                    else if(f.sundae()&&f.bossWave()&&blockBoss(f)){f.guard=true;}
                    else if((f.action==FREE||f.action==BLOCK) && f.transition==0){
                        f.guard=false;
                        Enemy nearest=null;
                        for(Enemy e:f.foes)if(e.hp>0&&(nearest==null||Math.abs(e.x-f.x)<Math.abs(nearest.x-f.x)))nearest=e;
                        if(nearest!=null){
                            f.dy=Math.abs(nearest.y-f.y)>28?Math.signum(nearest.y-f.y):0;
                            f.dx=Math.abs(nearest.x-f.x)>122?Math.signum(nearest.x-f.x):0;
                            if(f.dx==0&&f.dy==0)f.press(f.power==100?BURST:f.chain%3==2?KICK:PUNCH);
                        }
                    }
                    boolean advancing=f.freeze==0;
                    f.step();
                    Breakup b=f.breakup;
                    if(b.age>0){
                        if(lockScore<0)lockScore=f.score;
                        check(lockScore==f.score,"no double reward");
                        if(advancing&&b.pulse()){
                            check(b.index==pulses&&b.age==Breakup.TIME[pulses],"combat chain order");
                            pulses++;
                        }
                    }
                    if(f.foes[0].state==WINDUP||f.foes[0].state==STRIKE)
                        check(f.foes[1].state!=WINDUP&&f.foes[1].state!=STRIKE,"attack token");
                    check(f.x>=94&&f.x<=1186&&f.y>=f.top()&&f.y<=f.bottom(),"stage bounds");
                }
            }
            check(pulses==10&&f.breakup.age==Breakup.END+1,"all combat pulses before victory");
            check(f.won&&f.bossWave()&&f.score>10000,"full run at "+fps+" "+hero+" "+district+" wave="+f.wave+" hp="+f.health+" ticks="+f.clock+" defeats="+f.defeated);
            if(fps==30){firstScore=f.score;firstTime=f.clock;firstHp=f.health;}
            else check(firstScore==f.score&&firstTime==f.clock&&firstHp==f.health,"render cadence");
            System.out.println(f.hero+" "+f.district+" "+fps+" fps: "+f.score+" points, "+f.clock+" ticks, "+f.health+" HP");
          }
        }
    }
    static void pacing(){
        FrameClock clock=new FrameClock();
        for(int hz:new int[]{30,50,60,90,120}){
            clock.reset();
            int ticks=0;
            for(int i=0;i<=hz*12;i++){
                int step=clock.advance(i*1_000_000_000L/hz,true);
                if(hz==60&&i>0)check(step==1,"60 Hz cadence");
                ticks+=step;
            }
            check(ticks==720,"tick count "+hz);
            check(clock.lighter==(hz==30),"effect budget "+hz);
        }
        clock.reset();
        long now=0;clock.advance(now,true);
        for(int i=0;i<80;i++)clock.advance(now+=33_333_333L,true);
        check(clock.lighter,"sustained late frames");
        for(int i=0;i<320;i++)clock.advance(now+=16_666_667L,true);
        check(!clock.lighter,"recovered frame budget");
        check(clock.advance(now+8_000_000_000L,true)==6,"bounded catch-up");
        clock.reset();
        check(clock.advance(now+12_000_000_000L,true)==0,"resume after background");
        clock.reset();
        now=0;clock.advance(now,true);
        for(int i=0;i<5;i++)clock.advance(now+=33_333_333L,true);
        check(clock.lighter&&clock.busy,"rapid effect budget");
        for(int i=0;i<170;i++)clock.advance(now+=16_666_667L,true);
        check(!clock.busy&&clock.lighter,"effects restored in steps");
        for(int i=0;i<160;i++)clock.advance(now+=16_666_667L,true);
        check(!clock.busy&&!clock.lighter,"full density restored");
    }
    static void teamMode(){
        check(Pad.action(KEYCODE_BUTTON_L2)==QUICK&&Pad.action(KEYCODE_O)==QUICK,"combo binding");
        check(Pad.action(KEYCODE_BUTTON_R2)==LINK&&Pad.action(KEYCODE_H)==LINK,"team binding");
        for(int side:new int[]{-1,1}){
            Fight f=target(side);f.press(QUICK);ticks(f,64);
            check(f.score==480&&f.bestChain==3,"quick 6 + 8 + 34");
            f=target(side);f.foes[0].y=438;f.press(QUICK);ticks(f,28);
            check(f.score==0&&f.action==FREE,"no free finisher on whiff");
            f=target(side);f.practice=false;f.press(LINK);ticks(f,18);
            check(f.assists==1&&f.guestVisible()&&f.power==0,"solo assist");
            check(f.foes[0].hp==903&&f.score==960,"two solo hits");
            f.press(LINK);ticks(f,60);
            check(!f.guestVisible()&&f.score==960&&f.assists==1,"guest expiry and cost");
        }
        Fight box=marketGate(0);box.x=box.crateX-100;box.y=box.crateY;box.dx=.2f;
        box.press(QUICK);ticks(box,20);
        check(box.crateHits==2&&box.crateSound==2&&box.power==25,"crate combo reward");
        box.dx=0;ticks(box,85);
        check(!box.showCrate()&&box.power==25&&box.prize>0,"crate removed");
        box.x=box.crateX;box.y=box.crateY;box.health-=28;box.step();
        check(box.power==42&&box.health==box.hero.hp-5&&box.prize==0,"prize collected once");
        Crew c=new Crew();c.reset(-1,Hero.ADAM);
        check(c.join(15)&&c.join(7)&&c.join(22),"4 seats");
        check(!c.join(8)&&!c.join(22),"seat cap");
        c.cycle(1,1);check(c.picks[1]==Hero.ADAM&&c.picks[0]==Hero.ESSA,"swap, no duplicates");
        c.leave(1);check(c.size==3&&c.seat(22)==2&&c.seat(15)<0,"leave");
        c.ids[2]=Crew.NONE;check(c.vacancy()==2,"reconnect");
        Fight f=new Fight();f.lineup(Hero.ALL,2);f.start(true);f.practice=false;
        Fight other=f.team[1];other.practice=false;
        f.foes[0].x=455;f.foes[0].y=500;
        other.power=49;f.press(LINK);f.step();
        check(f.assists==0&&f.power==100,"ally needs fifty");
        other.power=50;other.press(LINK);ticks(f,23);
        check(f.assists==1&&f.power==50&&other.power==0&&!f.guestVisible(),"shared cost");
        check(f.score==960&&f.foes[0].hp==903,"team damage once per hero");
        f.start(false);f.health=0;f.action=DOWN;f.duration=85;ticks(f,90);
        check(!f.lost,"remaining heroes can play");
        f.foes[0].hp=0;f.foes[0].state=FALL;
        for(int n=0;n<160;n++){f.foes[1].hp=0;f.foes[1].state=FALL;f.step();}
        check(f.travel&&f.health>0,"revive on clear");
        other.dx=1;ticks(f,50);check(f.wave==1&&!f.travel,"second player drives camera");
        for(District d:District.ALL)for(int count=2;count<=4;count++){
            if(d.vehicle())continue; // covered with the driving pilot
            Fight group=new Fight();group.lineup(Hero.ALL,count);group.district=d;group.start(false);
            for(int t=0;t<(group.sundae()?18000:5400)&&!group.won&&!group.lost;t++){
                for(int i=0;i<count;i++){
                    Fight h=group.team[i];
                    if(group.travel){h.dx=1;h.dy=0;continue;}
                    if(group.sundae()&&group.bossWave()&&blockBoss(h)){h.guard=true;continue;}
                    h.guard=false;
                    if(h.health<=0||h.action!=FREE)continue;
                    Enemy e=group.foes[i%2];if(e.hp<=0)e=group.foes[1-i%2];
                    if(e.hp<=0)for(Enemy v:group.foes)if(v.hp>0){e=v;break;}
                    if(e.hp<=0)continue;
                    h.dx=Math.abs(h.x-e.x)>128?Math.signum(e.x-h.x):0;
                    h.dy=Math.abs(h.y-e.y)>25?Math.signum(e.y-h.y):0;
                    if(h.dx==0&&h.dy==0)h.press(h.linkReady()?LINK:h.power==100?BURST:QUICK);
                }
                group.step();
                for(int i=0;i<count;i++){
                    Fight h=group.team[i];
                    check(h.x>=94&&h.x<=1186&&h.y>=h.top()&&h.y<=h.bottom(),"shared bounds");
                    check(h.power>=0&&h.power<=100,"meter bounds");
                }
            }
            check(group.won&&group.bossWave(),"team clear "+d+" "+count);
            System.out.println("CLEAR "+d+" "+count+"P  links="+group.assists+" ticks="+group.clock);
        }
    }
    static Fight arena(District district,Hero hero){
        Fight f=new Fight();f.district=district;f.hero=hero;f.start(false);
        for(Enemy e:f.foes)e.spawn(0,0,0,false,0);
        f.foes[0].spawn(f.x+118,f.y,500,false,500);
        f.invincible=0;f.power=50;
        return f;
    }
    static void palaceAndMarket(){
        check(District.ALL[1]==District.SUNDAE&&District.ALL[2]==District.GULF&&District.ALL[3]==District.TRANSIT&&District.TRANSIT.legacyRank()==1,"campaign order");
        for(District d:new District[]{District.MARKET,District.SUNDAE}){
            Fight f=arena(d,Hero.ESSA);
            f.foes[1].spawn(f.x+295,f.y,110,false,500);
            f.press(BURST);ticks(f,9);check(f.foes[0].state==HELD&&f.foes[0].z>50,"lift");
            ticks(f,54);
            check(f.foes[0].hp==426&&f.foes[1].hp==65&&f.grab==null,"throw hits each target once");
            f=arena(d,Hero.ADAM);f.press(BURST);ticks(f,7);check(f.z>42,"rocket rises");
            ticks(f,10);check(f.z==0&&f.foes[0].hp==438,"slam at landing");
            f=arena(d,Hero.SULAIMAN);f.press(BURST);ticks(f,36);
            check(f.chain==4&&f.foes[0].hp==442,"four contacts");
            f=arena(d,Hero.SHAIKHA);f.press(BURST);ticks(f,36);
            check(f.foes[0].ice>0,"freeze holds after cast");
            f.press(PUNCH);ticks(f,8);check(f.foes[0].ice==0&&f.foes[0].hp==430,"shatter once");
            f=arena(d,Hero.ESSA);f.dx=1;f.step();f.dx=0;f.step();f.dx=1;f.step();
            check(f.action==DASH,"double tap");f.press(PUNCH);f.step();check(f.blitz,"blitz");
            f=arena(d,Hero.ESSA);f.press(LEAP);f.step();f.press(PUNCH);ticks(f,20);
            check(f.foes[0].hp==466,"aerial strike");
            f=arena(d,Hero.ESSA);f.guard=true;strike(f);f.guard=false;f.press(PUNCH);ticks(f,5);
            check(f.finish==4&&f.counter==0,"timed guard to counter");
            for(int pattern:new int[]{111,112,121}){
                f=arena(d,Hero.ADAM);
                for(int divisor:new int[]{100,10,1}){
                    f.press(pattern/divisor%10);f.step();
                    if(divisor>1){
                        ticks(f,35);
                        f.foes[0].x=f.x+116;f.foes[0].y=f.y;
                    }
                }
                check(f.finish==(pattern==111?1:pattern==112?2:3),"combo "+pattern);
            }
            for(int a=0;a<3;a++)for(int b=a+1;b<4;b++){
                f=new Fight();f.district=d;f.lineup(new Hero[]{Hero.ALL[a],Hero.ALL[b]},2);
                f.start(false);f.sync=100;f.power=f.team[1].power=0;
                f.press(LINK);ticks(f,2);
                check(f.sync==0&&f.linkKind==((1<<a)|(1<<b))&&f.team[1].linked,"pair release");
            }
        }
        Fight f=arena(District.SUNDAE,Hero.ADAM);
        f.score=2000;f.defeated=10;f.wave=2;f.y=550;f.scroll=839;f.travel=true;f.x=500;f.dx=1;f.step();
        check(f.checkpoint==3&&f.song().equals("stage_sundae"),"falls checkpoint");
        f.score+=500;f.defeated++;f.kills=8;f.power=0;f.retry();
        check(f.kills==0&&f.attempts==1&&f.power>=70,"restore personal checkpoint");
        check(f.score==2000&&f.defeated==10&&f.wave==3&&f.scroll==840,"retry restores bank");
        f.wave=5;f.scroll=1679;f.travel=true;f.x=500;f.dx=1;f.step();
        check(f.checkpoint==6&&f.song().equals("boss_sundae"),"throne checkpoint");
        Enemy boss=f.foes[0];f.dx=0;
        for(int phase=1;phase<=3;phase++){
            boss.hp=phase==1?675:phase==2?440:210;
            check(Sundae.phase(boss)==phase,"phase "+phase);
            boss.state=READY;boss.wait=f.rest=boss.casts=0;boss.x=f.x+160;boss.y=f.y;
            f.step();check(boss.state==WINDUP&&boss.pattern==(phase==1?FROST:phase==2?FIST:SHOCK),"head pattern "+phase+" state="+boss.state+" kind="+boss.pattern);
            if(phase==2){check(boss.duet,"both heads");ticks(f,boss.wind+8);check(f.court.iceTime>0,"ice patch");ticks(f,6);}
        }
    }
    static void rescue(){
        Fight f=new Fight();f.lineup(Hero.ALL,2);f.start(false);
        Fight p=f.team[1];p.health=0;p.action=DOWN;p.duration=85;p.x=f.x;p.y=f.y;
        f.rest=90;ticks(f,53);check(p.health==0&&f.aid==53,"rescue timing");
        ticks(f,1);check(p.health==p.hero.hp/2&&p.invincible>0&&f.rescues==1,"rescue");
        p.kills=4;check(f.mvp()==1,"personal points");
        f.won=true;check("S".equals(f.grade()),"damage rank");
        f.attempts=12;check("C".equals(f.grade()),"retry penalty");
    }
    private static void districts(){
        Fight f=arena(District.MARKET,Hero.ESSA);
        check(f.coin&&f.tableLife==2,"market collectibles");
        f.x=f.coinX;f.y=f.coinY;ticks(f,2);
        check(!f.coin&&f.relics==1,"gold only once");
        f.x=f.tableX-90;f.y=f.tableY;f.face=1;f.press(KICK);ticks(f,12);
        check(f.tableLife==0&&f.tableDrop,"kick breaks stall");
        f.x=f.tableX;int before=f.power;ticks(f,1);
        check(!f.tableDrop&&f.power>=before+18,"stall power");
        f=arena(District.MARKET,Hero.ADAM);f.charge=3;
        f.foes[1].spawn(f.x+290,f.y,100,false,500);
        f.press(PUNCH);ticks(f,9);
        check(f.arcTicks>0&&f.foes[1].hp==79,"fourth contact conducts once");
        f=arena(District.MARKET,Hero.SHAIKHA);f.foes[0].cold=2;
        f.press(PUNCH);ticks(f,9);check(f.foes[0].ice>0,"third contact freezes");
        f=arena(District.MARKET,Hero.SULAIMAN);f.press(PUNCH);ticks(f,9);
        check(f.rush>0,"quick follow up");
        f=arena(District.SUNDAE,Hero.ESSA);Enemy e=f.foes[0];
        e.boss=true;e.hp=e.max/2;e.duet=true;
        check(e.frostHead()&&e.frostLane(500,100)&&!e.frostLane(500,60),"frost fan lanes");
        f.press(KICK);ticks(f,11);
        check(e.split&&!e.frostHead()&&!e.duet&&e.broken>0,"disable second head and break armor");
        check(f.dropTime>0&&f.notice.equals(Fight.OFFER[Fight.COOL]),"split presents pickup choice");
        f.x=f.moduleX;f.y=f.moduleY;ticks(f,12);
        check(f.dropTime==0&&f.secured==Fight.COOL,"pickup by movement alone");
        for(int i=0;i<3;i++){
            f=new Fight();f.district=District.ALL[i];f.won=true;
            f.bossTicks=LIMITS[i]*60;f.relics=GOALS[i];
            check(f.medals()==7,"three medals");
            f.bossTicks++;f.fallen=true;check(f.medals()==4,"time and no-fall lost");
            f.won=false;check(f.medals()==0,"no awards on loss");
        }
        System.out.println("PASS stalls, collection, hero abilities, split twin, nine goals");
    }
    static void extended(){
        check(District.ALL.length==9&&District.ALL[5]==District.OCEAN&&District.ALL[8]==District.SKY,"campaign 19");
        for(District d:District.ALL){
            Fight f=new Fight();f.district=d;f.start(false);f.trainBoss();f.step();
            check(f.bossWave()&&(d.vehicle()?f.gulf.boss!=null:f.foes[0].boss),"direct boss "+d);
            f.won=true;f.bossTicks=32;f.relics=GOALS[d.ordinal()];
            check(f.medals()==0,"unranked training "+d);
            f.start(false);f.won=true;f.bossTicks=32;f.relics=GOALS[d.ordinal()];
            check(f.medals()==7,"ranked return "+d);
        }
        Fight f=arena(District.RELAY,Hero.ESSA);
        f.y=f.liveRail();f.foes[0].y=f.y;f.storm=209;f.step();
        check(f.health==f.hero.hp-8&&f.foes[0].broken>0,"relay shock");
        f=arena(District.RELAY,Hero.ESSA);f.y=f.liveRail();
        f.press(LEAP);ticks(f,11);f.storm=209;f.step();
        check(f.health==f.hero.hp,"jump live lane");
        f=arena(District.HARBOR,Hero.SHAIKHA);f.foes[0].y+=61;
        f.press(PUNCH);ticks(f,9);check(f.foes[0].hp<500,"lane assist");
        while(f.age<14)f.step();
        f.press(DASH);ticks(f,2);check(f.action==DASH,"cancel to dodge");
        f=arena(District.HARBOR,Hero.SHAIKHA);float y=f.y;
        f.foes[0].y+=61;f.dy=-1;f.press(PUNCH);ticks(f,5);
        check(f.y==y,"do not pull against input");
        f=new Fight();f.district=District.MARKET;
        f.lineup(new Hero[]{Hero.ESSA,Hero.ADAM},2);f.start(false);
        Enemy e=f.foes[0];Fight mate=f.team[1];
        e.spawn(504,538,500,false,100);mate.x=620;mate.y=538;mate.face=-1;
        e.state=THROWN;e.thrower=f;f.grab=e;e.face=1;
        mate.action=PUNCH;mate.age=6;mate.duration=20;f.step();
        check(f.pairMask==3&&e.hp==394&&f.grab==null&&e.thrower==null&&f.score>=1410,"team throw conversion");
        System.out.println("PASS direct training, nine medal sets, shock and jump, depth assist, dodge cancel, team slam");
    }
    static void savedRoutes(){
        for(District d:District.ALL){
            Fight f=new Fight();f.district=d;f.start(false);
            check(RunSave.encode(f).isEmpty(),"fresh");
            if(d.vehicle()){
                f.gulf.tick=f.gulf.duration-1;f.step();
            }else{
                f.checkpoint=d.waves()-1;f.bank=811;f.saved[0]=4;f.saved[8]=93;
            }
            String data=RunSave.encode(f);
            Fight g=new Fight();g.district=d;g.start(false);
            check(!RunSave.load(g,data+"!"),"reject corruption");
            check(RunSave.load(g,data)&&g.bossWave()&&g.fallen,"load boundary "+d);
            if(!d.vehicle())check(g.score==811&&g.kills==4&&g.health==(d==District.SUNDAE?120:93),"resume stats "+d+" "+g.score+" "+g.kills+" "+g.health);
            else check(g.gulf.boss!=null&&g.gulf.level==f.gulf.level,"resume vehicle");
            g.trainBoss();check(RunSave.encode(g).isEmpty(),"training");
        }
        System.out.println("PASS nine durable checkpoints, corruption and training isolation");
    }
    static void tacticsAndCover(){
        Fight f=arena(District.HARBOR,Hero.ESSA);
        Enemy shield=f.foes[1],foe=f.foes[0];
        shield.spawn(f.x+93,f.y,100,false,200);shield.role=1;
        f.press(PUNCH);ticks(f,9);
        check(foe.hp==500&&shield.hp<100,"front guard protects target");
        f=arena(District.PALACE,Hero.SULAIMAN);foe=f.foes[0];
        foe.hp=130;foe.wait=200;
        Enemy repair=f.foes[1];repair.spawn(f.x+294,f.y+54,100,false,195);repair.role=2;
        ticks(f,90);check(repair.repair==0&&foe.hp==142,"single repair budget");
        f=arena(District.HARBOR,Hero.ESSA);f.wave=1;
        f.crateX=f.x+94;f.crateY=f.y;f.press(KICK);ticks(f,12);
        check(f.boost>0&&f.crateHits==2,"hidden crate");
        f=new Fight();f.district=District.TRANSIT;f.lineup(Hero.ALL,2);f.start(false);
        Fight mate=f.team[1];foe=f.foes[0];
        foe.spawn(f.x+132,f.y,500,false,100);foe.face=-1;foe.state=STRIKE;foe.age=7;
        mate.x=f.x+36;mate.y=f.y;mate.guard=true;mate.face=1;
        f.step();
        check(f.health==f.hero.hp&&mate.capacitor==1&&f.bestDuo()==3,"intercept for teammate");
        f.start(false);foe.spawn(f.x+120,f.y,500,false,100);
        foe.z=80;foe.loft=23;foe.launcher=f;foe.state=RECOIL;
        mate.action=LEAP;mate.age=16;mate.duration=34;mate.y=f.y;mate.x=f.x;mate.face=1;
        f.step();check(foe.hp==441&&f.bestDuo()==3&&foe.loft==0,"aerial relay");
        f=arena(District.TRANSIT,Hero.ESSA);f.elite=true;
        foe=f.foes[0];foe.state=STRIKE;foe.age=7;foe.face=-1;f.step();
        check(f.damageTaken==14,"expert damage");
        System.out.println("PASS shield, one repair, cache, team cover, aerial relay, expert cost");
    }
    static void arcade(){
        for(District d:District.ALL)if(!d.vehicle()){
            for(Hero hero:Hero.ALL){
                Fight f=arena(d,hero);
                check(f.specialCost()==50&&f.sync==45,"shared move cost "+d);
                Enemy e=f.foes[0];e.x=1170;e.ice=46;
                f.press(PUNCH);ticks(f,14);
                check(e.hp==500&&f.shards==0&&!f.notice.equals("SHATTER"),"ice miss "+d);
            }
            Fight f=arena(d,Hero.SHAIKHA);
            f.foes[0].ice=46;f.foes[1].spawn(f.x+251,f.y,120,false,300);
            f.press(PUNCH);ticks(f,9);
            check(f.shards>0&&f.foes[1].hp==106,"real shatter splash "+d);
            f=arena(d,Hero.SHAIKHA);f.press(BURST);ticks(f,14);
            check(f.skate>0&&f.foes[0].ice>0,"frost patch "+d);
            f=arena(d,Hero.ADAM);Enemy e=f.foes[0];
            e.face=-1;e.state=STRIKE;e.age=7;f.guard=true;f.step();
            check(f.capacitor==1&&f.health==f.hero.hp,"guard charge "+d);
            f.guard=false;f.freeze=0;f.foes[1].spawn(f.x-150,f.y,200,false,500);
            f.press(BURST);ticks(f,15);
            check(f.capacitor==0&&f.foes[1].hp<200,"nova hits behind "+d);
            f=arena(d,Hero.SULAIMAN);f.press(BURST);ticks(f,8);
            check(f.z>20&&f.rush>0,"air dash "+d);
            f=arena(d,Hero.ESSA);f.combo=11;f.comboTime=67;f.dy=-1;f.press(PUNCH);
            ticks(f,16);check(f.foes[0].loft>0,"up launcher "+d);
            f=arena(d,Hero.ESSA);f.combo=11;f.comboTime=48;f.press(PUNCH);f.step();
            check(f.finish==5,"delayed third hit "+d);
            f=arena(d,Hero.ESSA);f.combo=11;f.comboTime=67;f.dy=1;f.press(PUNCH);f.step();
            check(f.finish==2,"sweep "+d);
        }
        Fight f=new Fight();f.lineup(Hero.ALL,4);f.start(false);
        f.teamPlay(3,190);f.teamPlay(12,350);f.teamPlay(3,120);
        check(f.bestDuo()==12,"strongest pair is not necessarily the last pair");
        f.bankTeam();f.checkpoint=2;f.saved[8]=99;String data=RunSave.encode(f);
        f.start(false);check(RunSave.load(f,data)&&f.bestDuo()==12,"banked duo");
        System.out.println("PASS shared actions and costs, missed ice, burst, splash, air dash, timing, directions, duo save");
    }
    public static void main(String[] args){
        tacticsAndCover();arcade();savedRoutes();
        extended();
        districts();rescue();palaceAndMarket();marketAnimation();strikeKeys();pacing();controllers();testContact();roster();market();fork();mainLoop();teamMode();System.out.println("PASS "+checks+" checks");}
}
