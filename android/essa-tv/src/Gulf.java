package com.familyforce.essa.tv;

import static java.lang.Math.*;

/** Shared road, sea and air simulation. No Android calls or per-tick collection allocations. */
final class Gulf {
    static final int DURATION=6720, BOSS=3;
    static final int COIN=0, GEAR=1, REPAIR=2, SHIELD=3, MAGNET=4,
        RAPID=5, TRIPLE=6, LASER=7, MEGA=8, ROCKET=9, PLASMA=10, BOLT=11;
    static final int BAR=0, OIL=1, CRATE=2, MINE=3, RAMP=4, GATE=5, BARREL=6, WRECK=7, GAP=8;
    static final int BEAM=0,HIT=1,BLAST=2,HURT=3,WARN=4,CHARGE=5,ENEMY=6,
        PICK=7,JUMP=8,LAND=9,NEAR=10,CASH=11,POWER=12,ALERT=13,FINISH=14,LOST=15,WON=16,GUN=17;
    static final String[] SOUNDS={"laser","hit","explode","hurt","warn","charge","enemy",
        "pickup","jump","land","near","coin","power","boss","finish","lost","won",
        "gun0p0","gun1p0","gun2p0","gun3p0","gun0p1","gun1p1","gun2p1","gun3p1",
        "gun0p2","gun1p2","gun2p2","gun3p2","gun0p3","gun1p3","gun2p3","gun3p3"};
    static final String[] AREAS={"GULF ROAD","THE BRIDGE","NEON TUNNEL","FINAL CROSSING"};
    static final String[] WEAPONS={"","","","","","RAPID FIRE","TRIPLE","LASER","HEAVY","ROCKETS","PLASMA","ARC"};
    static final String[] GUNS={"IMPACT","PLASMA","FROST","VOLT","DEPTH","RING","PEARL","ROTARY","COMET","LANCE","PETAL","BRASS"};
    static final String[][] ZONES={AREAS,{"BREAKWATER","PEARL RUN","MINEFIELD","OPEN WATER"},
        {"LIFTOFF","CLOUD BANK","STORM CELL","EYEWALL"}};
    static final String[][] OBJECTIVES={{"TITAN  /  CANNONS","TITAN  /  CORE","TITAN  /  JUMP SHOT"},
        {"ABYSS  /  TURRETS","ABYSS  /  HULL","ABYSS  /  WAVE SHOT"},
        {"FORT  /  ENGINES","FORT  /  SHIELD","FORT  /  CLIMB + FIRE"}};
    static final int[][] HAZARDS={{BAR,RAMP,OIL,CRATE,GATE,MINE,BARREL,RAMP,BAR,OIL,WRECK,GATE},{MINE,RAMP,CRATE,OIL,MINE,BARREL,RAMP,MINE,GATE,CRATE},
        {CRATE,RAMP,GATE,MINE,BARREL,GATE,RAMP,OIL,MINE,GATE}};
    final int route,duration;
    static final int[] TIME={0,0,0,480,540,600,720,360,480,600,510,510};
    private static final int[] CYCLE={0,1,0,2,1,2,0,1,2,0,2,1};
    private static final int[] HEAL={REPAIR,SHIELD,MAGNET};
    private static final int[] DAMAGE={19,8,15,6,25,14,20,7,18,10,6,8},RATE={11,9,9,4,14,8,12,4,10,11,10,5},SPEED={27,24,21,29,18,32,17,29,13,35,23,31},HP={46,58,102};
    // Native source rectangles, contact point, bore centres and wheels.
    static final class Car {
        final int x,y,w,h,base,u,v,v2,ax,bx,ay,r;
        final float span;
        Car(int x,int y,int w,int h,float span,int u,int v,int v2){
            // Floating craft use the centre bore one lane above the simulation anchor.
            this(x,y,w,h,round((v+v2)*.5f+w/span),span,u,v,v2,x+w/4,x+3*w/4,0,0);
        }
        Car(int x,int y,int w,int h,int base,float span,int u,int v,int v2,int ax,int bx,int ay,int r){
            this.x=x;this.y=y;this.w=w;this.h=h;this.base=base;this.span=span;
            this.u=u;this.v=v;this.v2=v2;this.ax=ax;this.bx=bx;this.ay=ay;this.r=r;
        }
    }
    static final Car[] CARS={
        new Car(878,210,416,312,500,2.12f,1243,304,304,968,1159,462,29),
        new Car(890,201,392,322,503,2.03f,1205,304,326,972,1166,464,32),
        new Car(909,207,360,318,506,1.91f,1231,321,321,977,1147,470,31),
        new Car(898,210,378,320,510,1.88f,1210,307,307,985,1183,467,34),
        new Car(542,219,500,284,2.25f,1008,362,362),
        new Car(1086,258,536,238,2.46f,1590,391,391),
        new Car(460,175,554,360,2.16f,970,331,331),
        new Car(1169,191,542,330,2.08f,1673,380,402),
        new Car(620,243,362,248,2.07f,942,429,429),
        new Car(1058,243,498,256,2.53f,1524,388,406),
        new Car(534,215,510,292,2.44f,1007,382,382),
        new Car(1118,209,520,308,2.34f,1592,445,445)
    };
    static final class Driver {
        final int id,seat,model;
        int port,cover;
        final Car car;
        final float scale;
        float x,y,z,vy,stick,target,throttle,offset;
        int pickups;
        boolean fire,tap,jumpRequest,drag;
        int hp=100,inv,slow,shield,magnet,weapon,time,jump,lock,cool,round,revive;
        int pending,delay,kind,flash,flash2,barrel,beamLife,shortcut;
        int ramp,ringCoins,coins,perfect,airKills,rescues,kills,near,loss,land,hurt;
        float angle,launchAngle,startHeight,bounce,recoil;
        float damage;
        boolean charged,penetrate;
        Driver(int seat,int id,float rail,float x,float y,int route){
            this.seat=seat;this.id=id;this.x=x;this.y=y;
            model=id+4*route;car=CARS[model];scale=car.span*rail/car.w;
        }
        float boreX(boolean second){return model==7&&port==1?1665:car.u;}
        float boreY(boolean second){return model==7?380+11*port:second?car.v2:car.v;}
        float muzzleX(){return muzzleX(false);}
        float muzzleX(boolean second){
            return x+scale*((boreX(second)-car.x-car.w*.5f)*(float)cos(angle)-(boreY(second)-car.base)*(float)sin(angle));
        }
        float muzzleY(boolean second){return y-z+bounce+scale*((boreX(second)-car.x-car.w*.5f)*(float)sin(angle)+(boreY(second)-car.base)*(float)cos(angle));}
        void clear(){fire=tap=jumpRequest=drag=false;stick=throttle=0;}
    }
    static final class Bot {
        float x,y,cy,hp,max,tx,ty,tc;
        int k,id,row,age,wait,tell,pattern,count,phase,passed,chill,hit,shotTick;
        int releaseTick;
        boolean firedUpper;
        float firedX,firedY;
        boolean carrier,formation;int sub,aimSeat;
        int lastSeat,lastTick,nextPair;boolean ram,rear;float leftGun,rightGun;int nextRamp,freeze;
    }
    static final class Shot {
        int owner,kind,age,offset,tracker;
        float x,y,vx,vy,power;
        boolean pierce,charged,air,ramp;int duo;
        // A fixed bot slot is only hit once per projectile. Slots rotate on reuse.
        long hits;
    }
    static final class Prop {
        float x,y,z;
        int kind,passed,serial,age,ring,priority;
        float hp;
    }
    static final class Flash {float x,y,size;int age;boolean blast;}
    final Driver[] team;
    final int[] lanes;
    final Bot[] bots=new Bot[32];
    final Shot[] shots=new Shot[256];
    final Prop[] traps=new Prop[24],items=new Prop[48];
    final Flash[] effects=new Flash[40];
    final float rail;
    int lossDelay,firstCarrier,carrierBeat;
    boolean coolant;
    int tick,section,level=1,gears,charge,burst,score,kills,streak,best,near,hits,finish,hintTime;
    boolean won,lost;
    float speed,scroll;
    Bot boss;
    String hint="";
    // Track the bounded active range rather than scanning every pooled projectile for every pass.
    int shotLimit,nitro,volley,duo,finisher,beam,coinNote;float beamY;
    static final class Save {
        final int score,level,gears,kills,best,near,charge,streak,hits,burst,nitro;
        final float scroll;
        final int[][] people;
        Save(java.nio.ByteBuffer b,int count){
            score=b.getInt();level=b.getInt();gears=b.getInt();kills=b.getInt();best=b.getInt();
            near=b.getInt();charge=b.getInt();streak=b.getInt();hits=b.getInt();burst=b.getInt();
            nitro=b.getInt();scroll=b.getFloat();
            people=new int[count][12];
            for(int[] pilot:people)for(int i=0;i<pilot.length;i++)pilot[i]=b.getInt();
        }
        Save(Gulf r){
            score=r.score;level=r.level;gears=r.gears;kills=r.kills;best=r.best;near=r.near;
            charge=r.charge;streak=r.streak;hits=r.hits;burst=r.burst;nitro=r.nitro;scroll=r.scroll;
            people=new int[r.team.length][];
            for(Driver p:r.team)people[p.seat]=new int[]{p.hp,p.weapon,p.time,p.shield,p.magnet,
                p.coins,p.perfect,p.airKills,p.rescues,p.kills,p.near,p.loss};
        }
    }
    Save checkpoint;
    void resume(Save a){
        tick=duration;section=3;scroll=a.scroll;speed=cruise(tick);level=a.level;gears=a.gears;
        score=a.score;kills=a.kills;best=a.best;near=a.near;charge=a.charge;streak=a.streak;
        hits=a.hits;burst=a.burst;nitro=a.nitro;
        for(Driver p:team){
            int[] v=a.people[p.seat];p.hp=max(72,v[0]);p.weapon=v[1];p.time=v[2];p.shield=v[3];p.magnet=v[4];
            p.coins=v[5];p.perfect=v[6];p.airKills=v[7];p.rescues=v[8];p.kills=v[9];p.near=v[10];p.loss=v[11];p.inv=72;
        }
        spawn(BOSS,1,1420);checkpoint=a;
    }
    private int serial,gate,drops,nextWave,nextGate,nextDrop,fxIndex,botIndex;
    private final int[] recent=new int[SOUNDS.length];
    interface Output {void cue(int index);}
    Output audio;
    final Fight encounter;
    static final int[] FORKS={720,2470,4510},BONUS={PLASMA,BOLT,LASER};
    int fork=-1,claimed,arc;
    float forkX,zx,zy,tx,ty;
    boolean collected;
    void routes(){
        if(boss!=null){encounter.bossTicks++;fork=-1;return;}
        for(int i=0;i<FORKS.length;i++)if(tick==FORKS[i]){
            fork=i;forkX=1460;claimed=0;collected=false;
            tell("TOP   JUMP FOR GOLD      /      LOW   SUPPLY");hintTime=135;
        }
        if(fork<0)return;
        forkX-=speed;
        for(Prop h:traps)if(h.hp>0&&abs(h.x-forkX)<445&&(h.y==lanes[0]||h.y==lanes[lanes.length-1]))h.hp=0;
        for(Driver p:team){
            int bit=1<<p.seat;
            if(p.hp==0||(claimed&bit)!=0||forkX>p.x+24||forkX<p.x-33)continue;
            claimed|=bit;
            if(abs(p.y-lanes[0])<57){
                if(p.z<30){hurt(p,9);tell("JUMP THE GOLD GATE");continue;}
                if(!collected){collected=true;encounter.relics++;}
                p.shortcut=138;score+=470;collect(p,BONUS[fork]);tell("SHORTCUT   +470");
            }else if(abs(p.y-lanes[lanes.length-1])<56){
                collect(p,p.hp<76?REPAIR:MAGNET);score+=100;tell("SAFE ROUTE   +100");
            }
        }
        if(forkX< -160)fork=-1;
    }
    Gulf(Fight f){
        encounter=f;route=f.district.route();duration=route==1?5760:route==2?5940:DURATION;
        int n=f.players;
        rail=n==1?125:n==2?111:91;
        lanes=n>2?new int[]{372,464,556,648}:new int[]{386,511,636};
        team=new Driver[n];
        for(int i=0;i<n;i++)team[i]=new Driver(i,f.team[i].hero.ordinal(),rail,n==1?191:144+(i%2)*164,lanes[n==1?1:i],route);
        for(int i=0;i<bots.length;i++)bots[i]=new Bot();
        for(int i=0;i<shots.length;i++)shots[i]=new Shot();
        for(int i=0;i<traps.length;i++)traps[i]=new Prop();
        for(int i=0;i<items.length;i++)items[i]=new Prop();
        for(int i=0;i<effects.length;i++){effects[i]=new Flash();effects[i].age=40;}
        java.util.Arrays.fill(recent,-4);
    }
    void clear(){for(Driver p:team)p.clear();}
    private void sound(int id){
        // Coalesce repeated gun/impact transients instead of stealing voices
        // from warnings, jumps and pickups during a four-player volley.
        int spacing=id>=GUN?5:id==HIT?4:2;
        if(audio!=null&&tick-recent[id]>=spacing){recent[id]=tick;audio.cue(id);}
    }
    private void tell(String text){hint=text;hintTime=87;}
    private void fx(float x,float y,float size,boolean blast){
        Flash f=effects[fxIndex++%effects.length];f.age=0;f.x=x;f.y=y;f.size=size;f.blast=blast;
    }
    private void collect(Driver p,int k){
        if(k==COIN){score+=50;p.coins++;coinNote=p.ringCoins;sound(CASH);return;}
        if(k==GEAR){
            if(level==4)score+=350;
            else if(++gears==3){gears=0;level++;sound(POWER);tell("TEAM CANNONS UPGRADED");}
        }else if(k==REPAIR)p.hp=min(100,p.hp+26);
        else if(k==SHIELD)p.shield=TIME[k];
        else if(k==MAGNET)p.magnet=TIME[k];
        else{p.weapon=k;p.time=TIME[k];if(k==PLASMA||k==BOLT||k==LASER)encounter.call(p.id);}
        score+=115;sound(PICK);fx(p.x,p.y-p.z-65,75,false);
    }
    void hurt(Driver p,int n){
        if(p.hp==0||p.inv>0||p.shield>0||finish>0)return;
        if(encounter.elite)n+=3;
        p.hurt=12;p.loss+=min(p.hp,n);p.hp=max(0,p.hp-n);p.inv=75;streak=0;charge=max(0,charge-2);
        sound(HURT);fx(p.x+27,p.y-p.z-57,98,false);
        if(p.hp==0){
            p.pending=p.flash=p.flash2=p.beamLife=0;p.revive=390;
            float cy=p.y-p.z-rail*(route==0?.61f:1);
            fx(p.x-42,cy,138,true);fx(p.x+36,cy-11,177,true);
            sound(BLAST);encounter.fallen=true;
            for(Driver q:team)if(q.hp>0)return;
            lossDelay=38;clear();
        }
    }
    // Keep the launch corridor free through the landing. The intentional
    // broken bridge and its arc coins are part of the ramp itself.
    static boolean landing(float rampX,float x){return x>=rampX-200&&x<=rampX+532;}
    boolean blocked(float x,float y){
        for(Prop h:traps)if(h.hp>0&&abs(h.y-y)<83&&
            (h.kind==RAMP?landing(h.x,x):abs(h.x-x)<164))return true;
        return false;
    }
    private void safeDrop(Prop item){
        if(!blocked(item.x,item.y))return;
        float best=Float.MAX_VALUE,lane=item.y;
        for(int y:lanes)if(!blocked(item.x,y)&&abs(item.y-y)<best){
            lane=y;best=abs(item.y-y);
        }
        if(best!=Float.MAX_VALUE){item.y=lane;return;}
        // Advance past every obstacle once, even on a fully occupied road.
        for(int i=0;i<traps.length&&blocked(item.x,item.y);i++)
            for(Prop h:traps)if(h.hp>0&&abs(h.y-item.y)<83&&
                (h.kind==RAMP?landing(h.x,item.x):abs(h.x-item.x)<164))
                item.x=h.x+(h.kind==RAMP?610:185);
    }
    int nextSeat(){
        int choice=-1;
        for(int n=0;n<team.length;n++){
            int i=(n+drops/2)%team.length;
            if(team[i].hp>0&&(choice<0||team[i].pickups<team[choice].pickups))choice=i;
        }
        return choice;
    }
    void prop(Prop[] pool,int k,float x,float y,float z){
        if(pool==traps&&k!=GAP){
            for(Prop t:traps)if(t.hp>0&&abs(t.y-y)<83){
                if(t.kind==RAMP&&landing(t.x,x))return;
                if(k==RAMP&&landing(x,t.x)&&(t.x<850||t.kind==RAMP))return;
            }
            if(k==RAMP)for(Prop t:traps)
                if(t.hp>0&&abs(t.y-y)<83&&landing(x,t.x))t.hp=0;
        }
        if(pool==traps&&k!=GAP)for(Prop h:traps)if(h.hp>0&&abs(h.x-x)<215&&h.y==y)return;
        for(Prop h:pool)if(h.hp<=0){
            h.x=x;h.y=y;h.z=z;h.kind=k;h.priority=-1;h.passed=h.age=h.ring=0;h.hp=k==BARREL?18:32;h.serial=++serial;
            if(pool==traps){
                if(k==RAMP){
                    arc(h);
                    if(route==0&&tick>=1500&&tick<3090&&boss==null){
                        prop(traps,GAP,x+199,y,0);tell("BRIDGE OUT   /   FOLLOW THE COINS OR CHANGE LANE");
                    }
                }else if(k!=OIL&&k!=GAP)sound(WARN);
                for(Prop item:items)if(item.hp>0&&item.ring==0&&item.x>540)safeDrop(item);
            }else if(k!=COIN)safeDrop(h);
            return;
        }
    }
    Bot spawn(int k,int row,float x){
        for(int i=0;i<bots.length;i++){
            Bot b=bots[botIndex++%bots.length];
            if(b.hp>0)continue;
            b.x=x;b.y=lanes[row];b.cy=b.y-rail;b.k=k;b.row=row;b.id=++serial;
            b.carrier=b.formation=false;b.sub=0;b.aimSeat=0;
            b.shotTick=b.releaseTick=0;b.lastSeat=-1;b.nextPair=0;b.rear=x<0;b.ram=false;b.freeze=b.hit=b.chill=b.age=b.count=b.pattern=b.tell=b.passed=b.phase=0;
            b.max=b.hp=k==BOSS?2680+1160*(team.length-1):HP[k]*(1+.11f*(team.length-1));
            b.wait=k==BOSS?98:95+row*7;
            if(k==BOSS){
                boss=b;b.leftGun=b.rightGun=b.hp*.1675f;tell("DESTROY BOTH SIDE CANNONS");sound(ALERT);
                for(Driver p:team){p.hp=max(55,p.hp);p.revive=0;}
            }
            return b;
        }
        return null;
    }
    private void schedule(){
        int n=lanes.length,party=team.length;
        if(tick==1||tick%(duration/4)==0&&tick<duration){section=tick/(duration/4);tell(ZONES[route][section]);}
        if(tick==duration){
            for(Bot b:bots)b.hp=0;
            for(Shot s:shots)s.power=0;
            for(Prop h:traps)h.hp=0;
            for(Prop h:items)h.hp=0;
            shotLimit=0;spawn(BOSS,1,1420);encounter.bankTeam();encounter.bankRelics=encounter.relics;checkpoint=new Save(this);return;
        }
        if(tick>duration)return;
        if(tick==40){spawn(0,1,1250);prop(items,GEAR,1120,lanes[1],0);}
        if(tick>=175&&tick<duration-350&&tick>=nextWave){
            int interval=134-10*(party-1),i=(tick-175)/interval,row=(i*5+i/3+route)%n,k=CYCLE[(i+3*route)%CYCLE.length];
            Bot leader=spawn(k,row,1420);
            if(leader!=null){
                if(route==0&&k==2&&i%2==1){
                    leader.carrier=true;leader.hp=leader.max*=1.44f;
                    if(firstCarrier==0){firstCarrier=leader.id;carrierBeat=128;}
                    tell(coolant?"CRYO   /   HIT THE CARRIER":"CARRIER   /   STOP THE DROP");
                }
                if(route==1&&k==1)leader.sub=74;
                if(route==2&&i%8==3){
                    leader.formation=true;
                    for(int wing=-1;wing<=1;wing+=2){
                        Bot escort=spawn(0,(row+n+wing)%n,1560);
                        if(escort!=null){escort.formation=true;escort.wait+=55;}
                    }
                    tell("V FORMATION");
                }
            }
            if(party>1&&i%3==1||section>=2&&i%6==2)spawn((k+1)%3,(row+1)%n,1540);
            if(party==4&&i%4==2)spawn(0,(row+2)%n,1620);
            if(i%9==5){spawn(1,(row+1)%n,-145);sound(WARN);}nextWave=tick+interval;
        }
        if(tick>=164&&tick<duration-300&&tick>=nextGate){
            int i=gate++,row=i==1?1:(1+i*2+i/2)%n,y=lanes[row],k=HAZARDS[route][i%HAZARDS[route].length];
            prop(traps,k,1410,y,0);
            if(k==RAMP){
                if(i==1)tell(route==0?"FOLLOW THE COINS   /   AUTO JUMP":route==1?"SURF THE CREST   /   FOLLOW THE GOLD":"CATCH THE UPDRAFT   /   FOLLOW THE GOLD");
                else if(route==0&&(tick<1500||tick>=3090))prop(traps,BARREL,1490,lanes[(row+1)%n],0);
            }else if(i%3==2)prop(items,SHIELD,1470,lanes[(row+1)%n],0);
            nextGate=tick+215-section*10;
        }
        if(tick>=295&&tick<duration-92&&tick>=nextDrop){
            int i=drops++,row=(2*i+1+i/2)%n;
            int k=i%2==0?GEAR:i%4==1?RAPID+i/4%5:HEAL[i/4%3];
            int preferred=party>1&&i%2==1?nextSeat():-1;
            int prior=serial;
            prop(items,k,1440,preferred<0?lanes[row]:team[preferred].y,0);
            if(prior!=serial)for(Prop item:items)if(item.serial==serial)item.priority=preferred;
            if(party>1&&i%2==1)prop(items,i%4==1?SHIELD:RAPID,1510,lanes[(row+1)%n],0);
            nextDrop=tick+187;
        }
    }
    static float cruise(int t){return 5.35f+min(1,t/(float)DURATION)*2.7f;}
    static float height(int age,float start){
        float u=age/48f;return start*(1-u)+400*u*(1-u);
    }
    private void arc(Prop ramp){
        for(Prop h:items)if(h.hp>0&&h.ring==0&&h.y==ramp.y&&h.x>ramp.x-200&&h.x<ramp.x+532)h.x=ramp.x+610;
        float dist=0;int t=0;
        while(dist<ramp.x-191+52){t++;dist+=cruise(tick+t)*(1+.09f*Fight.clamp((nitro-t)/35f,0,1));}
        float base=dist;
        for(int j=1;j<=41;j++){
            t++;dist+=cruise(tick+t)*(1+.09f*Fight.clamp((nitro-t)/35f,0,1));
            if(j==4||j==13||j==22||j==31||j==41){
                int id=serial+1;prop(items,COIN,ramp.x+52+dist-base,ramp.y,height(j,43));
                for(Prop item:items)if(item.serial==id)item.ring=ramp.serial;
            }
        }
    }
    // Wheel contact and render share the launch rail, including the flat lip.
    static final float TOE=-91, RISE=55, GRADE=.315f;
    static float surface(float x){return Fight.clamp((x-TOE)*GRADE,0,RISE);}
    private void incline(Driver p){
        p.z=p.angle=0;
        for(Prop h:traps)if(h.hp>0&&h.kind==RAMP&&(h.passed&(1<<p.seat))==0&&abs(h.y-p.y)<42){
            float dx=p.x-h.x;
            if(dx< -174||dx>66)continue;
            float a=(p.car.ax-p.car.x-p.car.w*.5f)*p.scale,b=(p.car.bx-p.car.x-p.car.w*.5f)*p.scale;
            float back=surface(dx+a),front=surface(dx+b);
            p.z=back-(front-back)*a/(b-a);p.angle=-(float)atan2(front-back,b-a);
            if(dx>=52){h.passed|=1<<p.seat;p.ramp=h.serial;p.ringCoins=0;jump(p,true);score+=70;}
            return;
        }
    }
    private void jump(Driver p,boolean ramp){
        if(p.jump>0||!ramp&&p.lock>0)return;
        p.startHeight=p.z;p.launchAngle=p.angle;
        if(!ramp){p.ramp=0;p.ringCoins=0;}
        p.jump=48;p.lock=54;sound(JUMP);
    }
    private void drive(Driver p){
        p.recoil*=.64f;
        if(p.hp==0){
            for(Driver ally:team)if(ally.hp>0&&abs(ally.y-p.y)<50&&p.revive>4){
                p.revive-=3;if(p.revive<=4)ally.rescues++;break;
            }
            if(--p.revive==0){p.hp=43;p.inv=148;p.jump=0;p.z=0;sound(PICK);}
            return;
        }
        if(p.shortcut>0){p.shortcut--;p.inv=max(p.inv,2);}
        if(p.beamLife>0)p.beamLife--;
        if(p.land>0)p.land--;if(p.hurt>0)p.hurt--;if(p.inv>0)p.inv--;
        if(p.cool>0)p.cool--;
        if(p.lock>0)p.lock--;
        if(p.slow>0)p.slow--;
        if(p.shield>0)p.shield--;
        if(p.magnet>0)p.magnet--;
        if(p.time>0&&--p.time==0)p.weapon=0;
        float v=p.slow>0?3.8f:7.6f;
        p.vy+=((p.drag?Fight.clamp((p.target-p.y)*.28f,-v,v):p.stick*v)-p.vy)*.4f;
        p.y=Fight.clamp(p.y+p.vy,lanes[0],lanes[lanes.length-1]);
        if(p.cover>0)p.cover--;
        if(route==1&&p.jump==0&&p.shield==0){
            for(Prop h:traps)if(h.hp>0&&h.kind==OIL&&abs(h.x-p.x)<136&&abs(h.y-p.y)<105){
                p.y=Fight.clamp(p.y+Fight.clamp((h.y-p.y)*.045f,-2,2),lanes[0],lanes[lanes.length-1]);
            }
        }
        if(p.jumpRequest){jump(p,false);p.jumpRequest=false;}
        if(p.jump==0)incline(p);
        if(p.jump>0){
            p.jump--;float u=p.jump/48f;
            p.z=height(48-p.jump,p.startHeight);
            p.angle=p.launchAngle*u*u*u*u+.106f*(float)sin(u*2*PI);
            if(p.jump==0){
                if(p.ramp!=0&&p.ringCoins==5){p.perfect++;score+=350;nitro=148;sound(POWER);tell("PERFECT JUMP  +350    /    NITRO");}
                p.ringCoins=p.ramp=0;p.land=8;p.angle=0;sound(LAND);
            }
        }
        float surface=scroll+p.x;
        // Ease only along the travel axis after release. Never turn or redirect a shot.
        if(p.fire&&!p.drag&&abs(p.stick)<.06f&&p.jump==0&&p.z==0&&abs(p.vy)<1.4f){
            float delta=21;
            for(Bot b:bots)if(b.hp>0&&b.x>p.x+95&&b.x<1280&&abs(b.y-p.y)<abs(delta))delta=b.y-p.y;
            if(abs(delta)<21)p.y+=Fight.clamp(delta,-1.25f,1.25f);
        }
        p.bounce=p.jump>0||p.angle!=0?0:p.land>0?(float)sin(p.land*PI/8)*5:
            (float)sin(surface*.043+p.seat)*(section==2?.41f:section==1?1.06f:.8f)
            +(section==1?(float)(exp(-(surface%226)/49)*sin(surface%226*.086)*3.5):0);
        if(route!=0&&p.jump==0&&p.angle==0){
            p.bounce=(route==1?4:6)*(float)sin(.072*tick+p.seat);
            if(route==1&&boss==null){
                float crest=max(0,(float)sin(surface*.0095+p.y*.003));
                p.bounce-=14*crest*crest;
            }
            p.angle=(route==1?.018f:-.01f)*(route==1?(float)cos(.072*tick+p.seat):p.vy);
        }
        // Horizontal travel uses the existing stick. Keep scripted launch
        // positions fixed during a ramp jump so all five coins remain reachable.
        if(p.ramp==0)p.offset=Fight.clamp(p.offset+p.throttle*3.2f,-100,114);
        float goal=Fight.clamp((team.length==1?191:144+p.seat%2*164)+p.offset,132,412);
        for(int i=0;i<p.seat;i++){
            Driver q=team[i];float gap=abs(q.y-p.y);
            if(q.hp>0&&gap<89)goal=max(goal,q.x+(team.length>2?181:232)*Fight.clamp((89-gap)/35,0,1));
        }
        p.x+=Fight.clamp(min(goal,team.length>2?688:432)-p.recoil-p.x,-12,12);
        if(p.flash>0)p.flash--;
        if(p.flash2>0)p.flash2--;
        if(p.pending>0&&--p.delay==0){launch(p,false);p.delay=2;p.pending--;}
        if((p.fire||p.tap)&&p.cool==0)fire(p);
    }
    private Shot allocate(int owner,float x,float y,float vx,float vy,float power){
        for(int i=0;i<shots.length;i++){
            Shot s=shots[i];
            if(s.power!=0)continue;
            shotLimit=max(shotLimit,i+1);
            s.x=x;s.y=y;s.vx=vx;s.vy=vy;s.owner=owner;s.power=power;
            s.tracker=-1;s.offset=0;s.hits=0;s.age=s.duo=0;s.air=s.ramp=s.charged=s.pierce=false;s.kind=0;
            return s;
        }
        throw new IllegalStateException("shot budget");
    }
    private void fire(Driver p){
        int id=p.model,k=p.weapon;
        p.tap=false;p.round++;p.recoil=p.id==0?6:p.id==3?2:4;
        boolean twin=id==1||id==9;
        int count=k==TRIPLE||id==10?3:twin||level>=3&&id!=5&&id!=8?2:1;
        p.charged=id==3&&p.round%4==0;
        p.barrel=0;p.kind=k;p.penetrate=k==PLASMA||id==0||id==5||id==9||level==4||k==LASER;
        p.damage=DAMAGE[id]*(1+(level-1)*.22f)*(burst>0?1.5f:1)*(k==MEGA?2.3f:k==ROCKET?1.85f:1);
        if(p.charged)p.damage*=1.7f;
        if(count==2&&!twin)p.damage*=.68f;
        if(count==3&&id!=10)p.damage*=.82f;
        if(k==LASER){p.damage=8+2*level;p.beamLife=6;}
        if(k==PLASMA)p.damage*=1.32f;
        if(k==BOLT)p.damage*=1.21f;
        p.pending=count-(twin?2:1);p.delay=2;
        p.cool=max(p.pending*2+1,k==LASER?4:max(2,round(RATE[id]*(k==RAPID?.49f:1)*(burst>0?.7f:1))));
        launch(p,false);
        if(twin)launch(p,true);
        sound(k==LASER?BEAM:GUN+4*p.seat+p.id);
    }
    private void launch(Driver p,boolean second){
        if(p.model==7){p.port=(p.round-1+p.barrel)%3;if(p.kind!=TRIPLE)p.barrel++;}
        Shot s=allocate(p.seat,p.muzzleX(second),p.muzzleY(second),p.kind==LASER?52:SPEED[p.model],0,p.damage);
        if(p.kind==TRIPLE)s.offset=(p.barrel++-1)*29;
        s.air=p.jump>0&&p.z>38;s.ramp=s.air&&p.ramp!=0;s.kind=p.kind;s.pierce=p.penetrate;s.charged=p.charged;
        if(second)p.flash2=3;else p.flash=3;
    }
    private void defeat(Bot b,Driver killer){
        killer.kills++;
        kills++;best=max(best,++streak);
        score+=(b==boss?2000:130+b.k*40)+min(streak,10)*12;
        if(b!=boss){
            fx(b.x,b.cy,151,true);sound(BLAST);
            if(b.k==2)fx(b.x+38,b.cy+21,105,true);
        }
        if(b==boss){
            finisher=killer.seat;finish=1;clear();beam=arc=volley=hintTime=0;
            b.tell=0;b.hit=0;
            encounter.breakup.start(encounter.district,b.x,b.cy,rail*(route==0?2.55f:3.1f),rail*1.93f,null);
            for(Prop item:items)item.hp=0;
            for(int i=0;i<shotLimit;i++)shots[i].power=0;
            shotLimit=0;
            for(Prop h:traps)h.hp=0;
            for(Driver p:team)p.pending=p.flash=p.flash2=0;
            return;
        }
        if(kills%7==0)prop(items,REPAIR,b.x,b.y,0);
        if(burst==0&&++charge>=7+team.length){
            burst=405;volley=1;charge=0;sound(POWER);
            Driver partner=null;float closest=Float.MAX_VALUE;
            for(Driver q:team)if(q!=killer&&q.hp>0){
                float d=abs(q.y-killer.y)+abs(q.x-killer.x);
                if(d<closest){closest=d;partner=q;}
            }
            duo=partner==null?0:(1<<killer.id)|(1<<partner.id);
            if(duo==3)for(Driver p:team)p.shield=max(p.shield,99);
            if(duo==9)for(Shot s:shots)if(s.owner<0)s.power=0;
            if(duo==10)nitro=max(108,nitro);
            if(duo==12)for(Bot q:bots)if(q!=boss)q.freeze=76;
            tell(duo==0?"TEAM OVERDRIVE":Fight.pairName(duo));
        }
    }
    // The sight line and projectile use the same muzzle, including rear
    // attackers and the two alternating barrels on the ship and fortress.
    float barrelX(Bot b){
        if(route==0)return b==boss&&b.phase==0?gunX(b,b.leftGun>0&&b.count%2==0):b.x-(b.carrier?49:38);
        return FleetPose.muzzleX(this,b);
    }
    float barrelY(Bot b){
        if(route==0)return b==boss&&b.phase==0?b.y-rail*1.4f:b.cy;
        return FleetPose.muzzleY(this,b);
    }
    private void attack(Bot b){
        boolean big=b==boss;
        if(b.tell>0){
            if(--b.tell>0)return;
            if(b.pattern==3){
                beam=16;beamY=b.ty-(route==0?47:rail);sound(BEAM);
                for(Driver q:team)if(q.hp>0&&abs(q.y-b.ty)<45&&q.z<46)hurt(q,16);
            }else if(b.pattern==1){b.releaseTick=tick;prop(traps,MINE,max(960,b.x),b.ty,0);}
            else if(b.pattern==2){b.ram=true;b.releaseTick=tick;}
            else{
                b.shotTick=tick;
                float ox=barrelX(b),oy=barrelY(b);
                b.firedUpper=big&&b.leftGun>0&&b.count%2==0;
                b.firedX=ox;b.firedY=oy;
                if(big&&b.phase==1)prop(traps,MINE,b.x,lanes[(b.row+2)%lanes.length],0);
                double angle=atan2(b.tc-oy,b.tx-ox);
                int spread=big&&b.phase>0?1:0;
                float speed=big?7.6f:6.7f;
                for(int i=-spread;i<=spread;i++){
                    double a=angle+i*.17;
                    Shot missile=allocate(-1,ox,oy,(float)cos(a)*speed,(float)sin(a)*speed,big?12:8);
                    if(route==2&&i==0&&(big||b.k==1||b.formation))missile.tracker=b.aimSeat;
                }
                sound(ENEMY);
            }
            b.count++;b.wait=big?(b.phase==1?28:72-b.phase*16):128;return;
        }
        if(b.x<730||b.x>1210||b.ram||--b.wait>0)return;
        int living=0;for(Driver p:team)if(p.hp>0)living++;
        if(living==0)return;
        int simultaneous=0;
        if(!big)for(Bot other:bots)if(other!=b&&other.hp>0&&(other.tell>0||other.ram))simultaneous++;
        if(simultaneous>=1+living/2+(encounter.elite?1:0)){b.wait=9;return;}
        int target=(b.id+b.count)%living;
        for(Driver p:team)if(p.hp>0&&target--==0){
            b.aimSeat=p.seat;b.tx=p.x;b.ty=p.y;b.tc=p.y-rail*(route==0?.52f:1);break;
        }
        b.pattern=big?(b.phase==1&&b.count%2==1?1:b.phase==2&&b.count%2==1?3:0):b.k==2?1:b.k==0&&b.id%2==1?2:0;
        if(big&&b.leftGun<=0&&b.rightGun>0&&b.count%2==1)b.pattern=1;
        if(b.pattern==2)b.ty=b.y;
        if(big&&route==2&&b.phase==1)b.pattern=b.count%3==2?0:3;
        if(big&&route==1&&b.phase==1&&b.count%3==1)prop(traps,MINE,b.x+160,lanes[(b.row+1)%lanes.length],0);
        b.tell=big?(b.phase==1?43:66-b.phase*4):55;
        b.tell+=encounter.elite?-5:living==1?6:2;
        if(big)sound(CHARGE);
    }
    private void advance(Bot b){
        if(b.hit>0)b.hit--;
        if(b.freeze>0){b.freeze--;return;}
        b.age++;
        if(b.sub>0){
            b.sub--;b.x-=4.8f;b.cy=b.y-rail+min(1,b.sub/30f)*rail;
            if(b.sub==0){fx(b.x,b.cy,64,false);b.wait=40;}
            return;
        }
        if(b.carrier&&b.age==92){
            int row=(b.row+1)%lanes.length;
            Bot drop=spawn(0,row,b.x+95);
            if(drop!=null){drop.wait=67;fx(drop.x,drop.cy,82,false);sound(WARN);}
        }
        if(b.chill>0&&--b.chill%2==1)return;
        if(b==boss){
            int phase=b.rightGun>0?0:b.hp<=b.max*.33f?2:1;
            if(b.phase!=phase){
                b.phase=phase;b.tell=b.count=0;b.wait=phase==1?1:62;fx(b.x,b.cy,118,true);sound(ALERT);
                tell(phase==1?(route==2?"DODGE THE SWEEP   /   BREAK THE SHIELD":"EVADE MISSILES AND MINES"):
                    route==2?"CLIMB AND FIRE AT THE POWER CELL":route==1?"RIDE THE WAVE AND FIRE":"JUMP AND FIRE AT THE ROOF CORE");
                if(phase==2){for(Prop h:traps)h.hp=0;b.nextRamp=b.age;}
            }
            float anchor=route==0?1037:1000+(float)sin(b.age*.023)*49;
            b.x+=Fight.clamp(anchor-b.x,-3.9f,3.9f);
            if(b.tell==0){
                int cycle=b.age/(route==1?186:route==2?135:164);
                b.row=phase==2?1:route==2?abs(cycle%(lanes.length*2-2)-(lanes.length-1)):(1+cycle)%lanes.length;
                b.y+=Fight.clamp(lanes[b.row]-b.y,-2.6f,2.6f);
            }
            if(phase==2&&b.age>=b.nextRamp){
                prop(traps,RAMP,b.count==0?900:1290,lanes[1],0);b.nextRamp=b.age+207;
            }
        }else if(b.rear){
            b.x+=5.5f;
            if(route==0&&b.age>79&&b.age<127){
                b.y+=Fight.clamp(lanes[(b.row+1)%lanes.length]-b.y,-3,3);b.cy=b.y-rail;
                if(b.age==126)b.row=(b.row+1)%lanes.length;
            }
            if(b.x>=975){b.rear=false;b.wait=27;b.passed=0;}return;
        }else{
            b.x-=b.ram?7.8f:b.x>980?4.6f:b.k==2?1.8f:2.45f;
            if(b.x< -155){b.hp=0;return;}
            if(b.tell==0&&!b.ram&&b.k==1&&b.age==106)b.row=(b.row+1)%lanes.length;
            if(b.tell==0){
                float drift=b.formation?34*(float)sin(.039*b.age):0;
                b.y+=Fight.clamp(lanes[b.row]+drift-b.y,-3,3);
            }
        }
        b.cy=b.y-rail;attack(b);
        if(b!=boss)for(Driver p:team){
            int bit=1<<p.seat;
            if(p.hp>0&&b.x<p.x+83&&b.x>p.x-50&&abs(b.y-p.y)<43&&p.z<55&&(b.passed&bit)==0){
                b.passed|=bit;hurt(p,10);
            }
        }
    }
    static float rise(Prop h){
        int t=h.age%158;return Fight.clamp(min((t-36)/22f,(151-t)/22f),0,1);
    }
    float gunX(Bot b,boolean left){return b.x+rail*(left?-.62f:.30f);}
    boolean contact(Shot s,Bot b){
        if(b.phase==0)return abs(s.x-gunX(b,b.leftGun>0))<52&&abs(s.y-b.y+rail*1.4f)<rail*.61f;
        if(b.phase==1)return abs(s.x-b.x)<117&&abs(s.y-b.cy)<77;
        return s.air&&abs(s.x-b.x+5)<55&&abs(s.y-b.cy+106)<54;
    }
    private void impact(Shot s,Bot b){
        if(b.lastSeat>=0&&b.lastSeat!=s.owner&&tick-b.lastTick<=8&&tick>=b.nextPair){
            score+=90;b.nextPair=tick+70;encounter.teamPlay((1<<s.owner)|(1<<b.lastSeat),90);fx(b.x,b.cy,46,false);
        }
        b.lastSeat=s.owner;b.lastTick=tick;
        s.hits|=1L<<(b.id&63);hits++;b.hit=s.charged?8:5;
        if(b==boss){
            if(b.phase==0){
                boolean left=b.leftGun>0;
                float amount=min(left?b.leftGun:b.rightGun,s.power);
                if(left)b.leftGun-=amount;else b.rightGun-=amount;
                b.hp=max(.665f*b.max,b.hp-amount);
                if((left?b.leftGun:b.rightGun)==0){
                    fx(gunX(b,left),b.y-rail*1.4f,109,true);sound(BLAST);
                    tell(left?"ONE CANNON LEFT":"BOTH CANNONS DOWN");
                }
            }else if(b.phase==1)b.hp=max(.325f*b.max,b.hp-s.power*.68f/(float)pow(team.length,.45));
            else b.hp=max(0,b.hp-s.power*(s.ramp?2.9f:1.2f));
        }else{
            b.hp=max(0,b.hp-s.power);
            if(s.duo==5){if(b.chill>0)b.hp=max(0,b.hp-32);b.chill=38;}
            if(s.duo==6)b.freeze=35;
        }
        if(team[s.owner].id==2&&b!=boss){
            if(route==1)b.freeze=35;else b.chill=route==2?28:65;
        }
        if(coolant&&b.carrier&&b.id==firstCarrier){
            coolant=false;b.freeze=120;fx(b.x,b.cy,88,false);sound(POWER);
            tell("CRYO   /   DROP DELAYED");
        }
        fx(s.x,s.y,s.kind==ROCKET?100:s.charged?80:47,false);
        if(b.hp==0){
            if(s.air&&b!=boss){team[s.owner].airKills++;score+=180;tell("AIR STRIKE   +180");sound(NEAR);}
            defeat(b,team[s.owner]);
            if(b==boss)encounter.breakup.impact(s.x,s.y);
        }else sound(HIT);
    }
    private void flight(Shot s){
        if((s.owner>=0||route!=0)&&s.age++==0)return;
        if(s.owner>=0&&team[s.owner].model==8&&s.vx<37)s.vx+=1.75f;
        if(s.tracker>=0){
            Driver mark=team[s.tracker];
            if(s.age>58||mark.hp<=0||mark.cover>0||s.x<mark.x+260)s.tracker=-1;
            else s.vy=Fight.clamp(s.vy+Fight.clamp((mark.y-rail-mark.z-s.y)*.007f,-.14f,.14f),-3.5f,3.5f);
        }
        s.x+=s.vx;s.y+=s.vy;if(s.age==2)s.y+=s.offset;
        if(s.x< -60||s.x>1450||s.y<=0||s.y>=760){s.power=0;return;}
        if(s.owner<0){
            for(Driver p:team)if(p.hp>0&&abs(s.x-p.x)<69&&abs(s.y-p.y+p.z+rail*(route==0?.52f:1))<47){
                hurt(p,(int)s.power);s.power=0;return;
            }
            return;
        }
        for(Prop h:traps)if(h.hp>0&&(h.kind==CRATE||h.kind==BARREL)&&abs(s.x-h.x)<45&&abs(s.y-h.y+rail)<46){
            h.hp-=s.power;if(h.hp<=0){fx(h.x,h.y-65,110,true);score+=120;sound(BLAST);
                prop(items,h.kind==CRATE?GEAR:RAPID,h.x,h.y,0);
                if(h.kind==BARREL)for(Bot q:bots)if(q!=boss&&q.hp>0&&hypot(q.x-h.x,q.cy-h.y)<197){
                    q.hp=max(0,q.hp-71);if(q.hp==0)defeat(q,team[s.owner]);
                }}
            s.power=0;return;
        }
        for(Bot b:bots){
            if(b.hp<=0||b.sub>25||b.x>1350||(s.hits&(1L<<(b.id&63)))!=0||
                (b==boss?!contact(s,b):abs(s.x-b.x)>49||abs(s.y-b.cy)>44))continue;
            impact(s,b);
            if(finish>0)return;
            int gun=team[s.owner].model;
            if(s.kind==ROCKET||s.kind==BOLT||gun==4||gun==8){
                float power=s.power;s.power*=.52f;
                for(Bot q:bots)if(q!=boss&&q.hp>0&&(s.hits&(1L<<(q.id&63)))==0&&hypot(b.x-q.x,b.cy-q.cy)<(s.kind==BOLT?238:gun==4?154:gun==8?98:133)){
                    if(s.kind==BOLT){arc=10;zx=b.x;zy=b.cy;tx=q.x;ty=q.cy;}
                    impact(s,q);if(finish>0)return;
                }
                s.power=power;
            }
            if(!s.pierce){s.power=0;return;}
        }
    }
    // Reserve a contested lane before the leading bumper reaches the item.
    // Only consider drivers still approaching it in the same lane and
    // at the same height. Arc coins are already available per-seat.
    int laneClaim(Prop h){
        int low=Integer.MAX_VALUE,high=-1,seat=-1;
        for(Driver p:team)if(p.hp>0&&h.x>=p.x-50&&Math.abs(p.y-p.z-h.y+h.z)<67){
            if(p.pickups<low){low=p.pickups;seat=p.seat;}
            high=max(high,p.pickups);
        }
        return seat>=0&&high-low>=2?seat:-1;
    }
    private void road(){
        for(Prop h:traps)if(h.hp>0){
            h.age++;h.x-=speed;if(h.x< -80){h.hp=0;continue;}
            for(Driver p:team)if(p.hp>0){
                int bit=1<<p.seat;if((h.passed&bit)!=0)continue;
                float dx=h.x-p.x,gap=abs(h.y-p.y);
                if(h.kind==RAMP)continue;
                if(h.kind==GAP){
                    if(dx< -67)h.passed|=bit;
                    else if(dx<=61&&gap<36){
                        h.passed|=bit;
                        if(p.z>=30){score+=215;p.near++;near++;sound(NEAR);tell("BRIDGE CLEAR  +215");}
                        else hurt(p,12);
                    }
                    continue;
                }
                if(dx>=-72&&dx<75&&gap<40){
                    h.passed|=bit;
                    if(h.kind==GATE&&rise(h)<.4f)continue;
                    else if(p.z>=44){score+=140;near++;p.near++;sound(NEAR);}
                    else if(h.kind==OIL){
                        if(route==2){p.cover=90;score+=95;tell("CLOUD COVER   /   LOCK BROKEN");}
                        else if(p.shield==0)p.slow=route==1?28:54;
                    }
                    else hurt(p,h.kind==MINE?14:12);
                }else if(dx< -72){
                    h.passed|=bit;
                    if(gap>=40&&gap<66){score+=95;near++;p.near++;sound(NEAR);}
                }
            }
        }
        for(Prop h:items)if(h.hp>0){
            h.x-=speed;if(h.x< -60){h.hp=0;continue;}
            if(h.priority>=0){
                Driver first=team[h.priority];
                if(first.hp==0||h.x<first.x-72||abs(first.y-h.y)>100)h.priority=-1;
            }
            if(h.priority<0&&team.length>1&&h.ring==0&&h.x<870)
                h.priority=laneClaim(h);
            Driver winner=null,magnet=null;
            float best=Float.MAX_VALUE,pull=245*245;
            for(Driver p:team)if(p.hp>0&&(h.priority<0||p.seat==h.priority)){
                float dx=p.x-h.x,dy=p.y-p.z-h.y+h.z,d=dx*dx+dy*dy;
                if(h.ring!=0){
                    int bit=1<<p.seat;
                    if(p.ramp==h.ring&&(h.passed&bit)==0&&d<3600){
                        h.passed|=bit;p.ringCoins++;collect(p,COIN);
                        if(h.passed==(1<<team.length)-1)h.hp=0;
                    }
                    continue;
                }
                if(p.magnet>0&&d<pull){magnet=p;pull=d;}
                if(d<(h.kind==COIN?3600:5184)&&(winner==null||p.pickups<winner.pickups||
                        p.pickups==winner.pickups&&d<best)){winner=p;best=d;}
            }
            if(winner!=null){winner.pickups++;collect(winner,h.kind);h.hp=0;}
            else if(magnet!=null){
                h.x+=(magnet.x-h.x)*.22f;h.y+=(magnet.y-h.y)*.22f;h.z+=(magnet.z-h.z)*.22f;
            }
        }
    }
    void step(){
        if(won||lost)return;
        for(Flash f:effects)if(f.age<(f.blast?29:19))f.age++;
        if(lossDelay>0){
            if(lossDelay==30)for(Driver d:team)if(d.hp==0&&d.revive==390)fx(d.x,d.y-d.z-rail*.74f,224,true);
            if(--lossDelay==0)lost=true;
            return;
        }
        if(finish>0){
            encounter.breakup.advance();
            scroll+=route==0?3:1;
            // Combat is over, but a winning jump still has to land.
            for(Driver d:team)if(d.hp>0){
                d.vy*=.83f;
                d.hurt=max(0,d.hurt-1);d.inv=max(0,d.inv-1);
                d.beamLife=d.flash=d.flash2=0;
                if(d.jump>0){
                    --d.jump;
                    float u=d.jump/48f;
                    d.z=height(48-d.jump,d.startHeight);
                    d.angle=d.launchAngle*u*u*u*u+.106f*(float)sin(u*2*PI);
                    if(d.jump==0){d.z=0;d.angle=0;d.land=8;}
                }else{
                    d.z=max(0,d.z-6);d.angle*=.85f;
                    d.bounce=d.land>0?5*(float)sin(d.land*PI/8):
                        (route==0?1.4f:4)*(float)sin((tick+finish)*.086+d.seat);
                    if(d.land>0)d.land--;
                }
            }

            if(finish>116)for(Driver p:team)if(p.hp>0)p.x+=min(32,(finish-116)*.66f);
            if(++finish>164)won=true;
            return;
        }
        if(carrierBeat>0)carrierBeat--;
        if(tick>=920)coolant=false;
        tick++;if(hintTime>0)hintTime--;if(burst>0)burst--;
        if(nitro>0)nitro--;if(beam>0)beam--;
        speed=cruise(tick)*(1+.09f*Fight.clamp(nitro/35f,0,1));scroll+=speed;
        schedule();routes();if(arc>0)arc--;
        for(Driver p:team)drive(p);
        if(volley>0){
            if(volley%9==1)for(Driver p:team)if(p.hp>0){
                Shot s=allocate(p.seat,p.muzzleX(),p.muzzleY(false),duo==10?42:35,0,duo==3?62:duo==10?54:46);
                s.air=p.jump>0&&p.z>38;s.ramp=s.air&&p.ramp!=0;s.kind=MEGA;s.pierce=s.charged=true;s.duo=duo;
                p.flash=3;sound(GUN+p.seat*4+p.id);
            }
            if(++volley>38)volley=0;
        }
        road();if(lost||lossDelay>0)return;
        for(Bot b:bots)if(b.hp>0){advance(b);if(lost||lossDelay>0)return;}
        for(int i=0;i<shotLimit;i++)if(shots[i].power>0){
            flight(shots[i]);if(lost||lossDelay>0||finish>0)return;
        }
        while(shotLimit>0&&shots[shotLimit-1].power==0)shotLimit--;
    }
}
