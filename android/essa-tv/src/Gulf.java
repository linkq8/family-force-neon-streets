package com.familyforce.essa.tv;

import static java.lang.Math.*;

/** Road-only simulation. No Android calls or per-tick collection allocations. */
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
    static final String[] GUNS={"IMPACT","PLASMA","FROST","VOLT"};
    static final int[] TIME={0,0,0,480,540,600,720,360,480,600,510,510};
    private static final int[] CYCLE={0,1,0,2,1,2,0,1,2,0,2,1}, GATES={BAR,RAMP,OIL,CRATE,GATE,MINE,BARREL,RAMP,BAR,OIL,WRECK,GATE};
    private static final int[] HEAL={REPAIR,SHIELD,MAGNET};
    private static final int[] DAMAGE={19,8,15,6},RATE={11,9,9,4},SPEED={27,24,21,29},HP={46,58,102};
    // Native source rectangles, contact point, bore centres and wheels.
    static final class Car {
        final int x,y,w,h,base,u,v,v2,ax,bx,ay,r;
        final float span;
        Car(int x,int y,int w,int h,int base,float span,int u,int v,int v2,int ax,int bx,int ay,int r){
            this.x=x;this.y=y;this.w=w;this.h=h;this.base=base;this.span=span;
            this.u=u;this.v=v;this.v2=v2;this.ax=ax;this.bx=bx;this.ay=ay;this.r=r;
        }
    }
    static final Car[] CARS={
        new Car(878,210,416,312,500,2.12f,1243,304,304,968,1159,462,29),
        new Car(890,201,392,322,503,2.03f,1205,304,326,972,1166,464,32),
        new Car(909,207,360,318,506,1.91f,1231,321,321,977,1147,470,31),
        new Car(898,210,378,320,510,1.88f,1210,307,307,985,1183,467,34)
    };
    static final class Driver {
        final int id,seat;
        final Car car;
        final float scale;
        float x,y,z,vy,stick,target;
        boolean fire,tap,jumpRequest,drag;
        int hp=100,inv,slow,shield,magnet,weapon,time,jump,lock,cool,round,revive;
        int pending,delay,kind,flash,flash2,barrel,beamLife,shortcut;
        int ramp,ringCoins,coins,perfect,airKills,rescues,kills,near,loss,land,hurt;
        float angle,launchAngle,startHeight,bounce;
        float damage;
        boolean charged,penetrate;
        Driver(int seat,int id,float rail,float x,float y){
            this.seat=seat;this.id=id;this.x=x;this.y=y;
            car=CARS[id];scale=car.span*rail/car.w;
        }
        float muzzleX(){return muzzleX(false);}
        float muzzleX(boolean second){
            return x+scale*((car.u-car.x-car.w*.5f)*(float)cos(angle)-((second?car.v2:car.v)-car.base)*(float)sin(angle));
        }
        float muzzleY(boolean second){return y-z+bounce+scale*((car.u-car.x-car.w*.5f)*(float)sin(angle)+((second?car.v2:car.v)-car.base)*(float)cos(angle));}
        void clear(){fire=tap=jumpRequest=drag=false;stick=0;}
    }
    static final class Bot {
        float x,y,cy,hp,max,tx,ty,tc;
        int k,id,row,age,wait,tell,pattern,count,phase,passed,chill,hit;
        int lastSeat,lastTick,nextPair;boolean ram,rear;float leftGun,rightGun;int nextRamp,freeze;
    }
    static final class Shot {
        int owner,kind,age,offset;
        float x,y,vx,vy,power;
        boolean pierce,charged,air,ramp;int duo;
        // A fixed bot slot is only hit once per projectile. Slots rotate on reuse.
        long hits;
    }
    static final class Prop {
        float x,y,z;
        int kind,passed,serial,age,ring;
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
        tick=DURATION;section=3;scroll=a.scroll;speed=cruise(tick);level=a.level;gears=a.gears;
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
        encounter=f;
        int n=f.players;
        rail=n==1?125:n==2?111:91;
        lanes=n>2?new int[]{372,464,556,648}:new int[]{386,511,636};
        team=new Driver[n];
        for(int i=0;i<n;i++)team[i]=new Driver(i,f.team[i].hero.ordinal(),rail,n==1?191:144+(i%2)*164,lanes[n==1?1:i]);
        for(int i=0;i<bots.length;i++)bots[i]=new Bot();
        for(int i=0;i<shots.length;i++)shots[i]=new Shot();
        for(int i=0;i<traps.length;i++)traps[i]=new Prop();
        for(int i=0;i<items.length;i++)items[i]=new Prop();
        for(int i=0;i<effects.length;i++){effects[i]=new Flash();effects[i].age=19;}
        java.util.Arrays.fill(recent,-4);
    }
    void clear(){for(Driver p:team)p.clear();}
    private void sound(int id){
        if(audio!=null&&tick-recent[id]>=2){recent[id]=tick;audio.cue(id);}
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
        p.hurt=12;p.loss+=min(p.hp,n);p.hp=max(0,p.hp-n);p.inv=75;streak=0;charge=max(0,charge-2);
        sound(HURT);fx(p.x+27,p.y-p.z-57,98,false);
        if(p.hp==0){
            p.pending=p.flash=p.flash2=p.beamLife=0;p.revive=390;encounter.fallen=true;
            for(Driver q:team)if(q.hp>0)return;
            lost=true;clear();
        }
    }
    void prop(Prop[] pool,int k,float x,float y,float z){
        if(pool==traps&&k!=GAP)for(Prop h:traps)if(h.hp>0&&abs(h.x-x)<215&&h.y==y)return;
        for(Prop h:pool)if(h.hp<=0){
            h.x=x;h.y=y;h.z=z;h.kind=k;h.passed=h.age=h.ring=0;h.hp=k==BARREL?18:32;h.serial=++serial;
            if(pool==traps){
                if(k==RAMP){
                    arc(h);
                    if(tick>=1500&&tick<3090&&boss==null){
                        prop(traps,GAP,x+199,y,0);tell("BRIDGE OUT   /   FOLLOW THE COINS OR CHANGE LANE");
                    }
                }else if(k!=OIL&&k!=GAP)sound(WARN);
            }else if(k!=COIN)for(Prop ramp:traps)
                if(ramp.hp>0&&ramp.kind==RAMP&&h.y==ramp.y&&h.x>ramp.x-200&&h.x<ramp.x+532)h.x=ramp.x+610;
            return;
        }
    }
    void spawn(int k,int row,float x){
        for(int i=0;i<bots.length;i++){
            Bot b=bots[botIndex++%bots.length];
            if(b.hp>0)continue;
            b.x=x;b.y=lanes[row];b.cy=b.y-rail;b.k=k;b.row=row;b.id=++serial;
            b.lastSeat=-1;b.nextPair=0;b.rear=x<0;b.ram=false;b.freeze=b.hit=b.chill=b.age=b.count=b.pattern=b.tell=b.passed=b.phase=0;
            b.max=b.hp=k==BOSS?2680+1160*(team.length-1):HP[k]*(1+.11f*(team.length-1));
            b.wait=k==BOSS?98:95+row*7;
            if(k==BOSS){
                boss=b;b.leftGun=b.rightGun=b.hp*.1675f;tell("DESTROY BOTH SIDE CANNONS");sound(ALERT);
                for(Driver p:team){p.hp=max(55,p.hp);p.revive=0;}
            }
            return;
        }
    }
    private void schedule(){
        int n=lanes.length,party=team.length;
        if(tick==1||tick%(DURATION/4)==0&&tick<DURATION){section=tick/(DURATION/4);tell(AREAS[section]);}
        if(tick==DURATION){
            for(Bot b:bots)b.hp=0;
            for(Shot s:shots)s.power=0;
            for(Prop h:traps)h.hp=0;
            for(Prop h:items)h.hp=0;
            shotLimit=0;spawn(BOSS,1,1420);encounter.bankRelics=encounter.relics;checkpoint=new Save(this);return;
        }
        if(tick>DURATION)return;
        if(tick==40){spawn(0,1,1250);prop(items,GEAR,1120,lanes[1],0);}
        if(tick>=175&&tick<DURATION-350&&tick>=nextWave){
            int interval=134-10*(party-1),i=(tick-175)/interval,row=(i*5+i/3)%n,k=CYCLE[i%CYCLE.length];
            spawn(k,row,1420);
            if(party>1&&i%3==1||section>=2&&i%6==2)spawn((k+1)%3,(row+1)%n,1540);
            if(party==4&&i%4==2)spawn(0,(row+2)%n,1620);
            if(i%9==5){spawn(1,(row+1)%n,-145);sound(WARN);}nextWave=tick+interval;
        }
        if(tick>=164&&tick<DURATION-300&&tick>=nextGate){
            int i=gate++,row=i==1?1:(1+i*2+i/2)%n,y=lanes[row],k=GATES[i%GATES.length];
            prop(traps,k,1410,y,0);
            if(k==RAMP){
                if(i==1)tell("FOLLOW THE COINS   /   AUTO JUMP");
                else if(tick<1500||tick>=3090)prop(traps,BARREL,1490,lanes[(row+1)%n],0);
            }else if(i%3==2)prop(items,SHIELD,1470,lanes[(row+1)%n],0);
            nextGate=tick+215-section*10;
        }
        if(tick>=295&&tick<DURATION-92&&tick>=nextDrop){
            int i=drops++,row=(2*i+1+i/2)%n;
            int k=i%2==0?GEAR:i%4==1?RAPID+i/4%5:HEAL[i/4%3];
            prop(items,k,1440,lanes[row],0);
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
    private void incline(Driver p){
        p.z=p.angle=0;
        for(Prop h:traps)if(h.hp>0&&h.kind==RAMP&&(h.passed&(1<<p.seat))==0&&abs(h.y-p.y)<42){
            float dx=p.x-h.x;
            if(dx< -174||dx>66)continue;
            float a=(p.car.ax-p.car.x-p.car.w*.5f)*p.scale,b=(p.car.bx-p.car.x-p.car.w*.5f)*p.scale;
            float back=Fight.clamp((dx+a+91)*.315f,0,55),front=Fight.clamp((dx+b+91)*.315f,0,55);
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
        p.bounce=p.jump>0||p.angle!=0?0:p.land>0?(float)sin(p.land*PI/8)*5:
            (float)sin(surface*.043+p.seat)*(section==2?.41f:section==1?1.06f:.8f)
            +(section==1?(float)(exp(-(surface%226)/49)*sin(surface%226*.086)*3.5):0);
        float goal=team.length==1?191:144+p.seat%2*164;
        for(int i=0;i<p.seat;i++){
            Driver q=team[i];float gap=abs(q.y-p.y);
            if(q.hp>0&&gap<89)goal=max(goal,q.x+(team.length>2?181:232)*Fight.clamp((89-gap)/35,0,1));
        }
        p.x+=Fight.clamp(goal-p.x,-12,12);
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
            s.offset=0;s.hits=0;s.age=s.duo=0;s.air=s.ramp=s.charged=s.pierce=false;s.kind=0;
            return s;
        }
        throw new IllegalStateException("shot budget");
    }
    private void fire(Driver p){
        int id=p.id,k=p.weapon;
        p.tap=false;p.round++;
        int count=k==TRIPLE?3:id==1||level>=3?2:1;
        p.charged=id==3&&p.round%4==0;
        p.barrel=0;p.kind=k;p.penetrate=k==PLASMA||id==0||level==4||k==LASER;
        p.damage=DAMAGE[id]*(1+(level-1)*.22f)*(burst>0?1.5f:1)*(k==MEGA?2.3f:k==ROCKET?1.85f:1);
        if(p.charged)p.damage*=1.7f;
        if(count==2&&id!=1)p.damage*=.68f;
        if(count==3)p.damage*=.82f;
        if(k==LASER){p.damage=8+2*level;p.beamLife=6;}
        if(k==PLASMA)p.damage*=1.32f;
        if(k==BOLT)p.damage*=1.21f;
        p.pending=count-(id==1?2:1);p.delay=2;
        p.cool=max(p.pending*2+1,k==LASER?4:max(2,round(RATE[id]*(k==RAPID?.49f:1)*(burst>0?.7f:1))));
        launch(p,false);
        if(id==1)launch(p,true);
        sound(k==LASER?BEAM:GUN+4*p.seat+id);
    }
    private void launch(Driver p,boolean second){
        Shot s=allocate(p.seat,p.muzzleX(second),p.muzzleY(second),p.kind==LASER?52:SPEED[p.id],0,p.damage);
        if(p.kind==TRIPLE)s.offset=(p.barrel++-1)*29;
        s.air=p.jump>0&&p.z>38;s.ramp=s.air&&p.ramp!=0;s.kind=p.kind;s.pierce=p.penetrate;s.charged=p.charged;
        if(second)p.flash2=3;else p.flash=3;
    }
    private void defeat(Bot b,Driver killer){
        killer.kills++;
        kills++;best=max(best,++streak);
        score+=(b==boss?2000:130+b.k*40)+min(streak,10)*12;
        fx(b.x,b.cy,b==boss?235:138,true);sound(BLAST);
        if(b==boss){
            finisher=killer.seat;finish=1;clear();sound(FINISH);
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
    private void attack(Bot b){
        boolean big=b==boss;
        if(b.tell>0){
            if(--b.tell>0)return;
            if(b.pattern==3){
                beam=16;beamY=b.ty-47;sound(BEAM);
                for(Driver q:team)if(q.hp>0&&abs(q.y-b.ty)<45&&q.z<46)hurt(q,16);
            }else if(b.pattern==1)prop(traps,MINE,max(960,b.x),b.ty,0);
            else if(b.pattern==2)b.ram=true;
            else{
                float ox=b.x-38,oy=b.cy;
                if(big&&b.phase==0){ox=gunX(b,b.leftGun>0&&b.count%2==0);oy=b.y-rail*1.4f;}
                if(big&&b.phase==1)prop(traps,MINE,b.x,lanes[(b.row+2)%lanes.length],0);
                double angle=atan2(b.tc-oy,b.tx-ox);
                int spread=big&&b.phase>0?1:0;
                float speed=big?7.6f:6.7f;
                for(int i=-spread;i<=spread;i++){
                    double a=angle+i*.17;
                    allocate(-1,ox,oy,(float)cos(a)*speed,(float)sin(a)*speed,big?12:8);
                }
                sound(ENEMY);
            }
            b.count++;b.wait=big?(b.phase==1?28:72-b.phase*16):128;return;
        }
        if(b.x<730||b.x>1210||b.ram||--b.wait>0)return;
        int living=0;for(Driver p:team)if(p.hp>0)living++;
        if(living==0)return;
        int target=(b.id+b.count)%living;
        for(Driver p:team)if(p.hp>0&&target--==0){
            b.tx=p.x;b.ty=p.y;b.tc=p.y-rail*.52f;break;
        }
        b.pattern=big?(b.phase==1&&b.count%2==1?1:b.phase==2&&b.count%2==1?3:0):b.k==2?1:b.k==0&&b.id%2==1?2:0;
        if(b.pattern==2)b.ty=b.y;
        b.tell=big?(b.phase==1?43:66-b.phase*4):55;
        if(big)sound(CHARGE);
    }
    private void advance(Bot b){
        b.age++;if(b.hit>0)b.hit--;
        if(b.freeze>0){b.freeze--;return;}
        if(b.chill>0&&--b.chill%2==1)return;
        if(b==boss){
            int phase=b.rightGun>0?0:b.hp<=b.max*.33f?2:1;
            if(b.phase!=phase){
                b.phase=phase;b.tell=b.count=0;b.wait=phase==1?1:62;fx(b.x,b.cy,118,true);sound(ALERT);
                tell(phase==1?"EVADE MISSILES AND MINES":"JUMP AND FIRE AT THE ROOF CORE");
                if(phase==2){for(Prop h:traps)h.hp=0;b.nextRamp=b.age;}
            }
            b.x=max(1037,b.x-3.9f);
            if(b.tell==0){
                b.row=phase==2?1:(1+b.age/164)%lanes.length;
                b.y+=Fight.clamp(lanes[b.row]-b.y,-2.6f,2.6f);
            }
            if(phase==2&&b.age>=b.nextRamp){
                prop(traps,RAMP,b.count==0?900:1290,lanes[1],0);b.nextRamp=b.age+207;
            }
        }else if(b.rear){
            b.x+=5.5f;if(b.x>=975){b.rear=false;b.wait=27;b.passed=0;}return;
        }else{
            b.x-=b.ram?7.8f:b.x>980?4.6f:b.k==2?1.8f:2.45f;
            if(b.x< -155){b.hp=0;return;}
            if(b.tell==0&&!b.ram&&b.k==1&&b.age==106)b.row=(b.row+1)%lanes.length;
            if(b.tell==0)b.y+=Fight.clamp(lanes[b.row]-b.y,-3,3);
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
            score+=90;b.nextPair=tick+70;encounter.pairMask=(1<<s.owner)|(1<<b.lastSeat);fx(b.x,b.cy,46,false);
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
        if(team[s.owner].id==2&&b!=boss)b.chill=65;
        fx(s.x,s.y,s.kind==ROCKET?100:s.charged?80:47,false);
        if(b.hp==0){
            if(s.air&&b!=boss){team[s.owner].airKills++;score+=180;tell("AIR STRIKE   +180");sound(NEAR);}
            defeat(b,team[s.owner]);
        }else sound(HIT);
    }
    private void flight(Shot s){
        if(s.owner>=0&&s.age++==0)return;
        s.x+=s.vx;s.y+=s.vy;if(s.age==2)s.y+=s.offset;
        if(s.x< -60||s.x>1450||s.y<=0||s.y>=760){s.power=0;return;}
        if(s.owner<0){
            for(Driver p:team)if(p.hp>0&&abs(s.x-p.x)<69&&abs(s.y-p.y+p.z+rail*.52f)<47){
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
            if(b.hp<=0||b.x>1350||(s.hits&(1L<<(b.id&63)))!=0||
                (b==boss?!contact(s,b):abs(s.x-b.x)>49||abs(s.y-b.cy)>44))continue;
            impact(s,b);
            if(finish>0)return;
            if(s.kind==ROCKET||s.kind==BOLT){
                float power=s.power;s.power*=.52f;
                for(Bot q:bots)if(q!=boss&&q.hp>0&&(s.hits&(1L<<(q.id&63)))==0&&hypot(b.x-q.x,b.cy-q.cy)<(s.kind==BOLT?238:133)){
                    if(s.kind==BOLT){arc=10;zx=b.x;zy=b.cy;tx=q.x;ty=q.cy;}
                    impact(s,q);if(finish>0)return;
                }
                s.power=power;
            }
            if(!s.pierce){s.power=0;return;}
        }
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
                    else if(h.kind==OIL){if(p.shield==0)p.slow=54;}
                    else hurt(p,h.kind==MINE?14:12);
                }else if(dx< -72){
                    h.passed|=bit;
                    if(gap>=40&&gap<66){score+=95;near++;p.near++;sound(NEAR);}
                }
            }
        }
        for(Prop h:items)if(h.hp>0){
            h.x-=speed;if(h.x< -60){h.hp=0;continue;}
            for(Driver p:team)if(p.hp>0){
                float dx=p.x-h.x,dy=p.y-p.z-h.y+h.z,d=dx*dx+dy*dy;
                if(h.ring!=0){
                    int bit=1<<p.seat;
                    if(p.ramp==h.ring&&(h.passed&bit)==0&&d<3600){
                        h.passed|=bit;p.ringCoins++;collect(p,COIN);
                        if(h.passed==(1<<team.length)-1)h.hp=0;
                    }
                    continue;
                }
                if(p.magnet>0&&d<245*245){h.x+=dx*.22f;h.y+=(p.y-h.y)*.22f;h.z+=(p.z-h.z)*.22f;}
                if(d<(h.kind==COIN?3600:5184)){collect(p,h.kind);h.hp=0;break;}
            }
        }
    }
    void step(){
        if(won||lost)return;
        for(Flash f:effects)if(f.age<19)f.age++;
        if(finish>0){
            scroll+=6;
            if(finish<51&&finish%8==0)fx(boss.x+(float)cos(finish)*112,boss.cy+(float)sin(finish)*57,168,true);
            if(finish>95)for(Driver p:team)if(p.hp>0)p.x+=min(32,(finish-95)*.66f);
            if(++finish>164)won=true;
            return;
        }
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
        road();if(lost)return;
        for(Bot b:bots)if(b.hp>0){advance(b);if(lost)return;}
        for(int i=0;i<shotLimit;i++)if(shots[i].power>0){
            flight(shots[i]);if(lost||finish>0)return;
        }
        while(shotLimit>0&&shots[shotLimit-1].power==0)shotLimit--;
    }
}
