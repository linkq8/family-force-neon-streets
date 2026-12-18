package com.familyforce.essa.tv;

final class RelayTest {
    static int count;
    static void expect(boolean b){count++;if(!b)throw new AssertionError("Relay "+count);}
    static Fight game(District d,int size,int hero){
        Fight f=new Fight();
        Hero[] roster=new Hero[4];
        for(int i=0;i<4;i++)roster[i]=Hero.ALL[(i+hero)%4];
        f.district=d;f.lineup(roster,size);f.start(false);
        return f;
    }
    private static void convoy(int members,int hero){
        Fight f=game(District.GULF,members,hero);
        f.receive(Fight.COOL);
        Gulf g=f.gulf;
        Gulf.Bot carrier=null;
        for(int n=0;n<900&&carrier==null;n++){
            for(Gulf.Driver d:g.team)d.inv=500;
            f.step();
            for(Gulf.Bot b:g.bots)if(b.hp>0&&b.carrier&&b.x<1170){carrier=b;break;}
        }
        expect(carrier!=null&&g.coolant&&g.carrierBeat>0);
        // One controlled hit. Check both enemy movement and the drop timer.
        Gulf.Shot shot=g.shots[g.shotLimit++];
        shot.owner=0;shot.power=1;shot.x=carrier.x;shot.y=carrier.cy;
        shot.vx=shot.vy=0;shot.age=1;shot.tracker=-1;shot.hits=0;
        f.step();expect(!g.coolant&&carrier.freeze==120);
        int age=carrier.age;float x=carrier.x;
        for(int n=0;n<120;n++)f.step();
        expect(age==carrier.age&&x==carrier.x&&carrier.freeze==0);
        f.step();expect(carrier.age==age+1);
        f.retry();expect(!f.gulf.coolant&&f.carry==0);
    }
    public static void main(String[] args){
        expect(Gulf.surface(-200)==0&&Gulf.surface(Gulf.TOE)==0&&Gulf.surface(150)==55);
        expect(Math.abs(Gulf.surface(0)-Gulf.surface(-50)-50*Gulf.GRADE)<.001f);
        for(int n=1;n<=4;n++)for(int hero=0;hero<4;hero++)convoy(n,hero);
        System.out.println("PASS toe, crest, slope and cryo delay, 16 parties");
        for(int members=1;members<=4;members++)for(int h=0;h<4;h++)for(int level=0;level<8;level++){
            Fight f=game(District.ALL[level],members,h);
            if(f.module()!=0){
                Fight.Enemy e=f.foes[0];e.x=716;e.y=f.top();
                f.offer(e);expect(f.dropTime==300);
                for(int i=0;i<members;i++)f.team[i].x=104;
                for(int i=0;i<300;i++)f.takeModule();
                f.won=true;expect(f.parcel()==0);
                f.won=false;f.offer(e);
                Fight last=f.team[members-1];last.x=f.moduleX;last.y=f.moduleY;
                f.takeModule();expect(f.secured==f.module()&&f.sourceSeat==members-1);
            }else{
                f.hits=30;f.bestChain=21;
                if(f.gulf!=null){f.gulf.team[0].perfect=2;f.gulf.near=8;}
            }
            expect(f.parcel()==0);
            f.won=true;
            int code=f.parcel();
            expect(code>0);f.bossPractice=true;expect(f.parcel()==0);
            Fight next=game(District.ALL[level+1],members,h);
            expect(next.carry==0);
            next.receive(-1);next.receive(code+32);expect(next.carry==0);
            next.checkpoint=1;next.receive(code);expect(next.carry==0);
            next.checkpoint=0;next.receive(code);
            expect(next.carry==(code&7));
            if(next.gulf==null)expect(next.team[members-1].boost==240);
            else{
                expect(next.sourceSeat==members-1);
                if(next.district==District.GULF)expect(next.gulf.coolant);
                if(next.district==District.OCEAN)expect(next.gulf.team[0].magnet==510);
                if(next.district==District.SKY)expect(next.gulf.team[0].weapon==Gulf.PLASMA);
                next.receive(Fight.COVER);expect(next.gulf.team[0].shield==0);
                next.start(false);next.receive(Fight.COVER);expect(next.gulf.team[0].shield==360);
            }
            next.retry();expect(next.carry==0);
        }
        System.out.println("PASS 8 links x 4 parties x 4 leads, "+count+" relay assertions");
    }
}
