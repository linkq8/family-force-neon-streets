package com.familyforce.essa.tv;
import static com.familyforce.essa.tv.Fight.*;
import static com.familyforce.essa.tv.Bazaar.*;
import static java.lang.Math.*;
public final class BazaarTest {
    static void ok(boolean b,String what){if(!b)throw new AssertionError(what);}
    static Fight create(int level,int players,int lead){
        Hero[] roster=new Hero[4];
        for(int n=0;n<4;n++)roster[n]=Hero.ALL[(lead+n)%4];
        Fight f=new Fight();f.marketLevel=level;f.elite=level==3;f.lineup(roster,players);f.start(false);return f;
    }
    static Part part(Bazaar b,int id){
        for(Part p:b.things)if(p.hp>0&&p.id==id)return p;throw new AssertionError("missing "+id);
    }
    static void play(Fight f){
        for(int i=0;i<f.players;i++){
            Fight h=f.team[i];if(f.travel){h.dx=1;h.dy=0;continue;}
            if(h.health<=0||h.action!=FREE||f.transition>0)continue;
            Enemy foe=null;for(Enemy e:f.foes)if(e.hp>0&&(foe==null||abs(e.x-h.x)<abs(foe.x-h.x)))foe=e;
            if(foe==null)continue;
            if(f.players>1&&f.foes[i%2].hp>0)foe=f.foes[i%2];
            h.dx=abs(foe.x-h.x)>122?signum(foe.x-h.x):0;
            h.dy=abs(foe.y-h.y)>28?signum(foe.y-h.y):0;
            for(Part p:f.street.things)if(p.id==BAR&&p.hp>0&&abs(h.x-p.x)<76&&abs(h.y-p.y)<31&&(p.x-h.x)*h.dx>0){
                h.press(KICK);break;
            }
            if(h.dx==0&&h.dy==0)h.press(f.players>1&&h.linkReady()?LINK:h.power==100?BURST:f.players>1?QUICK:h.chain%3==2?KICK:PUNCH);
        }
    }
    public static void main(String[] args){
        Fight f=create(1,2,0);Bazaar m=f.street;
        f.guard=true;for(int t=0;t<19;t++)f.step();
        ok(m.hand[0]!=null&&m.hand[0].id==PIPE,"guard pickup");
        Part pipe=m.hand[0];f.press(PUNCH);f.step();ok(m.hand[0]==null&&pipe.airborne,"throw");
        f.guard=false;for(int t=0;t<29;t++)f.step();
        ok(part(m,GRATE).hp==1,"grate survives");
        Part lid=m.add(LID,f.x,f.y,1);
        m.hold(f,lid);m.release(f,true);lid.returning=true;
        Fight mate=f.team[1];mate.guard=true;mate.action=BLOCK;mate.x=lid.x;mate.y=lid.y;m.engage(mate);
        ok(m.hand[1]==lid&&m.bonus>=400,"team catch");
        m.smash(part(m,HYDRANT),f,2);m.smash(part(m,BOX),f,2);
        f.foes[0].x=890;f.foes[0].y=465;f.foes[0].state=READY;
        m.hazards();ok(m.wet>0&&m.live>0&&f.foes[0].ice>0,"water + live cabinet");
        f.wave=2;m.setup();
        m.smash(part(m,DOOR),f,3);ok(m.opened&&part(m,GUN).hp>0,"tool room");
        for(int id=0;id<=LID;id++)if(id!=HYDRANT){
            f=create(1,1,1);m=f.street;Part w=m.add(id,360,538,1);m.hold(f,w);m.release(f,true);
            f.foes[0].x=480;f.foes[0].y=538;
            for(int k=0;k<16;k++)m.props();
            ok(f.foes[0].hp<f.foes[0].max,"toss "+id);
        }
        f=create(1,1,0);m=f.street;
        Part barrier=part(m,BAR);
        float left=m.ground(barrier,barrier.x-40),right=m.ground(barrier,barrier.x+40);
        ok(left>right+10&&left-right<22,"fence follows paving");
        f.x=barrier.x+40;f.y=right-29;
        m.before[0]=barrier.x+70;
        m.engage(f);ok(f.x==barrier.x+59,"rear edge is solid");
        f.x=barrier.x+40;f.y=right+31;
        m.engage(f);ok(f.x==barrier.x+40,"front edge clears at projected depth");
        f.x=barrier.x-13;f.y=barrier.y;m.before[0]=f.x-15;
        m.engage(f);ok(f.x==barrier.x-59,"solid barrier");
        f.z=81;f.x=barrier.x;m.engage(f);ok(f.x==barrier.x,"jump over");
        f.z=0;f.y+=45;m.engage(f);ok(f.x==barrier.x,"walk around");
        f.y=barrier.y;f.face=1;f.x-=70;f.action=KICK;f.age=10;m.engage(f);
        ok(barrier.hp==0,"kick open");
        m.smash(part(m,HYDRANT),f,3);
        ok(m.kickCargo(f),"slide wet crate");
        for(int t=0;t<57;t++)m.props();
        ok(part(m,GRATE).hp==1&&m.live>0,"crate hits circuit");
        f=create(3,1,0);m=f.street;
        Part shield=m.add(SHIELD,f.x,f.y,1);m.hold(f,shield);f.guard=true;
        f.counter=9;ok(!m.throwNow(f),"counter priority");
        f.counter=0;f.parry=4;ok(!m.throwNow(f)&&!m.deflect(f,f.foes[0]),"parry priority");
        f.parry=0;ok(m.deflect(f,f.foes[0]),"shield");
        f.action=DOWN;m.engage(f);ok(m.hand[0]==null&&shield.owner<0,"fall releases weapon");
        for(int t=0;t<9000;t++){m.age++;m.props();m.hazards();}
        int lids=0;for(Part p:m.things)if(p.hp>0&&p.id==LID)lids++;
        ok(lids==1&&m.add(CELL,240,548,1)!=null,"bounded long encounters");
        f=create(0,1,0);m=f.street;m.age=300;f.x=m.wellX;f.y=m.wellY;
        int hp=f.health;m.vent=1;m.hazards();
        ok(f.health==hp&&!m.grace&&abs(f.y-m.wellY)>34,"first mistake grace");
        f.y=m.wellY;f.invincible=2;m.vent=1;m.hazards();ok(f.health==hp,"protected recovery");
        f.invincible=0;m.vent=1;m.hazards();ok(f.health<hp,"next hit");
        System.out.println("PASS barrier contact, jump, detour, kick, sliding cargo, priority, drop, long encounter, recovery");
        f=create(1,4,0);m=f.street;
        Contacts events=m.contacts;
        events.begin(f);
        for(int i=0;i<4;i++){
            Fight seat=f.team[i];seat.hitSound++;seat.fx=200+100*i;seat.action=PUNCH;
        }
        f.team[2].guards++;f.team[3].damageSound++;f.team[1].parries++;
        events.end(f);
        ok(events.count[Contacts.PUNCH_FX]==4&&events.x[Contacts.PUNCH_FX]==350,"shared contact pan");
        ok(events.count[Contacts.HURT_FX]==1&&events.count[Contacts.BLOCK_FX]==1&&events.count[Contacts.PARRY_FX]==1,"other seat cues");
        events.begin(f);events.end(f);
        for(int n:events.count)ok(n==0,"freeze must not retrigger");
        for(int wave=0;wave<4;wave++){
            f.wave=wave;m.setup();
            if(wave==1)ok(part(m,GLASS).x+Fight.SEGMENT==PAVILION,"vendor is inside pavilion");
            if(wave==2)ok(part(m,SIGN).x==part(m,DOOR).x&&part(m,DOOR).x+2*Fight.SEGMENT==PAVILION,"shutter anchored to same pavilion");
            if(wave==0||wave==3){
                float reach=part(m,BOX).x-part(m,HYDRANT).x;
                ok(reach>92&&reach<288,"cabinet in water range");
            }
            int total=f.showCrate()?1:0;
            if(f.tableLife>0)total++;
            for(Part p:m.things)if(p.hp>0){
                total++;
                ok(p.y<580,"front lane");
                if(wave==3)ok(p.y<480,"boss clear");
            }
            ok(total<=6&&!f.coin,"sparse setup");
            for(int i=0;i<35;i++)m.item(ARM,570,515);
            int loose=0;for(Part p:m.things)if(m.loose(p)&&p.id!=LID)loose++;
            ok(loose==2,"salvage limit");
            for(Part a:m.things)if(m.loose(a)){
                float ax=a.x,ay=a.y;
                m.settle(a);
                ok(ax==a.x&&ay==a.y,"stable footprint");
                for(Part b:m.things)if(b!=a&&b.hp>0&&b.owner<0)
                    ok(abs(ax-b.x)>=83||abs(ay-b.y)>=43,"no gear overlap");
            }
        }
        System.out.println("PASS pavement pitch, projected fence contacts, pavilion registration, cabinet reach, stable distinct drops");
        System.out.println("PASS 4-seat contact events, no repeat during freeze, scene budget, open front lane, salvage cap");
        int count=0;
        for(int l=0;l<4;l++)for(int team=1;team<=4;team++)for(int lead=0;lead<4;lead++){
            f=create(l,team,lead);int waves=0;boolean checked=false;
            for(int t=0;t<12000&&!f.won&&!f.lost;t++){
                play(f);f.step();waves|=1<<f.wave;
                if(!checked&&f.checkpoint==2){
                    Fight other=create(l,team,lead);ok(RunSave.load(other,RunSave.encode(f))&&other.street.wave==2,"resume");checked=true;
                }
            }
            ok(f.won&&waves==15&&f.defeated==8&&checked,"route "+l+"/"+team+"/"+lead+" wave="+f.wave+" tick="+f.clock+" hp="+f.health+" kills="+f.defeated+" x="+f.x+" enemy="+f.foes[0].x);
            count++;
        }
        System.out.println("PASS street: "+count+" clears, 4 difficulty levels, 4 heroes, 1-4P, 13 throws, co-op catch, electric water, cache, checkpoint");
    }
}
