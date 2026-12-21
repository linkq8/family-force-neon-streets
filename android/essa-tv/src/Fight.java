package com.familyforce.essa.tv;

/** Pure 60 Hz lane simulation. Coordinates are feet in the 1280 x 720 arena. */
final class Fight {
    static final int FREE=0, PUNCH=1, KICK=2, LEAP=3, DASH=4, BURST=5, BLOCK=6, HURT=7, DOWN=8;
    static final int QUICK=9, LINK=10;
    static final int READY=0, WINDUP=1, STRIKE=2, RECOIL=3, FALL=4;
    static final int ENTRY=5, HELD=6, THROWN=7;
    static final int CHILL=3, REACH=4, FIST=5, FROST=6;
    static final int NORMAL=0, RUSH=1, SHOCK=2;
    // Show the jump prompt when a leap started on this tick clears contact at age 8.
    static final int JUMP_CUE=19;
    static final int RUSH_DEPTH=43, SHOCK_RANGE=238, SHOCK_DEPTH=96;
    static final String[] MARKET_NAMES={"LANTERN GATE","CROSSROADS","NIGHT BAZAAR","MARKET ENFORCER"};
    static final int MAX_HP=120;
    static final String[] NAMES={"APPROACH","PINCER","PRESSURE","BOSS"};
    static final class Enemy {
        float x,y,walk,velocity,launch,end;
        int pattern,trail,trailDelay,casts,victims;
        Fight thrower;
        float z;
        boolean duet,split;
        int exposed,broken,cold,thaw,chill,launchTicks,lastTick,nextPair;
        Fight lastHit,shover;
        boolean frostHead(){return !split&&(pattern==FROST||duet);}
        boolean frostLane(float distance,float depth){
            return Math.abs(depth)<=36 || duet&&Math.abs(Math.abs(depth)-distance*.20f)<=29;
        }
        int reach(){
            if(pattern==REACH)return 248;
            if(pattern==CHILL)return 172;
            if(pattern==FIST)return duet?750:318;
            if(pattern==FROST)return 750;
            return armored?198:boss?165:140;
        }
        int depth(){return pattern==REACH?37:pattern==CHILL?53:pattern>=FIST?54:armored?60:49;}
        int ice,hp,max,face,state,age,wait,wind;
        boolean boss,moving,armored;
        int type,role,pulse,repair,weld,loft,flankTime;
        boolean flanked,disarmed;
        Fight launcher;
        void spawn(float px,float py,int health,boolean big,int delay){
            role=pulse=weld=loft=flankTime=0;repair=1;flanked=disarmed=false;launcher=null;
            x=px; y=py; hp=max=trail=health;trailDelay=pattern=0;launch=end=px; boss=big; wait=delay;
            exposed=broken=cold=thaw=chill=launchTicks=nextPair=0;lastHit=shover=null;split=false;
            ice=casts=victims=0;z=0;thrower=null;duet=false;state=READY; age=0; armored=false; velocity=walk=0; moving=false; face=px>640?-1:1;
        }
        boolean visible(){return max>0 && (hp>0 || age<56);}
    }
    // Transient district state. Only the team leader owns the world and medals.
    final Breakup breakup=new Breakup();
    int storm;
    // Per-run values live on the party leader. Per-actor values reset at spawn.
    boolean elite;
    int marketLevel=-1;
    Bazaar street;
    boolean tossing,toolSwing;
    void marketDamage(int amount){
        damageTaken+=Math.min(health,amount);lead.clean=false;
        health=Math.max(0,health-amount);invincible=52;damageSound++;trailDelay=18;
        if(health<=0)lead.fallen=true;
        enter(health==0?DOWN:HURT,health==0?85:16);
    }
    int capacitor,dischargePower,skate,shards,kickback,flash,duo,duoTime,chains;
    float frostX,frostY,shardX,shardY;
    final int[] partnerships=new int[16],bankPairs=new int[16];
    void bankTeam(){System.arraycopy(partnerships,0,bankPairs,0,16);}
    Fight finisher;
    Enemy focus;
    int focusTime;
    int bestDuo(){
        int best=0;
        for(int i=1;i<16;i++)if(partnerships[i]>partnerships[best])best=i;
        return best;
    }
    void teamPlay(int mask,int value){
        if((mask&(mask-1))==0)return;
        pairMask=mask;partnerships[mask]+=value;
    }
    boolean combat(){return !practice&&!district.vehicle();}
    private int role(int slot){
        if(practice||bossWave()||wave==0&&!sundae())return 0;
        if(slot==0)return 3;
        return 1+(wave+district.ordinal()+slot-1)%2;
    }
    private void tactics(){
        for(int i=0;i<foes.length;i++){
            Enemy e=foes[i];
            if(e.hp<=0||e.boss||e.state>=ENTRY)continue;
            if(e.role==0)e.role=role(i);
            if(e.pulse>0)e.pulse--;
            if(e.state!=READY||e.ice>0)continue;
            for(int j=0;j<foes.length;j++){
                Enemy v=foes[j];
                if(e==v||v.hp<=0||v.state>=ENTRY)continue;
                float ax=v.x-e.x,ay=v.y-e.y;
                if(e.role==2&&e.repair>0&&v.hp*4<v.max*3&&Math.abs(ax)<460&&Math.abs(ay)<160){
                    if(++e.weld>=36){
                        v.hp=Math.min(v.max,v.hp+12);v.trail=Math.max(v.trail,v.hp);
                        e.repair--;e.pulse=22;e.weld=0;say("REPAIR   /   +12",26);
                    }
                }
                if(j<i&&Math.abs(ax)<93&&Math.abs(ay)<41){
                    e.y=clamp(e.y+(ay>0?-1.3f:1.3f),top(),bottom());
                    e.x=clamp(e.x+(ax>0?-1.4f:1.4f),60,1220);
                }
            }
        }
    }
    private boolean screened(Enemy e){
        if(action==BURST||finish!=0||action==KICK||action==LEAP)return false;
        for(Enemy v:foes)if(v!=e&&v.role==1&&v.hp>0&&v.state==READY&&v.broken==0&&v.ice==0
                &&(v.x-x)*(v.x-e.x)<=0&&Math.abs(v.x-e.x)<145&&Math.abs(v.y-e.y)<57){
            v.pulse=12;lead.say("SHIELD   /   KICK",22);return true;
        }
        return false;
    }
    float liveRail(){return (storm/228)%2==0?471:591;}
    int discharge(){return storm%228;}
    private void relay(){
        if(district!=District.RELAY||transition!=0)return;
        ++storm;
        if(discharge()==151)say("LIVE RAIL    /    MOVE OR JUMP",54);
        if(discharge()!=210)return;
        // A single, warned discharge per cycle. Lure a robot in to break its guard.
        float rail=liveRail();
        for(Enemy e:foes)if(e.hp>0&&e.state<ENTRY&&Math.abs(e.y-rail)<36){
            e.broken=90;e.armored=false;e.state=RECOIL;e.velocity=0;e.age=0;
            e.exposed=50;e.wait=51;e.hp=Math.max(1,e.hp-24);
        }
        for(int i=0;i<players;i++){
            Fight h=team[i];
            if(h.health<=0||h.z>25||h.invincible>0||Math.abs(h.y-rail)>=36)continue;
            h.slow=24;h.damageSound++;h.trailDelay=12;
            h.damageTaken+=Math.min(8,h.health);h.health=Math.max(0,h.health-8);
            h.invincible=36;clean=false;
            if(h.health==0){h.enter(DOWN,85);fallen=true;}
        }
    }
    int suit,relics,bankRelics,bossTicks,pairMask,callSerial,callId;
    int rush,charge,arcTicks,seat,tableLife,tableFx;
    float arcX,arcY,arcEndX,arcEndY;
    boolean fallen,fastJab,coin,tableDrop;
    float coinX,coinY,tableX,tableY;
    static final int[] LIMITS={24,32,40,27,30,42,34,35,45},GOALS={3,6,3,3,3,3,3,3,3};
    static final String[] CONTRACTS={
        "LAND 12 HITS","DODGE TWICE","ONE PERFECT RAMP","15 HIT COMBO","TAKE UNDER 40 DAMAGE",
        "6 NEAR MISSES","WIN WITH NO RETRY","18 HIT COMBO","3 AIR KOS"};
    boolean contract(){
        if(!won||practice||bossPractice)return false;
        int strikes=0,evades=0,loss=0,perfectRamps=0,airKills=0;
        for(int i=0;i<players;i++){
            strikes+=team[i].hits;evades+=team[i].dodges;loss+=team[i].damageTaken;
            if(gulf!=null){perfectRamps+=gulf.team[i].perfect;airKills+=gulf.team[i].airKills;}
        }
        switch(district){
            case MARKET:return strikes>=12;
            case SUNDAE:return evades>=2;
            case GULF:return perfectRamps>0;
            case TRANSIT:return bestChain>=15;
            case HARBOR:return loss<40;
            case OCEAN:return gulf.near>=6;
            case RELAY:return attempts==0;
            case PALACE:return bestChain>=18;
            default:return airKills>=3;
        }
    }
    // Only a victory followed by NEXT can carry a benefit forward. All timers
    // use simulation ticks so pauses and hit-stop don't consume collection time.
    static final int POWER=1, COVER=2, COOL=3, PULL=4, LANCE=5;
    static final String[] DELIVERY={"","OVERDRIVE","BARRIER","CRYO ROUNDS","SALVAGE MAGNET","PLASMA"};
    static final String[] OFFER={"","","","ICE  /  QUICK WIN FOR SHIELD",
        "MAGNET  /  QUICK WIN FOR SHIELD","PLASMA  /  QUICK WIN FOR SHIELD"};
    int carry,sourceSeat,dropTime,secured;
    float moduleX,moduleY;
    int module(){
        return district==District.SUNDAE?COOL:district==District.HARBOR?PULL:district==District.PALACE?LANCE:0;
    }
    void offer(Enemy boss){
        if(module()==0||dropTime!=0||secured!=0||practice||bossPractice)return;
        moduleX=clamp(boss.x+(boss.x>640?-263:263),126,1154);
        moduleY=boss.y>(top()+bottom())/2f?top()+22:bottom()-22;
        dropTime=300;
        say(OFFER[module()],110);
    }
    void takeModule(){
        if(dropTime<=0)return;
        for(int i=0;i<players;i++){
            Fight h=team[i];
            if(h.health<=0||h.z>48||Math.abs(h.x-moduleX)>52||Math.abs(h.y-moduleY)>43)continue;
            secured=module();sourceSeat=i;dropTime=0;
            say(DELIVERY[secured],72);return;
        }
        --dropTime;
    }
    int delivery(){
        if(!won||practice||bossPractice||district==District.SKY)return 0;
        if(module()!=0)return secured;
        return contract()?POWER:0;
    }
    // One integer includes the collector, so the arrival color survives a reload.
    int parcel(){return delivery()==0?0:delivery()+8*(module()==0?0:sourceSeat);}
    void receive(int packed){
        int kind=packed&7,seat=packed>>>3;
        if(packed<1||seat>=players||practice||bossPractice||checkpoint!=0||carry!=0)return;
        int expected=district==District.GULF?COOL:district==District.OCEAN?PULL:
            district==District.SKY?LANCE:POWER;
        if(district==District.MARKET||kind!=expected&&(kind!=COVER||gulf==null))return;
        carry=kind;sourceSeat=seat;
        for(int i=0;i<players;i++){
            if(gulf==null){team[i].boost=240;continue;}
            Gulf.Driver d=gulf.team[i];
            if(kind==COVER)d.shield=360;
            if(kind==PULL)d.magnet=510;
            if(kind==LANCE){d.weapon=Gulf.PLASMA;d.time=420;}
        }
        if(kind==COOL)gulf.coolant=true;
    }
    int medals(){
        if(!won||practice||bossPractice)return 0;
        int d=district.ordinal();
        return (fallen?0:1)|(bossTicks>0&&bossTicks<=LIMITS[d]*60?2:0)|(relics>=GOALS[d]?4:0);
    }
    void call(int id){lead.callId=id;lead.callSerial++;}
    private void streetProps(){
        if(tableFx>0)tableFx--;
        if(bossWave()||travel||transition>0||practice)return;
        for(int i=0;i<players;i++){
            Fight h=team[i];
            if(h.health<=0)continue;
            if(coin&&Math.abs(coinX-h.x)<50&&Math.abs(coinY-h.y)<45){
                coin=false;relics++;score+=320;crateSound++;say("GOLD   +320",35);
            }
            if(tableDrop&&Math.abs(tableX-h.x)<47&&Math.abs(tableY-h.y)<42){
                tableDrop=false;h.power=Math.min(100,h.power+18);score+=180;crateSound++;say("POWER   +18",32);
            }
            if(tableLife==0||Math.abs(h.y-tableY)>50)continue;
            float reach=(tableX-h.x)*h.face;
            boolean hand=!h.tossing&&h.action==PUNCH&&(h.age==(h.fastJab?5:7)||h.age==12);
            if(reach>=0&&reach<=(hand?135:178)&&(hand||h.action==KICK&&h.age==10||h.action==BURST&&h.age==12)){
                tableLife=Math.max(0,tableLife-(hand?1:2));crateSound++;if(tableLife==0)breakTable();
            }
        }
    }
    private void breakTable(){if(street!=null)street.item(Bazaar.BOARD,tableX,tableY);tableLife=0;tableDrop=street==null;tableFx=22;score+=150;}
    private void shove(Enemy e){
        if(e.launchTicks<=0||e.hp<=0||e.state!=RECOIL)return;
        Fight h=e.shover;e.launchTicks--;
        if(tableLife>0&&Math.abs(e.y-tableY)<49&&Math.abs(e.x-tableX)<79)breakTable();
        if(e.x<87||e.x>1193){
            e.launchTicks=0;h.thrownHit(e,sundae()?e.hp:22,e.velocity<0?1:-1);
            if(sundae()){e.z=0;e.velocity=0;}
            say(sundae()?"SPLASH   +250":"WALL HIT",35);return;
        }
        for(Enemy other:foes)if(other!=e&&other.hp>0&&other.state<ENTRY&&!other.boss
                &&(other.x-e.x)*e.velocity>0&&Math.abs(other.x-e.x)<88&&Math.abs(other.y-e.y)<50){
            h.thrownHit(other,19,e.velocity<0?-1:1);e.launchTicks=0;break;
        }
    }
    private void onContact(Enemy e,boolean heavy){
        if(lead.players>1&&!linked&&e.lastHit!=null&&e.lastHit!=this&&lead.clock-e.lastTick<=15&&lead.clock>=e.nextPair){
            lead.teamPlay(1<<seat|1<<e.lastHit.seat,180);e.nextPair=lead.clock+42;score+=180;
            e.lastHit.sync=Math.min(100,e.lastHit.sync+12);sync=Math.min(100,sync+12);lead.say("IN SYNC   +180",30);
        }
        if(linked&&lead.players>1&&lead.partner!=null)
            lead.pairMask=1<<seat|1<<(this==lead.partner?lead.linkStarter:lead.partner.seat);
        e.lastHit=linked?null:this;e.lastTick=lead.clock;
        if(!e.boss&&heavy&&e.hp>0){e.shover=this;e.launchTicks=12;}
        if(linked)return;
        if(hero==Hero.ESSA&&heavy&&!e.boss)e.velocity*=1.45f;
        if(hero==Hero.SULAIMAN)rush=33;
        if(hero==Hero.SHAIKHA&&e.hp>0){
            e.chill=118;
            if(!e.boss||e.thaw==0){
                if(++e.cold>=3||action==BURST){
                    e.ice=e.boss?16:54;e.cold=0;e.thaw=e.boss?135:72;e.velocity=0;
                }
            }
        }
        if(hero==Hero.ADAM&&++charge==4){
            charge=0;Enemy next=null;float distance=355;
            for(Enemy v:foes)if(v!=e&&v.hp>0&&!v.boss&&v.state<ENTRY&&Math.abs(v.y-e.y)<143&&Math.abs(v.x-e.x)<distance){
                next=v;distance=Math.abs(v.x-e.x);
            }
            if(next!=null){
                arcX=e.x;arcY=e.y-86;arcEndX=next.x;arcEndY=next.y-86;arcTicks=12;
                thrownHit(next,21,next.x>e.x?1:-1);
            }else{power=Math.min(100,power+8);}
        }
    }
    final Sundae court=new Sundae();
    final Enemy[] foes;
    boolean sundae(){return district==District.SUNDAE&&!practice;}
    boolean enhanced(){return market()||sundae();}
    int totalFoes(){return sundae()?26+6*(players-1):market()?8:6;}
    boolean bossWave(){return wave==district.waves()-1;}
    boolean bossPractice;
    void trainBoss(){
        bossPractice=true;street=null;
        if(gulf!=null){gulf.tick=gulf.duration-1;gulf.section=wave=3;gulf.level=3;return;}
        wave=district.waves()-1;scroll=wave*SEGMENT;
        coin=false;spawn();
    }
    Gulf gulf;
    String song(){return gulf!=null?(gulf.boss==null?district.track:"boss_gulf"):bossWave()?(sundae()?"boss_sundae":"boss"):district.track;}
    int top(){return sundae()?530:438;}
    int bottom(){return sundae()?660:625;}
    int sync,checkpoint,bank,bankKills,bankPerfect,bankChain;
    int kills,hits,dodges,rescues,damageTaken,aid,boost,attempts;
    final int[] saved=new int[10];
    private int personalBest;
    private boolean evaded;
    private void savePilot(){
        saved[0]=kills;saved[1]=hits;saved[2]=dodges;saved[3]=rescues;saved[4]=damageTaken;
        saved[5]=power;saved[6]=sync;saved[7]=bestChain;saved[8]=health;saved[9]=personalBest;
    }
    private void restorePilot(){
        kills=saved[0];hits=saved[1];dodges=saved[2];rescues=saved[3];damageTaken=saved[4];
        power=Math.max(70,saved[5]);sync=saved[6];bestChain=saved[7];
        health=healthTrail=Math.max(hero.hp/2,saved[8]);personalBest=saved[9];
    }
    private boolean teamCharge;
    private static final int[] TEAM_HIT={0,0,0,126,0,100,111,0,0,95,92,0,105};
    private static final int[] TEAM_REACH={0,0,0,600,0,620,690,0,0,680,780,0,730};
    int combo,finish,counter,slow,tap,prior,tapLife,linkKind;
    boolean blitz,air;
    Enemy grab;
    private void clearMoves(){
        toolSwing=tossing=false;focus=null;focusTime=dischargePower=0;grab=null;combo=finish=counter=slow=tap=prior=tapLife=linkKind=0;blitz=air=false;
    }
    final Fight[] team;
    final Fight lead;
    int linkStarter,players=1, linkTime, linkSound, assists;
    Fight helper, partner;
    boolean quick, linked;
    Fight(){
        foes=new Enemy[]{new Enemy(),new Enemy(),new Enemy(),new Enemy(),new Enemy()};
        lead=this;team=new Fight[4];team[0]=this;
    }
    private Fight(Fight parent){
        lead=parent;foes=parent.foes;team=parent.team;
    }
    // One encounter, enemy clock and camera. Each pilot owns input, pose, contacts and health.
    void lineup(Hero[] picks,int count){
        if(count<1||count>4)throw new IllegalArgumentException();
        players=count;
        for(int i=0;i<count;i++){
            if(team[i]==null)team[i]=new Fight(this);
            team[i].hero=picks[i];
        }
    }
    boolean solo(){return lead.players==1;}
    private Fight nearest(Enemy e){
        Fight best=null;float distance=Float.MAX_VALUE;
        for(int i=0;i<players;i++){
            Fight h=team[i];
            float d=Math.abs(h.x-e.x)+Math.abs(h.y-e.y)*1.6f;
            if(h.health>0&&d<distance){best=h;distance=d;}
        }
        return best==null?this:best;
    }
    private int activeCount(){
        int n=0;for(int i=0;i<players;i++)if(team[i].health>0)n++;
        return n;
    }
    // A soft shoulder separation only when players are walking or idle.
    // Never displace an active strike, rescue, leap, slide or knocked-down player.
    private void spreadTeam(){
        for(int i=0;i<players;i++)for(int j=i+1;j<players;j++){
            Fight a=team[i],b=team[j];
            if(a.health<=0||b.health<=0||a.aid>0||b.aid>0||a.z!=0||b.z!=0||
               a.linked||b.linked||a.grab!=null||b.grab!=null||Math.abs(a.y-b.y)>34)continue;
            float gap=a.x-b.x;
            if(Math.abs(gap)>60)continue;
            if(a.action!=FREE||b.action!=FREE){
                // Keep attack depth inside the contact band. Yield to deliberate steering.
                if(Math.abs(a.dy)>.2f||Math.abs(b.dy)>.2f||a.action>=DASH||b.action>=DASH)continue;
                float depth=a.y-b.y;
                float offset=Math.min(1.75f,(34-Math.abs(depth))*.125f)*(depth<=0?-1:1);
                a.y=clamp(a.y+offset,top(),bottom());b.y=clamp(b.y-offset,top(),bottom());
                if(Math.abs(gap)<43){
                    float away=gap<=0?-1.05f:1.05f;
                    a.x=clamp(a.x+away,94,1186);b.x=clamp(b.x-away,94,1186);
                }
                continue;
            }
            if(Math.abs(gap)>53)continue;
            float push=Math.min(1.8f,(53-Math.abs(gap))*.14f)*(gap<0?-1:1);
            a.x=clamp(a.x+push,94,1186);b.x=clamp(b.x-push,94,1186);
        }
    }
    private void resetHero(boolean training,int slot){
        capacitor=chains=0;clearMoves();seat=slot;rush=charge=arcTicks=0;fastJab=false;practice=training;district=lead.district;phaseTwo=false;
        kills=hits=dodges=rescues=damageTaken=aid=boost=attempts=personalBest=0;evaded=false;
        linkTime=assists=rest=freeze=0;linked=quick=kickFinish=false;partner=null;
        won=lost=moving=guard=travel=false;score=clock=chain=bestChain=comboTime=parry=invincible=0;
        sync=combat()?45:0;power=training?100:sundae()?70:0;trailDelay=0;health=healthTrail=hero.hp;
        stepCooldown=action=buffer=age=duration=expiry=punchCount=fxTicks=0;
        x=322-slot*66;y=slot==0?538:slot==1?462:slot==2?608:524;
        walk=z=dx=dy=0;face=1;settling=pivot=0;
    }
    // One full meter solo summons a guest. Local teammates share the cost equally.
    boolean linkReady(){
        if(health<=0||lead.linkTime>0||lead.transition>0)return false;
        boolean charged=combat()&&sync==100;
        if(lead.activeCount()==1)return charged||power>=100;
        if(!charged&&power<50)return false;
        for(int i=0;i<lead.players;i++){
            Fight h=team[i];
            if(h!=this&&h.health>0&&(charged||h.power>=50)&&(h.action==FREE||h.action==BLOCK))return true;
        }
        return false;
    }
    private void link(){
        if(!linkReady())return;
        boolean charged=combat()&&sync==100;
        Fight ally=null;float nearest=Float.MAX_VALUE;
        for(int i=0;i<lead.players;i++){
            Fight h=team[i];
            if(h!=this&&h.health>0&&(charged||h.power>=50)&&(h.action==FREE||h.action==BLOCK)){
                float dist=(x-h.x)*(x-h.x)+(y-h.y)*(y-h.y);
                if(dist<nearest){nearest=dist;ally=h;}
            }
        }
        if(ally==null){

            ally=lead.helper;
            ally.hero=Hero.ALL[(hero.ordinal()+1+(combat()?wave%3:0))%4];
            ally.resetHero(practice,0);
            ally.x=clamp(x-face*102,90,1190);ally.y=y>525?y-55:y+55;
            ally.face=face;
            if(!charged)power-=100;
        }else if(charged)ally.power=Math.min(100,ally.power+15);
        else{power-=50;ally.power-=50;}
        if(charged)sync=0;
        teamCharge=ally.teamCharge=charged;
        lead.linkStarter=seat;lead.partner=ally;lead.linkTime=38;lead.linkSound++;lead.assists++;
        beginLink();ally.beginLink();
        int pair=(1<<hero.ordinal())|(1<<ally.hero.ordinal());
        linkKind=ally.linkKind=pair;
        lead.duo=pair;lead.duoTime=38;
        lead.say(pairName(pair),38);
        if(charged&&(pair==9||pair==12))slow=ally.slow=0;
    }
    static String pairName(int pair){
        return pair==3?"ARMOR SHOCK":pair==5?"ICE BREAK":pair==9?"VOLT VORTEX":
               pair==6?"POLAR PLASMA":pair==10?"LIGHTNING RUSH":pair==12?"BLIZZARD":"TEAM DRIVE";
    }
    private int linkFrame(){
        return teamCharge&&this==lead.partner?21+linkKind%5:16;
    }
    private void beginLink(){
        buffer=0;enter(BURST,38);linked=true;invincible=38;specialSound++;
    }
    boolean guestVisible(){return linkTime>0&&partner!=null&&partner==helper;}
    private void linkContact(){
        if(!guestVisible())return;
        helper.age=38-linkTime;
        if(helper.fxTicks>0)helper.fxTicks--;
        if(helper.age==helper.linkFrame()){
            for(int i=0;i<foes.length;i++)if(foes[i].hp>0)helper.connect(foes[i],i);
            collect(helper);
        }
    }
    private void collect(Fight h){
        score+=h.score;h.score=0;
        defeated+=h.defeated;h.defeated=0;
        bestChain=Math.max(bestChain,h.bestChain);
        freeze=Math.max(freeze,h.freeze);h.freeze=0;
        if(h.phaseTwo&&!phaseTwo){phaseTwo=true;armorCooldown=0;say("PHASE  2",50);}
    }
    Hero hero=Hero.ESSA;
    District district=District.MARKET;
    float x,y,z,walk,dx,dy,fx,fy,scroll;
    boolean travel;
    // Presentation only. Movement and combat never wait for a pose.
    int settling,pivot;
    // Plant the departing boot for the first two attack poses. This is a
    // render offset only, fully released before the earliest hit window.
    boolean plant;
    float plantX,plantY;
    float plantWeight(){
        return plant&&(action==PUNCH||action==KICK)?1-MarketMotion.ease((age-1)/3f):0;
    }
    static boolean twinRange(float forward,float depth,float reach){
        // The broad base narrows toward its outside corners.
        return forward>=-46 && forward<=reach+44 && Math.abs(depth)<=
            104-Math.max(0,forward-reach)*.36f;
    }
    int warningTicks(int original){
        if(practice)return original;
        int live=activeCount();
        return Math.max(14,original+(elite?-3:2)+(live==1&&players>1?5:0));
    }
    // Allow overlapping windups only on separated lanes, with enough
    // stagger to read the first strike. Solo and wide attacks stay exclusive.
    boolean canCommit(Enemy actor){
        int limit=activeCount()>=(elite?2:3)?2:1,used=0;
        for(Enemy q:foes)if(q!=actor&&q.hp>0&&(q.state==WINDUP||q.state==STRIKE)){
            if(++used>=limit||actor.boss||q.boss||q.duet||q.pattern==SHOCK||
               Math.abs(q.y-actor.y)<110||q.state==WINDUP&&q.age<13)return false;
        }
        return true;
    }
    boolean walkingPose(){return action==FREE && pivot==0 && (moving || settling>0);}
    float settleAmount(){return settling==0?0:(4-settling)*.25f;}
    private void strideTick(float distance, int previousFace){
        boolean wasMoving=moving;
        moving=distance>0 && action==FREE;
        if(moving){
            if(previousFace!=face && wasMoving) pivot=2;
            else if(pivot>0) pivot--;
            settling=0;
            walk=(walk+distance/MarketMotion.stride(hero))%1;
        }else{
            if(wasMoving && action==FREE && pivot==0)settling=3;
            else if(settling>0)settling--;
            pivot=0;
        }
    }
    static final int FORK=526;
    int parries,guards,defeated,bonusTicks;
    boolean cache(){return wave==1&&crateHits<2&&showCrate();}
    int crateHits,crateAge,crateSound,prize;
    private void pickup(){
        if(prize==0||travel||transition>0)return;
        prize--;
        for(int i=0;i<players;i++){
            Fight h=team[i];
            if(h.health<=0||Math.abs(h.x-crateX)>54||Math.abs(h.y-crateY)>38)continue;
            h.health=Math.min(h.hero.hp,h.health+23);h.power=Math.min(100,h.power+17);
            h.healthTrail=Math.max(h.healthTrail,h.health);
            score+=450;prize=0;say("RECOVERY   +450",44);break;
        }
    }
    float crateX,crateY;
    boolean showCrate(){return !practice&&gulf==null&&!bossWave()&&!travel&&crateAge<63;}
    private void crate(){
        if(!showCrate())return;
        if(crateHits>=2){crateAge++;return;}
        for(int i=0;i<players;i++){
            Fight h=team[i];
            float d=(crateX-h.x)*h.face;
            boolean hand=!h.tossing&&h.action==PUNCH&&(h.age==(h.fastJab?5:7)||h.age==12);
            boolean leg=h.action==KICK&&h.age==10||h.action==LEAP&&h.age==17;
            if(!(hand||leg)||h.health<=0)continue;
            if(d<0||d>(hand?135:165)||Math.abs(crateY-h.y)>48)continue;
            if(leg&&street!=null&&street.kickCargo(h))continue;
            crateSound++;crateHits+=hand?1:2;
            if(crateHits>=2){
                crateHits=2;int gain=Math.min(25,100-h.power);
                h.power+=gain;score+=gain==0?500:150;
                prize=540;
                if(wave==1&&leg){
                    score+=450;h.boost=Math.max(h.boost,150);say("SECRET   /   OVERDRIVE  +450",45);return;
                }
                say(gain==0?"+500 PTS":CHARGE_LABELS[gain],42);return;
            }
        }
    }
    String bonus="";
    private static final String[] LIFE_LABELS=labels(20," HP"), CHARGE_LABELS=labels(30," POWER");
    private static String[] labels(int max,String units){
        String[] text=new String[max+1];
        text[0]="+500 PTS";
        for(int i=1;i<=max;i++)text[i]="+"+i+units;
        return text;
    }
    String laneLabel(boolean top){
        int gain=top?Math.min(30,100-power):Math.min(20,hero.hp-health);
        return (top?CHARGE_LABELS:LIFE_LABELS)[gain];
    }
    boolean upperLane(){return y<(sundae()?595:FORK);}
    float progress(){return clamp(scroll/SEGMENT-wave,0,1);}
    private int marks(int i){
        Fight p=team[i];
        if(gulf==null)return p.personalBest*7+p.hits*2+p.kills*25+p.dodges*45+p.rescues*85;
        Gulf.Driver d=gulf.team[i];
        return d.coins*3+d.airKills*49+d.near*8+d.kills*25+d.perfect*45+d.rescues*85;
    }
    int mvp(){
        int star=0;
        for(int i=1;i<players;i++)if(marks(i)>marks(star))star=i;
        return star;
    }
    String grade(){
        if(!won)return "C";
        float mean=0;
        for(int i=0;i<players;i++){
            Fight p=team[i];Gulf.Driver d=gulf==null?null:gulf.team[i];
            mean+=(d==null?p.damageTaken:d.loss)-Math.min(24,marks(i)/13f)
                 -4*(d==null?p.dodges+p.rescues:d.perfect+d.rescues);
        }
        mean=mean/players+attempts*12;
        return mean<22?"S":mean<58?"A":mean<104?"B":"C";
    }
    private void reward(){
        int hp=health,charge=power;
        bonus=laneLabel(upperLane());
        if(upperLane()) power=Math.min(100,power+30);
        else health=Math.min(hero.hp,health+20);
        if(hp==health&&charge==power)score+=500;
        bonusTicks=78;
    }
    int armorCooldown,perfect,healthTrail,trailDelay;
    private int backupTimer,backupSlot;
    boolean clean,phaseTwo;
    boolean market(){return district==District.MARKET&&!practice;}
    static final int SEGMENT=280;
    int face,action,age,duration,health,power,score,wave,chain,bestChain,clock,freeze;
    int fxTicks,noticeTicks,transition,invincible,comboTime,parry,rest,buffer,expiry,stepCooldown;
    int damageSound,hitSound,specialSound;
    int material;
    float impactPitch(){
        float base=material==2?.76f:material==3?.88f:material==1?1.05f:sundae()?1.24f:.97f;
        return base+(chargedHit?-.09f:action==KICK?-.045f:0)+.022f*(chain%5);
    }
    boolean moving,guard,won,lost,practice,chargedHit;
    String notice="";
    private int punchCount;
    private boolean kickFinish;
    float dashX,dashY;
    private final int[] contacts=new int[5];

    void start(boolean training){
        carry=sourceSeat=dropTime=secured=0;
        finisher=null;skate=shards=flash=kickback=duo=duoTime=0;
        java.util.Arrays.fill(partnerships,0);
        java.util.Arrays.fill(bankPairs,0);
        bank=checkpoint=bankKills=bankPerfect=bankChain=0;
        relics=bankRelics=bossTicks=pairMask=callSerial=tableFx=tableLife=0;fallen=coin=tableDrop=false;
        parries=guards=defeated=bonusTicks=0;bonus="";
        breakup.reset();bossPractice=false;practice=training;scroll=0;travel=false;armorCooldown=0; won=lost=guard=moving=false;
        perfect=wave=0;transition=0;
        for(int i=0;i<players;i++){
            team[i].resetHero(training,i);team[i].phaseTwo=false;
        }
        street=market()&&marketLevel>=0?new Bazaar(this,marketLevel):null;
        gulf=district.vehicle()&&!practice?new Gulf(this):null;
        if(gulf!=null){
            for(int i=0;i<players;i++)team[i].health=100;
            return;
        }
        if(helper==null)helper=new Fight(this);
        spawn();
    }
    void retry(){
        Gulf.Save car=gulf==null?null:gulf.checkpoint;
        Gulf.Output sound=gulf==null?null:gulf.audio;
        int retries=attempts+1,kept=bankRelics;
        int[] keptPairs=bankPairs.clone();
        int w=checkpoint,total=bank,kills=bankKills,flawless=bankPerfect,chain=bankChain;
        start(false);attempts=retries;fallen=true;relics=bankRelics=kept;
        if(w>0){System.arraycopy(keptPairs,0,partnerships,0,16);bankTeam();}
        if(gulf!=null){
            gulf.audio=sound;
            if(car!=null){gulf.resume(car);wave=checkpoint=3;score=gulf.score;}
            return;
        }
        if(w==0)return;
        wave=w;scroll=w*SEGMENT;score=total;defeated=kills;perfect=flawless;bestChain=chain;
        for(int i=0;i<players;i++)team[i].restorePilot();
        spawn();
    }
    private void spawn(){
        storm=skate=shards=0;
        if(!practice&&wave>0&&(!enhanced()||sundae()&&wave%3==0||market()&&wave>=2)){
            bankTeam();bankRelics=relics;bank=score;bankKills=defeated;checkpoint=wave;bankPerfect=perfect;bankChain=bestChain;
            for(int i=0;i<players;i++)team[i].savePilot();
        }
        final boolean boss=bossWave();
        coin=!practice&&!boss;coinX=wave%2==0?965:365;coinY=wave%2==0?bottom()-12:top()+14;
        tableLife=coin&&(market()||!enhanced()&&wave%2==1)?2:0;tableX=wave%2==0?904:490;tableY=wave%2==0?552:481;
        tableDrop=false;tableFx=0;
        prize=crateHits=crateAge=0;crateX=wave==0?511:wave==1?915:733;crateY=wave==1?609:455;
        int side=x<640?1:-1;
        for(Enemy e:foes)e.spawn(0,0,0,false,0);
        for(int i=0;i<players;i++){
            Fight h=team[i];h.clearMoves();h.phaseTwo=false;h.wave=wave;
        }
        clean=true;armorCooldown=backupTimer=0;backupSlot=-1;
        if(sundae()){court.spawn(this);return;}
        int rank=district.legacyRank();
        foes[0].spawn(side==1?1060:220,536,practice?999:boss?248+rank*28:56+wave*12+rank*6,boss,45);
        foes[1].spawn(x<245?765:x>1035?520:side==1?98:1182,y>520?455:610,wave==1||wave==2?58+wave*6:0,false,78);
        foes[0].type=boss?2:0;
        foes[1].type=1;
        foes[1].age=foes[1].max==0?60:0;
        if(players>1&&!practice){
            for(Enemy e:foes)if(e.hp>0)e.hp=e.max=e.trail=e.hp*(100+44*(players-1))/100;
        }
        rest=32;
        if(market()){
            if(street!=null){
                street.setup();
                if(wave==1){
                    foes[1].state=ENTRY;foes[1].wind=38;foes[1].z=340;
                    if(street.level>=2)foes[1].role=2;
                }
            }
            // After the first grunt falls, introduce a courier at the gate or
            // replace the grunt at the bazaar. Reuse only a fully faded slot.
            backupSlot=wave==0?1:wave==2?0:-1;
            say(boss?"BREAK THE ARMOR":wave==0?"L2   /   SHORT COMBO":wave==1?"WATCH BOTH SIDES":"DEFEAT THE REINFORCEMENTS",85);
            if(boss)rest=90;
            return;
        }
        if(boss)rest=90;
        say(practice?"":boss?"BREAK THE ARMOR":"WAVE  0"+(wave+1)+"   /   "+NAMES[wave],86);
    }
    private void backup(){
        Enemy e=foes[backupSlot];
        e.spawn(x<640?1160:120,y>528?462:602,wave==0?46:64,false,35);
        e.type=backupSlot;e.trail=e.max=e.hp=e.hp*(100+44*(players-1))/100;
        if(street!=null){
            street.ambush=42;e.state=ENTRY;e.wind=32;
            e.x=wave==0?street.wellX:1020;e.y=wave==0?street.wellY:457;
            street.cue(Bazaar.CRASH,e.x);
            if(wave==2){e.hp=e.max=e.trail=e.hp+16;e.armored=true;}
        }
        backupSlot=-1;rest=Math.max(22,rest);
        say("BACKUP   /   "+district.names[e.type],50);
    }
    void say(String s,int ticks){notice=s;noticeTicks=ticks;}
    static float clamp(float x,float a,float b){return Math.max(a,Math.min(x,b));}
    int specialCost(){return combat()?50:100;}
    void press(int move){
        if(lead.won||lead.lost||action==DOWN||lead.travel||lead.transition>0)return;
        if(move==LINK&&!linkReady()){
            lead.say(lead.activeCount()==1?"R2   /   FULL POWER NEEDED":"R2   /   TWO HEROES WITH 50 POWER",52);
            return;
        }
        if(move==BURST && power<specialCost()){
            if(noticeTicks==0 && transition==0)say("BUILD POWER WITH HITS",45);
            return;
        }
        buffer=move; expiry=move==PUNCH||move==KICK?11:9;
    }
    private void enter(int move,int ticks){
        tossing=toolSwing=false;
        plant=walkingPose()&&(move==PUNCH||move==KICK);
        if(plant){plantX=x;plantY=y;}
        settling=pivot=0;quick=linked=false;action=move; age=0; duration=ticks; z=0; moving=false;
        java.util.Arrays.fill(contacts,0);blitz=air=false;finish=0;
    }
    void step(){
        if(won||lost)return;
        if(gulf!=null){
            gulf.step();
            if(gulf.checkpoint!=null)checkpoint=3;
            clock++;wave=gulf.section;score=gulf.score;bestChain=gulf.best;
            defeated=gulf.kills;hitSound=gulf.hits;won=gulf.won;lost=gulf.lost;
            for(int i=0;i<players;i++)team[i].health=gulf.team[i].hp;
            return;
        }
        if(breakup.age>0){
            // This is a presentation-only interval. Do not advance AI or hit boxes.
            if(freeze>0){freeze--;return;}
            breakup.advance();clock++;transition=Breakup.END+1-breakup.age;
            for(int i=0;i<players;i++){
                Fight h=team[i];h.clock=clock;
                if(h.fxTicks>0)h.fxTicks--;
                h.z=Math.max(0,h.z-7);
                if(h.action!=FREE&&h.action!=DOWN&&++h.age>=h.duration)h.enter(FREE,0);
                h.moving=false;
            }
            if(finisher!=null&&finisher.health>0&&breakup.age==12){
                finisher.enter(BURST,30);
                finisher.face=breakup.x>finisher.x?1:-1;
            }
            if(transition<=0)won=true;
            return;
        }
        if(bossWave()&&transition==0&&!practice)bossTicks++;
        if(freeze>0){freeze--;return;}
        if(linkTime>0)linkTime--;
        if(travel){
            clock++;
            if(players>1){
                float move=0;
                for(int i=0;i<players;i++)move=Math.max(move,team[i].dx);
                float oldScroll=scroll;
                scroll=Math.min((wave+1)*SEGMENT,scroll+move*6);
                for(int i=0;i<players;i++){
                    Fight h=team[i];h.clock=clock;
                    float oldX=h.x,oldY=h.y;
                    h.y=clamp(h.y+h.dy*3.65f*h.hero.speed,top(),bottom());
                    h.x+=clamp(378-78*i-h.x,-6,6);
                    float distance=(float)Math.hypot(h.x-oldX+(scroll-oldScroll),(h.y-oldY)*1.55f);
                    int previousFace=h.face;
                    if(distance>.01f)h.face=1;
                    h.strideTick(distance>.01f?distance:0,previousFace);
                }
                if(scroll>=(wave+1)*SEGMENT-.01f){
                    for(int i=0;i<players;i++){
                        Fight h=team[i];h.travel=false;
                        if(enhanced())h.reward();else h.health=Math.min(h.hero.hp,h.health+12);
                        h.healthTrail=h.health;
                        if(i>0)collect(h);
                    }
                    wave++;spawn();
                }
                return;
            }
            // Move with the scrolling street. The player still controls depth and direction.
            int previousFace=face;float old=x,oldY=y;
            x=clamp(x+dx*6*hero.speed,94,1186);y=clamp(y+dy*3.65f*hero.speed,top(),bottom());
            if(Math.abs(dx)>.14f)face=dx>0?1:-1;
            float pan=Math.min((wave+1)*SEGMENT-scroll,Math.min(Math.max(0,x-384),Math.max(0,dx*6*hero.speed)));
            x-=pan;scroll+=pan;
            strideTick((float)Math.hypot(x+pan-old,(y-oldY)*1.55f),previousFace);
            if(scroll>=(wave+1)*SEGMENT-.01f){
                if(enhanced())reward();else health=Math.min(hero.hp,health+12);
                travel=false;wave++;healthTrail=health;spawn();
            }
            return;
        }
        clock++;
        if(skate>0)skate--;if(shards>0)shards--;
        if(kickback>0)kickback--;if(flash>0)flash--;if(duoTime>0)duoTime--;
        if(bonusTicks>0)bonusTicks--;
        if(court.iceTime>0)court.iceTime--;
        if(backupTimer>0&&--backupTimer==0)backup();
        for(int n=0;n<players;n++){
            Fight h=team[n];h.clock=clock;
            if(h.rush>0)h.rush--;if(h.arcTicks>0)h.arcTicks--;
            if(h.health==0)fallen=true;
            if(h.boost>0)h.boost--;
            if(street!=null)street.before[n]=h.x;
            h.actorStep();
        }
        takeModule();
        if(players>1&&!practice)spreadTeam();
        if(!practice&&players>1)for(int i=0;i<players;i++){
            Fight h=team[i];
            if(h.health==0||h.action==HURT){h.aid=0;continue;}
            Fight fallen=null;
            for(int j=0;j<players;j++){
                Fight mate=team[j];
                if(mate.health==0&&Math.abs(mate.x-h.x)<98&&Math.abs(mate.y-h.y)<59){fallen=mate;break;}
            }
            if(fallen==null)h.aid=0;
            else if(++h.aid>=54){
                fallen.health=fallen.healthTrail=fallen.hero.hp/2;fallen.invincible=90;fallen.enter(FREE,0);
                h.aid=0;h.rescues++;score+=500;say("RESCUE   +500",45);
            }
        }
        if(activeCount()==0){
            boolean done=true;
            for(int i=0;i<players;i++)done&=team[i].age>=team[i].duration;
            if(done)lost=true;
        }
        linkContact();relay();
        if(street!=null)street.step();
        crate();pickup();streetProps();if(combat())tactics();
        boolean alive=false;
        for(int i=0;i<foes.length;i++){
            Enemy e=foes[i];
            if(e.max==0)continue;
            for(int n=0;n<players&&e.hp>0;n++){
                Fight h=team[n];if(h.health>0)h.connect(e,i);
            }
            updateEnemy(e,i);
            alive|=e.hp>0;
        }
        for(int n=1;n<players;n++)collect(team[n]);
        if(street!=null&&transition==0)street.rewards();
        if(sundae()&&court.reinforce(this))return;
        if(market()&&backupSlot>=0){
            if(foes[0].hp==0&&backupTimer==0){
                backupTimer=66;
                say("INCOMING   /   "+district.names[backupSlot],60);
            }
            return;
        }
        if(!alive && activeCount()>0){
            if(transition==0){
                score+=bossWave()?5000:1000;
                if(bossWave()){
                    Enemy e=foes[0];
                    float height=district.heights[2];
                    if(dropTime>0){secured=COVER;sourceSeat=finisher==null||finisher==helper?0:finisher.seat;dropTime=0;}
                    breakup.start(district,e.x,e.y-height*.52f,sundae()?height*1.22f:height*.77f,height,e);
                    if(finisher!=null)breakup.impact(finisher.fx,finisher.fy);
                    linkTime=0;court.iceTime=0;
                    for(Enemy z:foes){z.age=60;z.hp=0;}
                }
                transition=bossWave()?Breakup.END:58; say(bossWave()?"DISTRICT SECURED":"WAVE CLEAR   +1000",56);
                if(enhanced()&&clean){
                    score+=500;perfect++;power=Math.min(100,power+15);
                    say(bossWave()?"FLAWLESS BOSS   +5500":"FLAWLESS   +1500     /     POWER  +15",56);
                }
            }else if(--transition==0){
                if(bossWave()){won=true;return;}
                linkTime=0;
                for(int n=0;n<players;n++){
                    Fight h=team[n];
                    h.travel=true;h.stepCooldown=h.noticeTicks=h.fxTicks=0;h.enter(FREE,0);
                    h.buffer=h.comboTime=h.chain=h.punchCount=h.invincible=0;h.face=1;
                    if(h.health==0)h.health=h.hero.hp/3;
                }
            }
        }
    }
    private void actorStep(){
        if(trailDelay>0)trailDelay--;else healthTrail=Math.max(health,healthTrail-2);

        if(noticeTicks>0)noticeTicks--;
        if(fxTicks>0)fxTicks--;
        if(invincible>0)invincible--;
        if(stepCooldown>0)stepCooldown--;
        if(counter>0)counter--;
        if(slow>0)slow--;
        if(tapLife>0)tapLife--;
        if(combat()){
            int dir=Math.abs(dx)>.65f?(dx>0?1:-1):0;
            if(dir!=0&&prior==0&&action==FREE){
                if(tap==dir&&tapLife>0&&stepCooldown==0&&buffer==0){buffer=DASH;expiry=2;tapLife=0;}
                else{tapLife=14;tap=dir;}
            }
            prior=dir;
            if(buffer==PUNCH&&action==DASH&&age<13){
                fastJab=rush>0&&hero==Hero.SULAIMAN;enter(PUNCH,fastJab?16:20);blitz=true;buffer=0;invincible=10;
            }else if(buffer==PUNCH&&action==LEAP&&age<=16){
                air=true;buffer=0;
            }
        }
        if(focusTime>0)focusTime--;
        if(parry>0)parry--;
        if(rest>0)rest--;
        if(armorCooldown>0)armorCooldown--;
        if(comboTime>0 && --comboTime==0){chain=punchCount=combo=0;}
        // A joining partner may be later in seat order. Both start on the same global tick.
        if(linked&&lead.linkTime==38)return;
        if(action!=FREE && ++age>=duration){
            if(action==DOWN){age=duration;return;}
            if(quick&&action==PUNCH&&punchCount>=2&&buffer==0){buffer=KICK;expiry=1;}
            enter(FREE,0);
        }
        if(!practice&&!quick&&((action==PUNCH&&age>=14)||(action==KICK&&age>=19))){
            boolean dodge=buffer==DASH&&stepCooldown==0;
            boolean follow=(buffer==PUNCH||buffer==KICK)&&comboTime>0&&fxTicks>0&&
                age>=duration-(action==PUNCH?5:6);
            if(!follow&&comboTime>0&&(buffer==PUNCH||buffer==KICK)&&age>=duration-4)follow=true;
            if(dodge||follow)enter(FREE,0);
        }
        if(action==BLOCK && !guard)enter(FREE,0);
        int previousFace=face;
        if(action==FREE||action==BLOCK){
            if(Math.abs(dx)>.14f) face=dx>0?1:-1;
            // Releasing a direction is not a request to turn. Keep immediate
            // targeting on a neutral attack or when raising the guard.
            else if(action==FREE && (guard || buffer==PUNCH || buffer==KICK ||
                    buffer==QUICK || buffer==LINK || buffer==BURST || buffer==LEAP)) faceNearest();
            if(buffer!=0 && (buffer!=DASH||stepCooldown==0))beginAction();
            else if(guard && action!=BLOCK){enter(BLOCK,36000);parry=8;}
        }
        if(buffer!=0 && --expiry<=0)buffer=0;
        advanceHero(previousFace);
    }
    private void faceNearest(){
        float distance=Float.MAX_VALUE;
        for(Enemy e:foes)if(e.hp>0){
            float cost=Math.abs(e.x-x)+Math.abs(e.y-y)*2;
            if(e==focus&&focusTime>0&&Math.abs(e.y-y)<66&&Math.abs(e.x-x)<190)cost-=64;
            if(e.state==WINDUP&&cost<220)cost-=18;
            if(e.state==ENTRY||e.state==HELD||e.state==THROWN)continue;
            if(cost<distance){face=e.x>=x?1:-1;distance=cost;}
        }
        if(lead.street!=null&&!guard&&distance>155){
            float best=166;
            for(Bazaar.Part obj:lead.street.things)
                if(obj.hp>0&&!obj.portable()&&obj.id!=Bazaar.GRATE&&Math.abs(lead.street.ground(obj,x)-y)<53&&Math.abs(obj.x-x)<best){
                    face=obj.x>x?1:-1;best=Math.abs(obj.x-x);
                }
            if(best<166)return;
        }
        if(lead.tableLife>0&&distance>170&&Math.abs(lead.tableX-x)<170&&Math.abs(lead.tableY-y)<50)
            face=lead.tableX>x?1:-1;
        if(lead.showCrate()&&lead.crateHits<2&&distance>140&&Math.abs(lead.crateX-x)<136&&Math.abs(lead.crateY-y)<42)
            face=lead.crateX>x?1:-1;
    }
    private void beginAction(){
        int next=buffer; buffer=0;
        if(next==PUNCH&&lead.street!=null&&lead.street.throwNow(this)){
            enter(PUNCH,17);tossing=true;parry=0;return;
        }
        parry=0;
        boolean manual=!practice&&(next==PUNCH||next==KICK);
        combo=manual&&comboTime>0?(combo%100)*10+next:manual?next:0;
        switch(next){
            case LINK:link();break;
            case QUICK:fastJab=false;punchCount=0;enter(PUNCH,18);quick=true;break;
            case PUNCH:
                enter(PUNCH,20);
                if(counter>0){finish=4;counter=0;invincible=14;}
                else if(combo==111||combo==121){finish=dy<-.45f?3:dy>.45f?2:combo==121?3:comboTime<=51?5:1;combo=0;}
                break;
            case KICK:kickFinish=punchCount>=2;enter(KICK,27);
                if(combo==112){finish=dy<-.45f?3:2;combo=0;}break;
            case LEAP:enter(LEAP,34);break;
            case DASH:
                evaded=false;enter(DASH,15); stepCooldown=32; invincible=12;
                dashX=dx;dashY=dy;
                if(Math.abs(dx)+Math.abs(dy)<.25f){dashX=0;dashY=y<520?1:-1;}
                break;
            case BURST:
                if(power>=specialCost()){enter(BURST,30);power-=specialCost();invincible=29;specialSound++;call(hero.ordinal());say(hero.special,34);
                    if(combat()&&hero==Hero.ADAM){dischargePower=capacitor;capacitor=0;}
                    if(!practice&&hero==Hero.ESSA)for(Enemy e:foes){
                        if(e.hp>0&&!e.boss&&e.state<ENTRY&&Math.abs(e.y-y)<54&&(e.x-x)*face>=0&&(e.x-x)*face<=157){
                            e.state=HELD;e.age=e.ice=e.victims=e.loft=0;e.thrower=this;grab=e;break;
                        }
                    }}
                break;
        }
    }
    private void advanceHero(int previousFace){
        float vx=0,vy=0;
        if(action==FREE){
            vx=dx*5.9f*hero.speed;vy=dy*3.65f*hero.speed;
        }else if(action==DASH){
            float speed=13f*(1-age/20f);
            vx=dashX*speed;vy=dashY*speed*.72f;
        }else if(action==LEAP){
            z=(float)Math.sin(Math.PI*age/34)*97; vx=dx*4.5f;vy=dy*2;
        }else if(action==BURST&&!linked&&hero==Hero.SULAIMAN){
            if(age<12)vx=face*12f;
            if(combat()&&age<24){
                z=65*(float)Math.sin(Math.PI*age/24);
                if(age>=6){
                    Enemy seek=null;float best=475;
                    for(int i=0;i<foes.length;i++){
                        Enemy v=foes[i];float d=Math.abs(v.x-x)+Math.abs(v.y-y);
                        if(v.hp>0&&v.state<ENTRY&&contacts[i]==0&&d<best){best=d;seek=v;}
                    }
                    if(seek!=null){
                        face=seek.x>x?1:-1;vx=clamp(seek.x-x-face*98,-22,22);vy=clamp(seek.y-y,-10,10);
                    }
                }
            }
        }else if(combat()&&action==BURST&&!linked&&hero==Hero.ADAM){
            if(age<10&&dischargePower==0)vx=face*13;
            z=age<12?58*(float)Math.sin(Math.PI*age/12):0;
        }else if(blitz&&age<7){
            vx=face*11;
        }else if((action==PUNCH||action==KICK||action==BURST)&&age<6){
            vx=face*(action==BURST?8:2.7f);
        }
        // Only close a small depth gap at startup. Directional input always wins.
        if(!practice&&(action==PUNCH||action==KICK)&&age<6&&Math.abs(dy)<.12f){
            float closest=Float.MAX_VALUE;
            for(Enemy e:foes)if(e.hp>0&&e.state<ENTRY){
                float gap=(e.x-x)*face,depth=e.y-y;
                boolean twin=sundae()&&e.boss;
                if(gap<0||gap>(action==KICK?187:152)+(twin?44:0)||Math.abs(depth)>(twin?112:65))continue;
                float distance=gap+Math.abs(depth)*1.4f-(focus==e&&focusTime>0?50:0);
                if(distance<closest){closest=distance;vy=clamp(depth,-2.6f,2.6f);}
            }
        }
        if(lead.court.iceTime>0&&Math.abs(lead.court.iceX-x)<110&&Math.abs(lead.court.iceY-y)<43&&z==0)slow=12;
        if(slow>0&&action==FREE){vx*=.62f;vy*=.62f;}
        if(action==BURST&&!linked&&age==12&&combat()){
            if(hero==Hero.SHAIKHA){lead.skate=144;lead.frostX=x+face*110;lead.frostY=y;}
            if(hero==Hero.ADAM&&dischargePower>0)lead.flash=16;
        }
        float oldX=x,oldY=y;
        x=clamp(x+vx,94,1186);y=clamp(y+vy,top(),bottom());
        if(action!=DASH && action!=LEAP){
            for(Enemy e:foes)if(e.hp>0&&e.state<ENTRY&&Math.abs(y-e.y)<43&&Math.abs(x-e.x)<88)
                x=clamp(e.x+(oldX<e.x?-88:88),94,1186);
        }
        strideTick(action==FREE?(float)Math.hypot(x-oldX,(y-oldY)*1.55f):0,previousFace);
    }
    private void connect(Enemy e,int index){
        if(tossing||toolSwing&&age==(fastJab?5:7))return;
        if(e.state==THROWN&&e.thrower!=null&&e.thrower!=this&&lead.players>1&&
                (action==PUNCH&&(age==7||age==12)||action==KICK&&age==10||action==LEAP&&age==17)
                &&Math.abs(x-e.x)<168&&Math.abs(y-e.y)<62){
            Fight sender=e.thrower;
            sender.grab=null;e.thrower=null;
            thrownHit(e,106,face);hits++;score+=350;
            lead.teamPlay((1<<seat)|(1<<sender.seat),350);lead.say("TEAM SLAM    +350",48);
            sender.power=Math.min(100,sender.power+18);power=Math.min(100,power+18);
            return;
        }
        if(e.state>=ENTRY||grab!=null&&action==BURST&&!linked)return;
        int window=0,damage=0,reach=0;
        int first=fastJab?5:7;
        if(action==PUNCH&&(age==first||age==12)){
            window=age==first?1:2; damage=window==1?6:8;reach=135;
        }else if(action==KICK&&age==10){window=1;damage=kickFinish?34:18;reach=170;}
        else if(action==LEAP&&age==17){window=1;damage=21;reach=165;}
        else if(action==BURST&&linked&&age==linkFrame()){window=1;damage=48;reach=390;}
        else if(action==BURST&&!linked&&combat()&&hero==Hero.SULAIMAN){
            if(age>=6&&age<=21&&(age-6)%5==0){window=1<<((age-6)/5);damage=age==21?22:12;reach=hero.reach;}
        }else if(action==BURST&&!linked&&age==12){window=1;damage=hero.burstDamage;reach=hero.reach;}
        if(window==0||(contacts[index]&window)!=0)return;
        if(linked&&teamCharge){
            damage=(TEAM_HIT[linkKind]+(this==lead.partner?0:1))/2;
            reach=TEAM_REACH[linkKind];
        }
        if(blitz||finish==4){damage+=12;reach=183;}
        if(air)damage+=13;
        if((age==12||action==KICK)&&finish>=1&&finish<=3)damage+=18;
        if(finish==5&&age==12){damage+=28;reach+=33;}
        boolean nova=action==BURST&&!linked&&hero==Hero.ADAM&&dischargePower>0;
        if(nova){damage+=dischargePower*9;reach+=dischargePower*45;}
        if(combat()&&e.boss&&Sundae.phase(e)==3&&!e.armored)damage+=damage/3;
        float forward=(e.x-x)*face;
        boolean twin=sundae()&&e.boss;
        if(twin&&action!=BURST){
            if(!twinRange(forward,e.y-y,reach))return;
        }else if((forward<0&&action!=BURST)||Math.abs(forward)>reach+(twin?44:0)||
                 Math.abs(e.y-y)>(linked||nova?180:action==BURST?hero.depth:51))return;
        if(action==BURST&&!linked&&hero==Hero.SULAIMAN&&forward<0)return;
        contacts[index]|=window;
        if(screened(e))return;
        // Gold windups withstand normal attacks, but a charged hit breaks the guard.
        if(!practice&&hero==Hero.ESSA&&!linked&&(action==KICK||action==BURST||finish>0)){
            if(e.armored||e.boss)damage=Math.round(damage*1.24f);
            e.broken=120;e.armored=false;
        }
        if(e.broken>0)e.armored=false;
        if(e.armored && (e.state==WINDUP||(e.state==STRIKE&&e.age<8)) && action!=BURST&&finish!=4){
            if(e.pattern!=SHOCK)say("ARMORED   /   EVADE OR PARRY",38);
            return;
        }
        focus=e;focusTime=34;
        if(e.ice>0&&action!=BURST&&combat()){
            damage+=24;lead.say("SHATTER",32);lead.shards=20;lead.shardX=e.x;lead.shardY=e.y-72;
            for(Enemy v:foes)if(v!=e&&v.hp>0&&!v.boss&&v.state<ENTRY&&Math.abs(v.x-e.x)<168&&Math.abs(v.y-e.y)<84)
                thrownHit(v,14,v.x>e.x?1:-1);
        }
        if(e.loft>0&&e.launcher!=null&&e.launcher!=this&&action==LEAP){
            damage+=38;score+=300;lead.teamPlay(1<<seat|1<<e.launcher.seat,300);lead.say("SKY RELAY   +300",42);
            e.loft=0;e.z=0;
        }
        if(e.boss&&e.exposed>0){
            damage+=Math.max(4,damage/3);e.exposed=0;lead.say("CORE HIT",24);
        }
        if(action==PUNCH)punchCount++;else punchCount=0;
        material=e.type;chargedHit=action==BURST;
        hits++;if(boost>0)damage+=6;
        boolean heavy=damage>=21;
        if(kickFinish&&action==KICK)say("COMBO FINISH",44);
        e.hp=Math.max(0,e.hp-damage);e.trailDelay=14;score+=damage*10;
        if(combat()&&!sundae()&&e.boss&&e.hp>0&&e.hp*3<=e.max*2&&!lead.phaseTwo){
            phaseTwo=true;armorCooldown=0;
            say("PHASE  2   /   JUMP THE SHOCKWAVE",70);
        }
        if(e.boss&&!sundae()&&e.hp>0&&e.hp*3<=e.max&&!e.disarmed){
            e.disarmed=true;e.exposed=52;lead.say("CANNON DOWN   /   RUSH",45);
            lead.offer(e);
        }
        if(e.boss&&e.hp==0)lead.finisher=this;
        lead.kickback=Math.max(lead.kickback,heavy?7:2);
        if(linked&&this!=lead.helper&&lead.players>1&&lead.partner!=lead.helper)
            lead.teamPlay(1<<seat|1<<(this==lead.partner?lead.linkStarter:lead.partner.seat),damage);
        comboTime=75;chain++;bestChain=Math.max(bestChain,chain);personalBest=Math.max(personalBest,chain);
        if(practice)power=100;
        else if(action!=BURST){
            power=Math.min(100,power+9);
            if(combat())sync=Math.min(100,sync+(heavy?7:4));
        }
        // Keep the flash at glove or foot height, even when the opponent is in another lane.
        float extension=action==PUNCH?78:action==BURST?192:115;
        fx=x+Math.signum(e.x-x)*Math.min(Math.abs(e.x-x)*.78f,extension);
        fy=y-z-(action==PUNCH?162:action==LEAP?79:99)*hero.scale;fxTicks=11;
        freeze=heavy?3:2;hitSound++;
        e.state=e.hp==0?FALL:RECOIL;e.age=0;
        e.armored=false;
        e.ice=chargedHit&&hero==Hero.SHAIKHA&&e.hp>0&&(!e.boss||e.thaw==0)?54:0;
        e.velocity=(e.x>x?1:-1)*(heavy?13:action==PUNCH?1:4);
        if(combat()){
            if(linked&&(linkKind==5||linkKind==6)&&e.hp>0)e.ice=62;
            if(linked&&(linkKind==3||linkKind==12)||finish==3&&(age==12||action==KICK)){
                e.z=64;if(!e.boss&&e.hp>0){e.loft=32;e.launcher=this;e.velocity=face*3;}
            }
            if(linked&&(linkKind==9||linkKind==10)||finish==2)e.velocity=face*25;
            if(finish!=0&&(age==12||action==KICK)){chains++;lead.say(finish==5?"DELAYED SMASH":finish==4?"COUNTER":finish==3?"LAUNCH":finish==2?"SWEEP":"POWER FINISH",38);}
        }
        if(!practice)onContact(e,heavy||action==KICK);
        if(twin&&!e.split&&e.hp>0&&e.hp*2<=e.max){
            e.split=true;e.duet=false;lead.court.iceTime=0;e.casts=0;
            if(lead.bossPractice)lead.say("FROST HEAD DISABLED",55);
            else lead.offer(e);
        }
        if(e.ice>0)e.velocity=0;
        e.wait=e.boss?12:22;
        if(e.hp==0&&!practice){score+=250;defeated++;kills++;}
        if(e.hp==0){
            comboTime=Math.min(comboTime,55);
            if(!practice)freeze=e.boss?5:3;
        }
    }
    void thrownHit(Enemy e,int amount,int dir){
        e.hp=Math.max(0,e.hp-amount);e.state=e.hp==0?FALL:RECOIL;
        e.age=e.ice=e.loft=0;e.z=0;e.velocity=dir*11;if(e.boss&&e.hp==0)lead.finisher=this;e.wait=25;e.trailDelay=14;
        material=e.type;hitSound++;fx=e.x;fy=e.y-90;fxTicks=11;chargedHit=true;freeze=4;
        score+=amount*10;chain++;comboTime=65;bestChain=Math.max(chain,bestChain);
        if(e.hp==0){defeated++;kills++;score+=250;}
    }
    private void throwStep(Enemy e){
        Fight h=e.thrower;
        if(e.state==HELD){
            e.x=h.x+h.face*70;e.y=h.y;e.z=Math.min(139,h.age*12);
            if(h.age>=13){e.state=THROWN;e.age=0;e.face=h.face;}
            return;
        }
        e.x+=e.face*13.6f;
        if(tableLife>0&&Math.abs(e.x-tableX)<78&&Math.abs(e.y-tableY)<54){breakTable();crateSound++;}
        if(showCrate()&&crateHits<2&&Math.abs(e.x-crateX)<82&&Math.abs(e.y-crateY)<52){
            crateHits=2;crateSound++;score+=650;prize=540;say("HIDDEN CACHE   +650",43);
        }
        float t=++e.age/29f;
        e.z=139*(1-t)+55*(float)Math.sin(Math.PI*t);
        for(int i=0;i<foes.length;i++){
            Enemy v=foes[i];
            if(v==e||v.hp<=0||v.state>=ENTRY||(e.victims&(1<<i))!=0)continue;
            if(Math.abs(v.x-e.x)<102&&Math.abs(v.y-e.y)<61){
                e.victims|=1<<i;h.thrownHit(v,45,e.face);
            }
        }
        if(t>=1||e.x<82||e.x>1198){
            e.x=clamp(e.x,82,1198);h.thrownHit(e,74,e.face);h.grab=null;e.thrower=null;
        }
    }
    private void updateEnemy(Enemy e,int slot){
        if(e.trailDelay>0)e.trailDelay--;else e.trail=Math.max(e.hp,e.trail-3);
        if(e.state==ENTRY){
            float t=++e.age/(float)e.wind;
            e.z=e.boss||street!=null&&wave==1?385*(1-t*t):138*(float)Math.sin(Math.PI*t);
            if(e.age>=e.wind){e.state=READY;e.age=0;e.z=0;e.wait=22;}
            return;
        }
        if(e.state==HELD||e.state==THROWN){throwStep(e);return;}
        if(e.loft>0&&e.hp>0){
            e.loft--;e.z=4*e.loft*(40-e.loft)/15f;
        }else if(e.z>0)e.z=Math.max(0,e.z-5);
        if(skate>0&&!e.boss&&Math.abs(e.x-frostX)<158&&Math.abs(e.y-frostY)<55&&e.state==READY)
            e.chill=Math.max(e.chill,4);
        if(e.exposed>0)e.exposed--;
        if(e.broken>0){e.broken--;e.armored=false;}
        if(e.thaw>0)e.thaw--;
        if(e.chill>0&&--e.chill==0)e.cold=0;
        if(e.ice>0){e.ice--;return;}
        if(e.chill>0&&e.cold==0&&skate>0&&e.state==READY&&clock%3==0)return;
        if(e.cold>0&&e.state==READY&&clock%(e.cold>=2?2:4)==0)return;
        e.age++;e.moving=false;
        if(e.wait>0)e.wait--;
        if(e.state==FALL||e.state==RECOIL){
            e.x=clamp(e.x+e.velocity,82,1198);e.velocity*=.84f;shove(e);
            if(e.hp==0){
                if(practice && e.age>52){e.spawn(850,535,999,false,60);power=100;}
                return;
            }
            if(e.loft==0&&e.age>=(e.boss?10:15)){e.state=READY;e.age=0;}
            return;
        }
        if(activeCount()==0)return;
        if(e.state==WINDUP){
            if(e.age>=e.wind){e.state=STRIKE;e.age=0;}
            return;
        }
        if(e.state==STRIKE){
            if(e.pattern==RUSH&&e.age<=8)e.x=e.launch+(e.end-e.launch)*e.age/8;
            if(!sundae()&&e.armored&&e.pattern!=SHOCK&&e.age<=7)e.x=clamp(e.x+e.face*4,82,1198);
            if(e.age==8){
                if(sundae()&&(e.pattern==FROST||e.duet)&&Sundae.phase(e)>=2){
                    court.iceTime=150;court.iceX=nearest(e).x;court.iceY=e.y;
                }
                for(int n=0;n<players;n++){
                    Fight h=team[n];
                    if(h.health>0)h.enemyContact(e);
                    if(e.state==RECOIL)break;
                }
            }
            if(e.age>=23){
                e.armored=false;e.state=READY;e.age=0;
                if(e.boss)e.exposed=e.pattern==SHOCK?50:27;
                e.wait=(e.pattern==SHOCK?54:e.pattern==RUSH?68:e.boss?29:48)+(elite?-4:3);
                rest=elite?9:players==1?14:11;
            }
            return;
        }
        Fight target=nearest(e);
        if(e.role==3&&!e.flanked&&foes[1].hp>0){
            float delta=e.x-target.x;
            if(e.weld==0&&Math.abs(delta)<238&&Math.abs(delta)>112&&target.x>210&&target.x<1070)
                e.weld=delta>0?-1:1;
            if(e.weld!=0&&delta*e.weld<102){
                if(e.wait==0)e.wait=1;
                float side=target.y>(top()+bottom())*.5f?top():bottom();
                e.y+=clamp(side-e.y,-3,3);e.x=clamp(e.x+e.weld*4.1f,55,1225);
                if(++e.flankTime>=82)e.flanked=true;
                e.moving=true;e.walk=(e.walk+.025f)%1;return;
            }
            if(e.weld!=0||Math.abs(delta)<=102)e.flanked=true;
        }
        if(sundae()){court.aim(this,e,slot,target);return;}
        float x=target.x,y=target.y;
        float d=x-e.x;e.face=d>=0?1:-1;
        float distance=e.boss?129:108;
        float goal=x-e.face*distance, lane=y;
        Enemy other=foes[1-slot];
        boolean waiting=other.hp>0 && (other.x-x)*(e.x-x)>0 && (Math.abs(other.x-x)<Math.abs(d)||
                (Math.abs(other.x-x)==Math.abs(d)&&slot==1));
        if(waiting){
            goal-=e.face*155;lane+=y>525?-80:80;
            if(players>1){
                for(int n=0;n<players;n++){
                    Fight wing=team[n];
                    if(wing==target||wing.health<=0||Math.abs(wing.y-y)<58)continue;
                    goal=wing.x-e.face*146;lane=wing.y;break;
                }
            }
        }else if(!e.boss&&!canCommit(e)){
            goal-=e.face*48;lane+=y>530?-67:67;
        }
        float speed=practice?3:e.boss&&e.hp<125?3.5f:2.05f+wave*.32f;
        if(market()&&e.type==1)speed=3.65f;
        if(street!=null){speed*=.89f+.11f*street.level;if(street.drops[e==foes[0]?0:1]==2)speed*=.74f;}
        if(!practice){
            if(district==District.TRANSIT)speed*=1.42f;
            if(district==District.RELAY)speed*=e.boss?1.27f:1.14f;
            if(district==District.HARBOR)speed*=.92f;
            if(district==District.PALACE)speed*=1.26f;
        }
        float oldX=e.x,oldY=e.y;
        float mx=clamp(goal-e.x,-speed,speed),my=clamp(lane-e.y,-speed*.78f,speed*.78f);
        e.x=clamp(e.x+mx,52,1228);e.y=clamp(e.y+my,426,635);
        float step=(float)Math.hypot(e.x-oldX,(e.y-oldY)*1.55f);
        e.moving=step>.3f;
        if(e.moving)e.walk=(e.walk+step/(e.boss?188:e.type==1?145:163))%1;
        if(practice||waiting||e.wait>0||rest>0||!canCommit(e))return;
        e.pattern=NORMAL;
        float gap=Math.abs(e.x-x),depth=Math.abs(e.y-y);
        if(e.boss&&e.disarmed&&armorCooldown==0&&depth<49&&gap<350){
            e.pattern=RUSH;e.launch=e.x;e.end=clamp(x+e.face*86,82,1198);
            e.state=WINDUP;e.age=0;e.wind=27;e.moving=false;armorCooldown=88;
        }else if(market()&&e.type==1&&depth<32&&gap>176&&gap<=346){
            // Lock the lane and endpoint before the tell, even if the player evades.
            e.pattern=RUSH;e.launch=e.x;e.end=x-e.face*100;
            e.state=WINDUP;e.age=0;e.wind=32;e.moving=false;
        }else if(!e.disarmed&&phaseTwo&&e.boss&&armorCooldown==0&&gap<=SHOCK_RANGE&&depth<SHOCK_DEPTH){
            e.pattern=SHOCK;e.armored=true;e.state=WINDUP;e.age=0;e.wind=e.hp*3<=e.max?33:43;e.moving=false;
            armorCooldown=e.hp*3<=e.max?112:153;
        }else if(!e.disarmed&&e.boss && armorCooldown==0 && Math.abs(e.x-x)<208 && Math.abs(e.y-y)<62){
            e.armored=true;e.state=WINDUP;e.age=0;e.wind=33;e.moving=false;
            armorCooldown=142;
        }else if(Math.abs(e.x-x)<=distance+6&&Math.abs(e.y-y)<38){
            e.armored=false;
            e.state=WINDUP;e.age=0;e.wind=e.boss&&e.hp<125?14:22;e.moving=false;
        }
        if(e.state==WINDUP)e.wind=warningTicks(e.wind)+(street==null?0:street.level==0?10:street.level==1?2:street.level==2?0:-1);
    }
    private void enemyContact(Enemy e){
        if(z>32)return;
        float along=(x-e.x)*e.face,depth=Math.abs(y-e.y);
        if(e.pattern==SHOCK){
            float u=along/SHOCK_RANGE,v=depth/SHOCK_DEPTH;
            if(u*u+v*v>1)return;
        }else if(e.pattern==RUSH){
            if(depth>RUSH_DEPTH||along>140||along<(e.launch-e.end)*e.face)return;
        }else if(sundae()&&e.boss&&(e.pattern==FROST||e.duet)){
            if(along<=0||along>e.reach()||!e.frostLane(along,depth))return;
        }else if(depth>e.depth()||along>e.reach()||along<=0)return;
        if(invincible>0){
            if(!practice&&action==DASH&&age<=9&&!evaded){
                evaded=true;dodges++;boost=135;score+=250;power=Math.min(100,power+30);
                lead.say("PERFECT DODGE   +250",45);
            }
            return;
        }
        if(action!=BLOCK&&lead.players>1&&e.pattern!=SHOCK){
            for(int n=0;n<lead.players;n++){
                Fight h=team[n];
                if(h==this||h.action!=BLOCK||h.health==0||h.face!=(h.x<e.x?1:-1)
                        ||Math.abs(x-h.x)>133||Math.abs(y-h.y)>54||(h.x-e.x)*(h.x-x)>0)continue;
                h.score+=140;h.sync=Math.min(100,h.sync+15);lead.teamPlay(1<<seat|1<<n,140);
                e.wait=30;e.age=0;e.state=RECOIL;e.armored=false;lead.say("COVER   +140",35);
                if(h.hero==Hero.ADAM)h.capacitor=Math.min(3,h.capacitor+1);
                return;
            }
        }
        if(lead.street!=null&&action==BLOCK&&lead.street.deflect(this,e))return;
        if(action==BLOCK&&face==(e.pattern==RUSH?-e.face:x<e.x?1:-1)){
            if(hero==Hero.ADAM&&combat())capacitor=Math.min(3,capacitor+1);
            if(parry>0){
                if(combat())sync=Math.min(100,sync+12);
                power=Math.min(100,power+35);e.wait=48;e.state=RECOIL;e.age=0;e.armored=false;
                if(e.boss)e.exposed=32;counter=26;say("PERFECT GUARD   /   COUNTER",50);parries++;
            }else{say("GUARD",25);guards++;}
            freeze=3;return;
        }
        int loss=e.boss?19:district==District.HARBOR?14:10;
        if(e.pattern==CHILL||e.pattern==FROST||e.duet)slow=66;
        if(sundae()&&!e.boss)loss=e.type==Sundae.CHERRY?9:e.type==Sundae.PALM?14:12;
        if(combat())sync=Math.min(100,sync+6);
        if(lead.elite&&!practice)loss+=4;
        if(lead.street!=null)loss=Math.max(3,loss+(lead.street.level-1)*2-(e.disarmed?2:0));
        damageTaken+=Math.min(health,loss);lead.clean=false;trailDelay=17;health=Math.max(0,health-loss);if(health==0)lead.fallen=true;chain=punchCount=buffer=combo=0;
        invincible=39;damageSound++;freeze=4;
        x=clamp(x+(e.pattern==SHOCK?(x<e.x?-1:1):e.face)*27,94,1186);
        enter(health==0?DOWN:HURT,health==0?85:17);
    }
}
