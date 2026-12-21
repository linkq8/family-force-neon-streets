package com.familyforce.essa.tv;
import static com.familyforce.essa.tv.Fight.*;
import static java.lang.Math.*;

/** The market runs on the combat clock. No wall timers or allocations per strike. */
final class Bazaar {
    static final int PIPE=0,BAT=1,WRENCH=2,ARM=3,CELL=4,CONE=5,FOAM=6,SHIELD=7,
            ICE=8,MAGNET=9,BOARD=10,GUN=11,HYDRANT=12,LID=13,BOX=14,CART=15,SODA=16,
            DOOR=17,TRUCK=18,CAR=19,BIKE=20,LIGHT=21,SIGN=22,CHAIR=23,SHOP=24,
            GLASS=25,BAR=26,DRUM=27,GRATE=28;
    static final String[] NAMES={"PIPE","BAT","WRENCH","POWER ARM","EMP","CONE","FOAM","SHIELD",
            "FROST","MAGNET","PLANK","CANNON","HYDRANT","LID"};
    static final String[] LEVEL={"EASY","NORMAL","HARD","EXPERT"};
    static final int[] WARNING={72,54,48,42},INTERVAL={420,345,279,240};
    static final int METAL=1,SMASH=2,HISS=3,ARC=4,GET=5,FLING=6,CRASH=7,ALERT=8;
    static class Part {
        int id,hp,max,timer,age,mask,owner=-1,uses,flinch;
        float x,y,z,vx,vz;
        boolean airborne,returning;
        int resting;
        void set(int id,float x,float y,int hp){
            this.id=id;this.x=x;this.y=y;max=this.hp=hp;
            timer=age=mask=flinch=resting=0;z=vx=vz=0;owner=-1;airborne=returning=false;
            uses=id==GUN?4:id==BAT||id==PIPE||id==SHIELD?3:2;
        }
        boolean portable(){return id<HYDRANT||id==LID;}
    }
    final Part[] things=new Part[32];
    final Part[] hand=new Part[4];
    final int[] grip=new int[4],reclaim=new int[4],last=new int[4];
    final int[] drops=new int[5];
    final float[] before=new float[4];
    // Count actual contacts, not the persistent impact pose. Freeze can
    // hold the same pose for several ticks and can change between seats.
    static final class Contacts {
        static final int PUNCH_FX=0,KICK_FX=1,HURT_FX=2,BLOCK_FX=3,PARRY_FX=4,SPECIAL_FX=5;
        final int[] hit=new int[4],hurt=new int[4],block=new int[4],parry=new int[4],special=new int[4];
        final int[] count=new int[9];
        final float[] x=new float[9],pitch=new float[9];
        void begin(Fight leader){
            java.util.Arrays.fill(count,0);
            for(int i=0;i<leader.players;i++){
                Fight h=leader.team[i];
                hit[i]=h.hitSound;hurt[i]=h.damageSound;block[i]=h.guards;
                parry[i]=h.parries;special[i]=h.specialSound;
            }
        }
        private void add(int kind,float where,float speed){
            // Simultaneous matching samples sound once, at their acoustic centre.
            int n=++count[kind];
            x[kind]=n==1?where:x[kind]+(where-x[kind])/n;
            pitch[kind]=n==1?speed:min(pitch[kind],speed);
        }
        void end(Fight leader){
            for(int i=0;i<leader.players;i++){
                Fight h=leader.team[i];
                if(hit[i]!=h.hitSound)add(h.action==PUNCH?PUNCH_FX:KICK_FX,h.fx,h.impactPitch());
                if(hurt[i]!=h.damageSound)add(HURT_FX,h.x,1);
                if(block[i]!=h.guards)add(BLOCK_FX,h.x,1);
                if(parry[i]!=h.parries)add(PARRY_FX,h.x,1);
                if(special[i]!=h.specialSound)add(SPECIAL_FX+h.hero.ordinal(),h.x,1);
            }
        }
    }
    final Contacts contacts=new Contacts();
    final Fight f;
    final int level;
    int wave,age,sound,serial,wet,live,vent,blast,bonus,objective,down,window,stolen;
    int messageAge,stall,gun,magnet,fog,alarm,ambush,salvage;
    float cargoSpeed;
    int cargoMask;
    float pan,wellX,wellY,waterX,waterY,arcX,arcY,bangX,bangY,pullX,pullY;
    String message="";
    boolean grace=true,rescued,opened,hasVent;
    Bazaar(Fight f,int level){
        this.f=f;this.level=level;
        for(int i=0;i<things.length;i++)things[i]=new Part();
    }
    void cue(int effect,float x){sound=effect;pan=x;serial++;}
    void note(String text){message=text;messageAge=88;}
    Part add(int id,float x,float y,int hp){
        for(Part p:things)if(p.hp==0&&p.timer==0&&p.owner<0){p.set(id,x,y,hp);return p;}
        return null;
    }
    // Do not stack loose gear under a fighter or bury the objective reward.
    // Held tools, active throws and returning shields are never evicted.
    boolean loose(Part p){
        return p.hp>0&&p.portable()&&p.owner<0&&!p.airborne;
    }
    void spaceFor(int id){
        Part oldest=null;int count=0;
        for(Part p:things)if(loose(p)&&p.id!=LID){
            count++;
            if(oldest==null||p.resting>oldest.resting)oldest=p;
        }
        if(count>=2&&oldest!=null&&id!=LID)oldest.hp=0;
    }
    // All positions are in the panorama's 2208 x 736 drawing space, after
    // the fixed camera inset. Match the paving courses below the curb.
    static final int PAVILION=1266;
    private static final int[] COURSES={450,470,489,507,526,543,562,582,603};
    float local(float landmark){return landmark-wave*Fight.SEGMENT;}
    // Pavement joints run toward the centre of the alley. Blend a short
    // depth run into each transverse span, never tilting the vertical posts.
    float pitch(float x,float y){
        float offset=x+wave*Fight.SEGMENT-940;
        return clamp(offset/560f,-1,1)*clamp((y-292)/230f,.55f,1.15f);
    }
    float barSlope(Part p){return .24f*pitch(p.x,p.y);}
    float ground(Part p,float x){
        return p.id==BAR?p.y+barSlope(p)*clamp(x-p.x,-46,46):p.y;
    }
    boolean occupied(float x,float y){
        if(f.coin&&abs(x-f.coinX)<66&&abs(y-f.coinY)<48)return true;
        if(f.showCrate()&&f.crateHits<2&&abs(x-f.crateX)<71&&abs(y-f.crateY)<39)return true;
        if(f.tableLife>0&&abs(x-f.tableX)<112&&abs(y-f.tableY)<42)return true;
        for(Part p:things)if(p.hp>0&&p.owner<0&&!p.airborne&&abs(p.x-x)<83&&abs(p.y-y)<43)return true;
        return false;
    }
    void item(int id,float x,float y){
        spaceFor(id);
        Part p=add(id,x,y,1);
        if(p==null)return;
        settle(p);
        if(age>0){p.z=29;p.vz=5;}
    }
    void settle(Part part){
        float x=part.x,y=part.y;
        part.hp=0; // Exclude this item from its own footprint query.
        // Pick the closest free stone to the source. An occupied tile
        // can send a drop one course forward or back, not across the room.
        x=clamp(x,90,1190);y=clamp(y,450,603);
        float best=Float.MAX_VALUE,px=x,py=y;
        for(int n=0;n<=6;n++){
            float test=x+(n%2==1?-1:1)*((n+1)/2)*48;
            if(test<90||test>1190)continue;
            for(int row:COURSES){
                float cost=(test-x)*(test-x)+2*(row-y)*(row-y);
                if(cost<best&&!occupied(test,row)){best=cost;px=test;py=row;}
            }
        }
        part.x=px;part.y=py;part.hp=1;
    }
    // The first three encounters each have one gold objective.
    void gold(float x,float y){
        if(f.coin||objective!=0||wave==3)return;
        // Preserve the source side of the defeated enemy, but keep the
        // reward clear of gear and the manhole.
        if(occupied(x,y)){
            float side=x<640?1:-1;
            if(!occupied(x+side*86,y))x+=side*86;
            else if(!occupied(x,y-56)&&y>=506)y-=56;
        }
        objective=1;f.coin=true;f.coinX=x;f.coinY=y;
    }
    void setup(){
        wave=f.wave;age=wet=live=blast=objective=down=window=stolen=ambush=messageAge=stall=gun=magnet=fog=alarm=salvage=0;
        opened=rescued=false;cargoSpeed=0;cargoMask=0;
        for(Part p:things)if(p.owner<0)p.set(0,0,0,0);
        java.util.Arrays.fill(drops,0);
        java.util.Arrays.fill(grip,0);
        // The back curb follows real posts, cabinets and the central alley
        // on the 2208-wide panorama. Keep the front 100 px free to dodge.
        hasVent=wave==0||wave==2;
        vent=wave==0?142:105;
        wellX=local(wave==0?372:1342);wellY=wave==0?534:553;
        if(hasVent)add(GRATE,wellX,wellY,1);
        f.tableLife=0;f.coin=false;
        if(wave==0){
            // Utility work at the edge of the market.
            add(BAR,local(490),521,2);
            add(HYDRANT,local(692),464,2);add(BOX,local(795),445,2);
            f.crateX=local(548);f.crateY=443;
            item(PIPE,276,562);
            note("HOLD GUARD TO PICK UP   /   GUARD + PUNCH TO THROW");
        }else if(wave==1){
            // The vendor is trapped at the kiosk. A single delivery cart
            // and a supply crate frame the rescue without blocking its sightline.
            add(GLASS,local(PAVILION),416,2);add(CART,local(657),471,1);
            f.crateX=local(1380);f.crateY=425;
            item(FOAM,local(556),450);
            note("BREAK THE GLASS   /   FREE THE VENDOR");
        }else if(wave==2){
            // The shutter sits below the pagoda roof as it comes into view.
            add(DOOR,local(PAVILION),416,2);add(SIGN,local(PAVILION),311,1);
            add(DRUM,local(1654),446,1);
            f.crateAge=63;f.tableX=local(736);f.tableY=448;f.tableLife=2;
            note("INTERCEPT THE COURIER");
        }else{
            // Leave the boss's charge and shockwave lanes completely open.
            add(HYDRANT,local(1675),464,1);add(BOX,local(1823),443,1);
            note("FLOOD THE LANE   /   BREAK THE POWER BOX");
        }
    }
    void bonus(int points,String text){
        f.score+=points;bonus+=points;
        Fight weak=null;
        for(int i=0;i<f.players;i++){
            Fight h=f.team[i];if(h.health>0&&(weak==null||h.power<weak.power))weak=h;
        }
        if(weak!=null)weak.power=min(100,weak.power+12+(3-level)*4);
        note(text);cue(GET,640);
    }
    void release(Fight h,boolean toss){
        int s=h.seat;Part p=hand[s];if(p==null)return;
        hand[s]=null;if(!toss)spaceFor(p.id);p.resting=0;p.owner=-1;p.x=h.x+h.face*39;p.y=h.y;p.z=126*h.hero.scale;p.mask=p.age=0;
        p.vx=toss?h.face*16:0;p.vz=toss?4:0;p.airborne=toss;p.returning=false;
        last[s]=0;grip[s]=0;reclaim[s]=18;
        if(toss){p.mask=1<<(s+16);cue(FLING,p.x);}
    }
    boolean throwNow(Fight h){
        if(hand[h.seat]==null||!h.guard||h.counter>0||h.parry>0)return false;
        release(h,true);return true;
    }
    boolean near(Part p,Fight h){return abs(h.x-p.x)<69&&abs(h.y-p.y)<47;}
    void hold(Fight h,Part p){
        int s=h.seat;
        if(p.returning&&(p.mask&(1<<(s+16)))==0)bonus(400,"TEAM CATCH   +400");
        hand[s]=p;p.owner=s;p.airborne=p.returning=false;grip[s]=0;
        p.vx=p.vz=p.z=0;cue(GET,h.x);
        note(NAMES[p.id]+"   /   GUARD + PUNCH TO THROW");
    }
    void stun(Enemy e,int frames){
        e.armored=false;e.broken=max(e.broken,frames);e.exposed=frames;
        e.state=RECOIL;e.age=0;e.wait=frames;e.ice=frames;e.velocity=0;
    }
    void impact(Fight h,Enemy e,int damage,int dir){
        if(e.hp<=0||e.state>=ENTRY)return;
        h.thrownHit(e,e.boss?min(28,damage):damage,dir);
        e.armored=false;
    }
    void burst(float x,float y,int id,Fight h){
        blast=21;bangX=x;bangY=y;gun=id;
        cue(id==CELL?ARC:id==ICE||id==FOAM?HISS:CRASH,x);
        if(id==MAGNET){magnet=112;pullX=x;pullY=y;}
        if(id==FOAM)fog=73;
        for(Enemy e:f.foes)if(e.hp>0&&e.state<ENTRY&&abs(e.x-x)<208&&abs(e.y-y)<89){
            impact(h,e,id==DRUM?41:14,e.x<x?-1:1);
            if(e.hp>0&&id!=DRUM)stun(e,e.boss?25:id==ICE?100:63);
        }
    }
    void smash(Part p,Fight h,int force){
        if(p.hp<=0||p.id==GRATE||p.portable()||p.flinch>0)return;
        p.flinch=6;cue(METAL,p.x);
        if(p.id==CART||p.id==DRUM&&force<2){
            p.vx=(p.x<h.x?-1:1)*14;p.age=0;p.mask=0;return;
        }
        if((p.hp=max(0,p.hp-force))>0)return;
        p.timer=28;cue(SMASH,p.x);f.score+=65;
        switch(p.id){
        case BAR:gold(p.x+81,p.y+56);item(PIPE,p.x-30,p.y);break;
        case HYDRANT:wet=154;waterX=p.x;waterY=p.y;cue(HISS,p.x);break;
        case BOX:live=170;arcX=p.x;arcY=p.y;cue(ARC,p.x);break;
        case DOOR:
            opened=true;gold(p.x+79,p.y+61);p.timer=9999;item(GUN,p.x-45,p.y+26);bonus(500,"TOOL ROOM   +500");
            for(Part q:things)if(q.id==SIGN&&q.hp>0)q.vz=-2;
            break;
        case SODA:case SHOP:
            for(int i=0;i<f.players;i++){Fight a=f.team[i];if(a.health>0)a.health=min(a.hero.hp,a.health+22-level*4);}
            bonus(250,"TEAM REFILL   +250");break;
        case GLASS:stall=80;gold(p.x-75,p.y+54);rescued=true;bonus(650,"VENDOR SAFE   +650");item(ARM,p.x+62,p.y+40);break;
        case DRUM:case TRUCK:burst(p.x,p.y+39,DRUM,h);break;
        case CAR:alarm=100;p.timer=105;item(CELL,p.x-93,p.y+33);break;
        case LIGHT:case SIGN:
            burst(p.x,p.y+70,CELL,h);break;
        case BIKE:
            for(Enemy e:f.foes)if(abs(e.y-p.y)<64&&abs(e.x-p.x)<95)impact(h,e,21,e.x<p.x?-1:1);
            for(Part q:things)if(q!=p&&q.id==BIKE&&q.hp>0&&abs(q.x-p.x)<150)smash(q,h,2);
            break;
        case CHAIR:item(BOARD,p.x,p.y);break;
        }
    }
    boolean deflect(Fight h,Enemy e){
        Part p=hand[h.seat];if(p==null||p.id!=SHIELD&&p.id!=LID||h.parry>0)return false;
        stun(e,27);cue(METAL,h.x);h.guards++;
        if(p.id==LID||--p.uses<=0){p.hp=0;p.owner=-1;hand[h.seat]=null;}
        return true;
    }
    void engage(Fight h){
        int s=h.seat;
        if(reclaim[s]>0)reclaim[s]--;
        if(h.health<=0||h.action==DOWN){release(h,false);return;}
        Part tool=hand[s];
        boolean blocking=h.action==BLOCK&&h.guard;
        if(blocking&&tool==null&&reclaim[s]==0&&h.counter==0){
            Part choice=null;float best=10000;
            for(Part p:things)if(p.hp>0&&p.owner<0&&p.portable()&&near(p,h)){
                if(p.returning){hold(h,p);return;}
                float d=abs(h.x-p.x)+abs(h.y-p.y);
                if(!p.airborne&&p.z<24&&d<best){best=d;choice=p;}
            }
            if(choice==null)grip[s]=0;
            else if(++grip[s]>=15&&h.counter==0)hold(h,choice);
        }else grip[s]=0;
        boolean punch=!h.tossing&&h.action==PUNCH&&h.age==(h.fastJab?5:7);
        int force=punch?1:h.action==KICK&&h.age==10?2:h.action==BURST&&h.age==12?3:0;
        for(Part p:things)if(p.hp>0&&!p.portable()&&p.id!=GRATE&&p.id!=SIGN){
            float ahead=(p.x-h.x)*h.face,dy=abs(h.y-ground(p,h.x));
            if(p.id==BAR&&dy<30&&h.z<43&&abs(h.x-p.x)<59){
                // No trapping a player who arrives in the middle of the barrier.
                h.x=p.x+(before[s]<p.x?-59:59);
            }
            if(force>0&&ahead>=-25&&ahead<=(punch?146:181)&&dy<=54)
                smash(p,h,force+(punch&&tool!=null?1:0));
        }
        if(tool==null||!punch)return;
        // A held implement replaces the first jab at the same instant.
        h.toolSwing=true;
        int id=tool.id;
        if(id==GUN){Part shot=add(GUN,h.x+h.face*61,h.y,1);
            if(shot!=null){shot.z=108;shot.vx=h.face*26;shot.airborne=true;shot.mask=1<<(s+16);shot.uses=0;cue(FLING,h.x);}
        }else if(id==ICE||id==CELL||id==MAGNET||id==FOAM&&tool.uses>1){
            burst(h.x+h.face*108,h.y,id,h);tool.uses=id==FOAM?2:1;
        }else{
            for(Enemy e:f.foes)if(e.hp>0&&e.state<ENTRY&&abs(e.y-h.y)<57&&
                    (e.x-h.x)*h.face>0&&(e.x-h.x)*h.face<(id==PIPE||id==BOARD?231:190)){
                impact(h,e,id==WRENCH||id==BAT?24:15,h.face);
                if(e.hp>0){
                    if(id==ARM||id==CONE)stun(e,48);
                    if(id==BAT||id==BOARD)e.velocity=h.face*22;
                    if(id==WRENCH){e.exposed=82;e.broken=82;}
                }
                if(id!=BOARD)break;
            }
        }
        if(--tool.uses<=0){tool.hp=0;tool.owner=-1;hand[s]=null;}
    }
    void fly(Part p){
        p.age++;
        boolean shot=p.id==GUN&&p.uses==0;
        if(!shot){p.z+=p.vz;p.vz-=.52f;}
        if(!p.airborne){if(p.z<=0){p.z=p.vz=0;settle(p);}return;}
        p.x+=p.vx;
        Fight owner=f.team[Integer.numberOfTrailingZeros(p.mask>>>16)];
        if(p.returning){p.vz=0;p.z=85;}
        boolean hit=false;
        for(int i=0;i<f.foes.length;i++){
            Enemy e=f.foes[i];
            if(e.hp<=0||e.state>=ENTRY||(p.mask&(1<<i))!=0||abs(e.y-p.y)>54||abs(e.x-p.x)>55)continue;
            p.mask|=1<<i;hit=true;
            impact(owner,e,shot?29:36,p.vx>0?1:-1);
            if(p.id==CONE&&e.hp>0)stun(e,77);
            if(p.id==ARM)burst(p.x,p.y,ARM,owner);
            if(p.id==WRENCH&&e.hp>0)e.broken=e.exposed=90;
            break;
        }
        if(!hit&&!p.returning)for(Part q:things)if(q.hp>0&&!q.portable()&&q.id!=GRATE&&abs(q.x-p.x)<55&&abs(ground(q,p.x)-p.y)<61){
            smash(q,owner,3);hit=true;break;
        }
        boolean end=p.x<65||p.x>1215||p.z<1||p.age>=52;
        if((hit||end)&&!p.returning&&(p.id==LID||p.id==SHIELD)&&p.age<46){
            p.vx=-p.vx;p.vz=0;p.z=85;p.returning=true;cue(METAL,p.x);return;
        }
        if(!end&&!hit)return;
        p.x=clamp(p.x,90,1190);p.vx=p.vz=0;p.airborne=p.returning=false;
        if(shot){p.hp=0;return;}
        if(p.id==CELL||p.id==ICE||p.id==MAGNET||p.id==FOAM&&p.uses>1){burst(p.x,p.y,p.id,owner);p.hp=0;}
        else if(--p.uses<=0)p.hp=0;
        else{p.hp=0;spaceFor(p.id);settle(p);p.resting=0;}
    }
    boolean kickCargo(Fight h){
        if(wet==0||abs(f.crateY-waterY)>68||f.crateX<waterX-260||f.crateX>waterX+300)return false;
        cargoSpeed=15*h.face;cargoMask=0;cue(METAL,f.crateX);return true;
    }
    void props(){
        if(cargoSpeed!=0&&f.showCrate()&&f.crateHits<2){
            f.crateX+=cargoSpeed;
            for(int i=0;i<f.foes.length;i++){
                Enemy e=f.foes[i];
                if(e.hp>0&&e.state<ENTRY&&(cargoMask&(1<<i))==0&&abs(e.x-f.crateX)<61&&abs(e.y-f.crateY)<54){
                    cargoMask|=1<<i;impact(f,e,24,cargoSpeed>0?1:-1);
                }
            }
            for(Part p:things)if((p.id==BAR||p.id==DOOR||p.id==BOX)&&p.hp>0&&abs(p.x-f.crateX)<64&&abs(ground(p,f.crateX)-f.crateY)<85){
                smash(p,f,3);cargoSpeed=0;break;
            }
            cargoSpeed*=.979f;
            if(abs(cargoSpeed)<2||f.crateX<=75||f.crateX>=1205) cargoSpeed=0;
        }
        for(Part p:things){
            if(p.flinch>0)p.flinch--;
            if(p.hp==0){if(p.timer>0)p.timer--;continue;}
            if(p.owner>=0||p.id==GRATE)continue;
            if(p.portable()){
                if(p.airborne||p.z!=0||p.vz!=0)fly(p);
                else if(++p.resting>420-level*40&&p.id!=LID)p.hp=0;
                continue;
            }
            if(p.id==SIGN&&p.vz<0){p.y-=p.vz;p.vz-=.84f;if(p.y>=433)smash(p,f,2);}
            if(p.vx!=0){
                p.x+=p.vx;p.vx*=.986f;p.age++;
                for(int i=0;i<f.foes.length;i++){
                    Enemy e=f.foes[i];
                    if(e.hp>0&&e.state<ENTRY&&abs(e.y-p.y)<55&&abs(e.x-p.x)<67&&(p.mask&(1<<i))==0){
                        p.mask|=1<<i;impact(f,e,28,p.vx>0?1:-1);
                        if(p.id==DRUM){p.flinch=0;smash(p,f,3);}
                    }
                }
                for(Part q:things)if(q.hp>0&&q.id==BAR&&abs(q.x-p.x)<89&&abs(ground(q,p.x)-p.y)<67){
                    smash(q,f,3);p.vx=0;break;
                }
                if(p.x<65||p.x>1215||p.age>80){p.hp=0;p.timer=14;}
            }
            for(Enemy e:f.foes)if(p.hp>0&&e.hp>0&&abs(e.y-ground(p,e.x))<49&&abs(p.x-e.x)<60&&
                    (e.state==THROWN||e.state==STRIKE&&e.pattern==RUSH||e.state==RECOIL&&abs(e.velocity)>6)){
                smash(p,f,3);
                if(p.id==BAR&&e.state!=THROWN&&e.hp>0)stun(e,36);
            }
        }
    }
    void hazards(){

        if(hasVent&&vent==WARNING[level])cue(HISS,wellX);
        boolean erupt=hasVent&&!(vent==WARNING[level]+1&&wet>0&&live>0)&&--vent==0;
        if(erupt){
            boolean loose=false;
            for(Part p:things)if(p.id==LID&&p.hp>0&&p.owner<0)loose=true;
            if(!loose)item(LID,wellX+102,wellY);
            cue(METAL,wellX);
            for(Part p:things)if(p.id==LID&&p.hp>0&&p.owner<0&&p.z==29)p.vz=13;
        }
        if(vent<=-29)vent=INTERVAL[level];
        boolean charged=wet>0&&live>0;
        for(Enemy e:f.foes)if(e.hp>0&&e.state<ENTRY){
            if(erupt&&abs(e.x-wellX)<80&&abs(e.y-wellY)<49){
                impact(f,e,19,-1);if(e.hp>0){e.loft=34;e.z=60;e.launcher=f;}
            }
            if(e.hp<=0)continue;
            if(magnet>0&&abs(e.x-pullX)<410){e.x+=clamp(pullX-e.x,-6,6);e.y+=clamp(pullY-e.y,-4,4);}
            if(wet>0&&e.x>=waterX-45&&e.x<=waterX+288&&abs(e.y-waterY)<61){
                e.x=min(1180,e.x+3.2f);e.exposed=20;
            }
            if(live>0&&abs(e.x-arcX)<(charged?302:87)&&abs(e.y-arcY)<(charged?70:49)&&e.ice<=0){
                impact(f,e,16,-1);if(e.hp>0)stun(e,55);
            }
        }
        for(int i=0;i<f.players;i++){
            Fight h=f.team[i];
            if(h.z>26||h.health==0||h.invincible>0||h.action==DOWN||h.action==HURT)continue;
            boolean hot=charged&&(!hasVent||vent>WARNING[level])&&wet<119&&live<135&&abs(h.y-waterY)<36&&abs(h.x-arcX)<175;
            if(hot||erupt&&abs(h.x-wellX)<55&&abs(h.y-wellY)<34){
                if(level==0&&grace||h.action==BLOCK||wave==0&&age<=143)h.y=clamp(h.y+(h.y>550?-45:45),f.top(),f.bottom());
                else h.marketDamage(level*2+3);
                grace=false;
            }
        }
    }
    void rewards(){
        if(window>0&&--window==0)down=0;
        for(int i=0;i<f.foes.length;i++){
            Enemy e=f.foes[i];
            if(e.max==0||e.hp!=0||drops[i]==4)continue;
            drops[i]=4;
            if(++down==2){bonus(350,"DOUBLE BREAK   +350");down=0;}
            window=100;
            if(wave!=0||i==0)gold(clamp(e.x,112,1168),clamp(e.y+34,460,605));
        }
    }
    void actions(){
        if(wave==2&&age==46)cue(METAL,local(PAVILION));
        if(wave==2){
            Enemy thief=f.foes[1];
            if(stolen==0&&(age>=80||thief.hp==0)){stolen=1;cue(ALERT,thief.x);note("COURIER   /   INTERCEPT THE CARGO");}
            if(stolen==1&&thief.hp==0&&age<440){stolen=2;bonus(600,"CARGO RECOVERED   +600");}
            if(stolen==1&&age==440){stolen=3;note("CARGO LOST");}
        }
        for(int i=0;i<f.foes.length;i++){
            Enemy e=f.foes[i];if(e.max==0||e.state>=ENTRY)continue;
            if(e.hp==0)continue;
            if(drops[i]==4)drops[i]=0;
            if(drops[i]==0&&e.hp*3<=e.max*2){
                drops[i]=1;if(!e.boss)e.disarmed=true;
                // One salvage event per foe, rather than two overlapping
                // drops during a single co-op strike. Keep all tools in rotation.
                int id=e.boss?SHIELD:wave==0?(i==0?ARM:CONE):
                    wave==1?(i==0?BAT:ICE):(i==0?WRENCH:MAGNET);
                item(id,e.x+(e.x<640?94:-94),min(610,e.y+40));cue(METAL,e.x);
            }
            if(drops[i]==1&&e.hp*3<=e.max){
                drops[i]=2;e.chill=80;e.exposed=65;if(e.boss)item(CELL,e.x+90,e.y);
            }
            if(level>=2&&salvage==0&&e.repair>0&&e.state==READY&&wet>0&&wet<=48&&abs(e.x-waterX)<235){
                salvage=1;e.repair=0;wet=140;cue(HISS,waterX);note("PUMP RESTARTED");
            }
            if(level>=2&&e.state==READY&&e.wait>5&&e.ice==0)
                for(Part p:things)if(p.hp>0&&p.owner<0&&p.portable()&&!p.airborne&&p.z==0&&abs(e.x-p.x)<37&&abs(e.y-p.y)<35&&e.repair>0){
                    e.repair=0;p.hp=0;e.armored=true;e.broken=0;e.hp=min(e.max,e.hp+8);
                    note("SALVAGE   /   BREAK THEIR GUARD");break;
                }
        }
    }
    void step(){
        if(f.transition>0||f.bossPractice)return;
        age++;if(stall>0)stall--;if(ambush>0)ambush--;
        if(messageAge>0)messageAge--;
        if(blast>0)blast--;if(wet>0)wet--;if(live>0)live--;
        if(magnet>0)magnet--;if(fog>0)fog--;if(alarm>0)alarm--;
        for(int i=0;i<f.players;i++)engage(f.team[i]);
        props();hazards();actions();
    }
}
