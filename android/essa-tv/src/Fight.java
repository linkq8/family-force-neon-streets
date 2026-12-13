package com.familyforce.essa.tv;

/** Pure 60 Hz lane simulation. Coordinates are feet in the 1280 x 720 arena. */
final class Fight {
    static final int FREE=0, PUNCH=1, KICK=2, LEAP=3, DASH=4, BURST=5, BLOCK=6, HURT=7, DOWN=8;
    static final int QUICK=9, LINK=10;
    static final int READY=0, WINDUP=1, STRIKE=2, RECOIL=3, FALL=4;
    static final int NORMAL=0, RUSH=1, SHOCK=2;
    // Show the jump prompt when a leap started on this tick clears contact at age 8.
    static final int JUMP_CUE=19;
    static final int RUSH_DEPTH=43, SHOCK_RANGE=238, SHOCK_DEPTH=96;
    static final String[] MARKET_NAMES={"LANTERN GATE","CROSSROADS","NIGHT BAZAAR","MARKET ENFORCER"};
    static final int MAX_HP=120;
    static final String[] NAMES={"APPROACH","PINCER","PRESSURE","BOSS"};
    static final class Enemy {
        float x,y,walk,velocity,launch,end;
        int pattern,trail,trailDelay;
        int ice,hp,max,face,state,age,wait,wind;
        boolean boss,moving,armored;
        int type;
        void spawn(float px,float py,int health,boolean big,int delay){
            x=px; y=py; hp=max=trail=health;trailDelay=pattern=0;launch=end=px; boss=big; wait=delay;
            ice=0; state=READY; age=0; armored=false; velocity=walk=0; moving=false; face=px>640?-1:1;
        }
        boolean visible(){return max>0 && (hp>0 || age<56);}
    }
    final Enemy[] foes;
    final Fight[] team;
    final Fight lead;
    int players=1, linkTime, linkSound, assists;
    Fight helper, partner;
    boolean quick, linked;
    Fight(){
        foes=new Enemy[]{new Enemy(),new Enemy()};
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
    private void resetHero(boolean training,int slot){
        practice=training;district=lead.district;phaseTwo=false;
        linkTime=assists=rest=freeze=0;linked=quick=kickFinish=false;partner=null;
        won=lost=moving=guard=travel=false;score=clock=chain=bestChain=comboTime=parry=invincible=0;
        power=training?100:0;trailDelay=0;health=healthTrail=hero.hp;
        stepCooldown=action=buffer=age=duration=expiry=punchCount=fxTicks=0;
        x=322-slot*66;y=slot==0?538:slot==1?462:slot==2?608:524;
        walk=z=dx=dy=0;face=1;
    }
    // One full meter solo summons a guest. Local teammates share the cost equally.
    boolean linkReady(){
        if(health<=0||lead.linkTime>0||lead.transition>0)return false;
        if(lead.activeCount()==1)return power>=100;
        if(power<50)return false;
        for(int i=0;i<lead.players;i++){
            Fight h=team[i];
            if(h!=this&&h.health>0&&h.power>=50&&(h.action==FREE||h.action==BLOCK))return true;
        }
        return false;
    }
    private void link(){
        if(!linkReady())return;
        Fight ally=null;
        for(int i=0;i<lead.players;i++){
            Fight h=team[i];
            if(h!=this&&h.health>0&&h.power>=50&&(h.action==FREE||h.action==BLOCK)){ally=h;break;}
        }
        if(ally==null){

            ally=lead.helper;
            ally.hero=Hero.ALL[(hero.ordinal()+1)%4];
            ally.resetHero(practice,0);
            ally.x=clamp(x-face*102,90,1190);ally.y=y>525?y-55:y+55;
            ally.face=face;
            power-=100;
        }else{power-=50;ally.power-=50;}
        lead.partner=ally;lead.linkTime=38;lead.linkSound++;lead.assists++;
        beginLink();ally.beginLink();
        lead.say("FAMILY FORCE",38);
    }
    private void beginLink(){
        buffer=0;enter(BURST,38);linked=true;invincible=38;specialSound++;
    }
    boolean guestVisible(){return linkTime>0&&partner!=null&&partner==helper;}
    private void linkContact(){
        if(!guestVisible())return;
        helper.age=38-linkTime;
        if(helper.fxTicks>0)helper.fxTicks--;
        if(helper.age==16){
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
    static final int FORK=526;
    int parries,guards,defeated,bonusTicks;
    int crateHits,crateAge,crateSound;
    float crateX,crateY;
    boolean showCrate(){return market()&&wave<3&&!travel&&crateAge<63;}
    private void crate(){
        if(!showCrate())return;
        if(crateHits>=2){crateAge++;return;}
        for(int i=0;i<players;i++){
            Fight h=team[i];
            float d=(crateX-h.x)*h.face;
            boolean hand=h.action==PUNCH&&(h.age==7||h.age==12);
            boolean leg=h.action==KICK&&h.age==10||h.action==LEAP&&h.age==17;
            if(!(hand||leg)||h.health<=0)continue;
            if(d<0||d>(hand?135:165)||Math.abs(crateY-h.y)>48)continue;
            crateSound++;crateHits+=hand?1:2;
            if(crateHits>=2){
                crateHits=2;int gain=Math.min(25,100-h.power);
                h.power+=gain;score+=gain==0?500:150;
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
    boolean upperLane(){return y<FORK;}
    float progress(){return clamp(scroll/SEGMENT-wave,0,1);}
    String grade(){
        if(!won)return "—";
        if(perfect>=3&&bestChain>=6)return "S";
        if(perfect>=2||bestChain>=10)return "A";
        return perfect>0||bestChain>=6?"B":"C";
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
    private static final int SEGMENT=280;
    int face,action,age,duration,health,power,score,wave,chain,bestChain,clock,freeze;
    int fxTicks,noticeTicks,transition,invincible,comboTime,parry,rest,buffer,expiry,stepCooldown;
    int damageSound,hitSound,specialSound;
    boolean moving,guard,won,lost,practice,chargedHit;
    String notice="";
    private int punchCount;
    private boolean kickFinish;
    float dashX,dashY;
    private final int[] contacts=new int[2];

    void start(boolean training){
        parries=guards=defeated=bonusTicks=0;bonus="";
        practice=training;scroll=0;travel=false;armorCooldown=0; won=lost=guard=moving=false;
        perfect=wave=0;transition=0;
        for(int i=0;i<players;i++){
            team[i].resetHero(training,i);team[i].phaseTwo=false;
        }
        if(helper==null)helper=new Fight(this);
        spawn();
    }
    private void spawn(){
        final boolean boss=wave==3;
        crateHits=crateAge=0;crateX=wave==0?511:wave==1?915:733;crateY=wave==1?609:455;
        int side=x<640?1:-1;
        int rank=district.ordinal();
        foes[0].spawn(side==1?1060:220,536,practice?999:boss?248+rank*28:56+wave*12+rank*6,boss,45);
        foes[1].spawn(x<245?765:x>1035?520:side==1?98:1182,y>520?455:610,wave==1||wave==2?58+wave*6:0,false,78);
        foes[0].type=boss?2:0;
        foes[1].type=1;
        foes[1].age=foes[1].max==0?60:0;
        if(players>1&&!practice){
            for(Enemy e:foes)if(e.hp>0)e.hp=e.max=e.trail=e.hp*(100+44*(players-1))/100;
        }
        for(int i=0;i<players;i++){team[i].phaseTwo=false;team[i].wave=wave;}
        clean=true;phaseTwo=false;armorCooldown=0;
        backupTimer=0;backupSlot=-1;
        rest=32;
        if(market()){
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
        backupSlot=-1;rest=Math.max(22,rest);
        say("BACKUP   /   "+district.names[e.type],50);
    }
    void say(String s,int ticks){notice=s;noticeTicks=ticks;}
    static float clamp(float x,float a,float b){return Math.max(a,Math.min(x,b));}
    void press(int move){
        if(lead.won||lead.lost||action==DOWN||lead.travel||lead.transition>0)return;
        if(move==LINK&&!linkReady()){
            lead.say(lead.activeCount()==1?"R2   /   FULL POWER NEEDED":"R2   /   TWO HEROES WITH 50 POWER",52);
            return;
        }
        if(move==BURST && power<100){
            if(noticeTicks==0 && transition==0)say("BUILD POWER WITH HITS",45);
            return;
        }
        buffer=move; expiry=9;
    }
    private void enter(int move,int ticks){
        quick=linked=false;action=move; age=0; duration=ticks; z=0; moving=false;
        contacts[0]=contacts[1]=0;
    }
    void step(){
        if(won||lost)return;
        if(freeze>0){freeze--;return;}
        if(linkTime>0)linkTime--;
        if(travel){
            clock++;
            if(players>1){
                float move=0;
                for(int i=0;i<players;i++)move=Math.max(move,team[i].dx);
                scroll=Math.min((wave+1)*SEGMENT,scroll+move*6);
                for(int i=0;i<players;i++){
                    Fight h=team[i];
                    h.y=clamp(h.y+h.dy*3.65f*h.hero.speed,438,625);
                    h.x+=clamp(378-78*i-h.x,-6,6);
                    h.moving=move>0||Math.abs(h.dy)>.1f||Math.abs(h.x-(378-78*i))>1;
                    if(h.moving)h.walk=(h.walk+5/(239*h.hero.scale))%1;
                    h.face=1;
                }
                if(scroll>=(wave+1)*SEGMENT-.01f){
                    for(int i=0;i<players;i++){
                        Fight h=team[i];h.travel=false;
                        if(market())h.reward();else h.health=Math.min(h.hero.hp,h.health+12);
                        h.healthTrail=h.health;
                        if(i>0)collect(h);
                    }
                    wave++;spawn();
                }
                return;
            }
            // Move with the scrolling street. The player still controls depth and direction.
            float old=x,oldY=y;
            x=clamp(x+dx*6*hero.speed,94,1186);y=clamp(y+dy*3.65f*hero.speed,438,625);
            if(Math.abs(dx)>.14f)face=dx>0?1:-1;
            float pan=Math.min((wave+1)*SEGMENT-scroll,Math.min(Math.max(0,x-384),Math.max(0,dx*6*hero.speed)));
            x-=pan;scroll+=pan;
            moving=old!=x||pan>0||oldY!=y;
            if(moving)walk=(walk+(float)Math.hypot(x+pan-old,(y-oldY)*1.55f)/(239f*hero.scale))%1;
            if(scroll>=(wave+1)*SEGMENT-.01f){
                if(market())reward();else health=Math.min(hero.hp,health+12);
                travel=false;wave++;healthTrail=health;spawn();
            }
            return;
        }
        clock++;
        if(bonusTicks>0)bonusTicks--;
        if(backupTimer>0&&--backupTimer==0)backup();
        for(int n=0;n<players;n++){
            Fight h=team[n];h.clock=clock;
            h.actorStep();
        }
        if(activeCount()==0){
            boolean done=true;
            for(int i=0;i<players;i++)done&=team[i].age>=team[i].duration;
            if(done)lost=true;
        }
        linkContact();
        crate();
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
        if(market()&&backupSlot>=0){
            if(foes[0].hp==0&&backupTimer==0){
                backupTimer=66;
                say("INCOMING   /   "+district.names[backupSlot],60);
            }
            return;
        }
        if(!alive && activeCount()>0){
            if(transition==0){
                score+=wave==3?5000:1000;
                transition=wave==3?84:58; say(wave==3?"DISTRICT SECURED":"WAVE CLEAR   +1000",56);
                if(market()&&clean){
                    score+=500;perfect++;power=Math.min(100,power+15);
                    say(wave==3?"FLAWLESS BOSS   +5500":"FLAWLESS   +1500     /     POWER  +15",56);
                }
            }else if(--transition==0){
                if(wave==3){won=true;return;}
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
        if(parry>0)parry--;
        if(rest>0)rest--;
        if(armorCooldown>0)armorCooldown--;
        if(comboTime>0 && --comboTime==0){chain=punchCount=0;}
        // A joining partner may be later in seat order. Both start on the same global tick.
        if(linked&&lead.linkTime==38)return;
        if(action!=FREE && ++age>=duration){
            if(action==DOWN){age=duration;return;}
            if(quick&&action==PUNCH&&punchCount>=2&&buffer==0){buffer=KICK;expiry=1;}
            enter(FREE,0);
        }
        if(action==BLOCK && !guard)enter(FREE,0);
        if(action==FREE||action==BLOCK){
            if(Math.abs(dx)>.14f) face=dx>0?1:-1;
            else if(action==FREE) faceNearest();
            if(buffer!=0 && (buffer!=DASH||stepCooldown==0))beginAction();
            else if(guard && action!=BLOCK){enter(BLOCK,36000);parry=8;}
        }
        if(buffer!=0 && --expiry<=0)buffer=0;
        advanceHero();
    }
    private void faceNearest(){
        float distance=Float.MAX_VALUE;
        for(Enemy e:foes)if(e.hp>0){
            float cost=Math.abs(e.x-x)+Math.abs(e.y-y)*2;
            if(cost<distance){face=e.x>=x?1:-1;distance=cost;}
        }
    }
    private void beginAction(){
        int next=buffer; buffer=0; parry=0;
        switch(next){
            case LINK:link();break;
            case QUICK:punchCount=0;enter(PUNCH,18);quick=true;break;
            case PUNCH:enter(PUNCH,20);break;
            case KICK:kickFinish=punchCount>=2;enter(KICK,27);break;
            case LEAP:enter(LEAP,34);break;
            case DASH:
                enter(DASH,15); stepCooldown=32; invincible=12;
                dashX=dx;dashY=dy;
                if(Math.abs(dx)+Math.abs(dy)<.25f){dashX=0;dashY=y<520?1:-1;}
                break;
            case BURST:
                if(power==100){enter(BURST,30);power=0;invincible=29;specialSound++;say(hero.special,34);}
                break;
        }
    }
    private void advanceHero(){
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
        }else if((action==PUNCH||action==KICK||action==BURST)&&age<6){
            vx=face*(action==BURST?8:2.7f);
        }
        float oldX=x,oldY=y;
        x=clamp(x+vx,94,1186);y=clamp(y+vy,438,625);
        if(action!=DASH && action!=LEAP){
            for(Enemy e:foes)if(e.hp>0&&Math.abs(y-e.y)<43&&Math.abs(x-e.x)<88)
                x=clamp(e.x+(oldX<e.x?-88:88),94,1186);
        }
        moving=action==FREE&&(x!=oldX||y!=oldY);
        if(moving)walk=(walk+(float)Math.hypot(x-oldX,(y-oldY)*1.55f)/(239f*hero.scale))%1;
    }
    private void connect(Enemy e,int index){
        int window=0,damage=0,reach=0;
        if(action==PUNCH&&(age==7||age==12)){
            window=age==7?1:2; damage=window==1?6:8;reach=135;
        }else if(action==KICK&&age==10){window=1;damage=kickFinish?34:18;reach=170;}
        else if(action==LEAP&&age==17){window=1;damage=21;reach=165;}
        else if(action==BURST&&linked&&age==16){window=1;damage=48;reach=390;}
        else if(action==BURST&&!linked&&age==12){window=1;damage=hero.burstDamage;reach=hero.reach;}
        if(window==0||(contacts[index]&window)!=0)return;
        float forward=(e.x-x)*face;
        if((forward<0&&action!=BURST)||Math.abs(forward)>reach||Math.abs(e.y-y)>(linked?180:action==BURST?hero.depth:51))return;
        contacts[index]|=window;
        // Gold windups withstand normal attacks, but a charged hit breaks the guard.
        if(e.armored && (e.state==WINDUP||(e.state==STRIKE&&e.age<8)) && action!=BURST){
            if(e.pattern!=SHOCK)say("ARMORED   /   EVADE OR PARRY",38);
            return;
        }
        if(action==BURST&&!linked&&hero==Hero.SULAIMAN&&forward<0)return;
        if(action==PUNCH)punchCount++;else punchCount=0;
        chargedHit=action==BURST;
        boolean heavy=damage>=21;
        if(kickFinish&&action==KICK)say("COMBO FINISH",44);
        e.hp=Math.max(0,e.hp-damage);e.trailDelay=14;score+=damage*10;
        if(market()&&e.boss&&e.hp>0&&e.hp<=e.max/2&&!phaseTwo){
            phaseTwo=true;armorCooldown=0;
            say("PHASE  2   /   JUMP THE SHOCKWAVE",70);
        }
        comboTime=75;chain++;bestChain=Math.max(bestChain,chain);
        if(practice)power=100;
        else if(action!=BURST)power=Math.min(100,power+9);
        // Keep the flash at glove or foot height, even when the opponent is in another lane.
        float extension=action==PUNCH?78:action==BURST?192:115;
        fx=x+Math.signum(e.x-x)*Math.min(Math.abs(e.x-x)*.78f,extension);
        fy=y-z-(action==PUNCH?162:action==LEAP?79:99)*hero.scale;fxTicks=11;
        freeze=heavy?5:2;hitSound++;
        e.state=e.hp==0?FALL:RECOIL;e.age=0;
        e.armored=false;
        e.ice=chargedHit&&hero==Hero.SHAIKHA&&e.hp>0?54:0;
        e.velocity=(e.x>x?1:-1)*(heavy?13:action==PUNCH?1:4);
        if(e.ice>0)e.velocity=0;
        e.wait=e.boss?12:22;
        if(e.hp==0&&!practice){score+=250;defeated++;}
        if(e.hp==0)comboTime=Math.min(comboTime,55);
    }
    private void updateEnemy(Enemy e,int slot){
        if(e.trailDelay>0)e.trailDelay--;else e.trail=Math.max(e.hp,e.trail-3);
        if(e.ice>0){e.ice--;return;}
        e.age++;e.moving=false;
        if(e.wait>0)e.wait--;
        if(e.state==FALL||e.state==RECOIL){
            e.x=clamp(e.x+e.velocity,82,1198);e.velocity*=.84f;
            if(e.hp==0){
                if(practice && e.age>52){e.spawn(850,535,999,false,60);power=100;}
                return;
            }
            if(e.age>=(e.boss?10:15)){e.state=READY;e.age=0;}
            return;
        }
        if(activeCount()==0)return;
        if(e.state==WINDUP){
            if(e.age>=e.wind){e.state=STRIKE;e.age=0;}
            return;
        }
        if(e.state==STRIKE){
            if(e.pattern==RUSH&&e.age<=8)e.x=e.launch+(e.end-e.launch)*e.age/8;
            if(e.armored&&e.pattern!=SHOCK&&e.age<=7)e.x=clamp(e.x+e.face*4,82,1198);
            if(e.age==8){
                for(int n=0;n<players;n++){
                    Fight h=team[n];
                    if(h.health>0)h.enemyContact(e);
                    if(e.state==RECOIL)break;
                }
            }
            if(e.age>=23){
                e.armored=false;e.state=READY;e.age=0;
                e.wait=e.pattern==SHOCK?54:e.pattern==RUSH?68:e.boss?29:48;rest=11;
            }
            return;
        }
        Fight target=nearest(e);float x=target.x,y=target.y;
        float d=x-e.x;e.face=d>=0?1:-1;
        float distance=e.boss?129:108;
        float goal=x-e.face*distance, lane=y;
        Enemy other=foes[1-slot];
        boolean waiting=other.hp>0 && (other.x-x)*(e.x-x)>0 && (Math.abs(other.x-x)<Math.abs(d)||
                (Math.abs(other.x-x)==Math.abs(d)&&slot==1));
        if(waiting){goal-=e.face*155;lane+=y>525?-80:80;}
        float speed=practice?3:e.boss&&e.hp<125?3.5f:2.05f+wave*.32f;
        if(market()&&e.type==1)speed=3.65f;
        if(!practice){
            if(district==District.TRANSIT)speed*=1.42f;
            if(district==District.HARBOR)speed*=.92f;
            if(district==District.PALACE)speed*=1.26f;
        }
        float oldX=e.x,oldY=e.y;
        float mx=clamp(goal-e.x,-speed,speed),my=clamp(lane-e.y,-speed*.78f,speed*.78f);
        e.x=clamp(e.x+mx,52,1228);e.y=clamp(e.y+my,426,635);
        float step=(float)Math.hypot(e.x-oldX,(e.y-oldY)*1.55f);
        e.moving=step>.3f;
        if(e.moving)e.walk=(e.walk+step/(e.boss?188:e.type==1?145:163))%1;
        if(practice||waiting||e.wait>0||rest>0||other.state==WINDUP||other.state==STRIKE)return;
        e.pattern=NORMAL;
        float gap=Math.abs(e.x-x),depth=Math.abs(e.y-y);
        if(market()&&e.type==1&&depth<32&&gap>176&&gap<=346){
            // Lock the lane and endpoint before the tell, even if the player evades.
            e.pattern=RUSH;e.launch=e.x;e.end=x-e.face*100;
            e.state=WINDUP;e.age=0;e.wind=32;e.moving=false;
        }else if(phaseTwo&&e.boss&&armorCooldown==0&&gap<=SHOCK_RANGE&&depth<SHOCK_DEPTH){
            e.pattern=SHOCK;e.armored=true;e.state=WINDUP;e.age=0;e.wind=43;e.moving=false;
            armorCooldown=153;
        }else if(e.boss && armorCooldown==0 && Math.abs(e.x-x)<208 && Math.abs(e.y-y)<62){
            e.armored=true;e.state=WINDUP;e.age=0;e.wind=33;e.moving=false;
            armorCooldown=142;
        }else if(Math.abs(e.x-x)<=distance+6&&Math.abs(e.y-y)<38){
            e.armored=false;
            e.state=WINDUP;e.age=0;e.wind=e.boss&&e.hp<125?14:22;e.moving=false;
        }
    }
    private void enemyContact(Enemy e){
        if(invincible>0||z>32)return;
        float along=(x-e.x)*e.face,depth=Math.abs(y-e.y);
        if(e.pattern==SHOCK){
            float u=along/SHOCK_RANGE,v=depth/SHOCK_DEPTH;
            if(u*u+v*v>1)return;
        }else if(e.pattern==RUSH){
            if(depth>RUSH_DEPTH||along>140||along<(e.launch-e.end)*e.face)return;
        }else if(depth>(e.armored?60:49)||along>(e.armored?198:e.boss?165:140)||along<=0)return;
        if(action==BLOCK&&face==(e.pattern==RUSH?-e.face:x<e.x?1:-1)){
            if(parry>0){
                power=Math.min(100,power+35);e.wait=48;e.state=RECOIL;e.age=0;e.armored=false;
                say("PERFECT GUARD   +35",50);parries++;
            }else{say("GUARD",25);guards++;}
            freeze=3;return;
        }
        int loss=e.boss?19:district==District.HARBOR?14:10;
        lead.clean=false;trailDelay=17;health=Math.max(0,health-loss);chain=punchCount=buffer=0;
        invincible=39;damageSound++;freeze=4;
        x=clamp(x+(e.pattern==SHOCK?(x<e.x?-1:1):e.face)*27,94,1186);
        enter(health==0?DOWN:HURT,health==0?85:17);
    }
}
