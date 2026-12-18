package com.familyforce.essa.tv;

import static com.familyforce.essa.tv.Fight.*;

/** The three terraces share the market's fixed-step controls, team and hit resolution. */
final class Sundae {
    static final int CHERRY=0, SCOOP=1, TWIN=2, PALM=3;
    static final String[] NAMES={"PALACE GATE","FOUNTAIN COURT","PALM GARDEN","WATER SLIDES","FALLS BRIDGE","THRONE GATE","TWIN REACTOR"};
    private static final int[][] FIRST={{0,1},{3,0},{1,0,3},{1,1,0},{3,3,0},{0,1,3},{2}};
    private static final int[][] EXTRA={{},{0},{1,3},{0},{1,0},{3,1,0},{}};
    private static final int[] LIFE={68,93,675,109}, LANE={606,551,653,577};
    private static final float[] SPEED={3.6f,2.32f,2.36f,2.01f};
    private static final int[] ORDER={0,1,3};
    private static final int[][] HEADS={{FROST,FIST},{FIST,SHOCK,FROST},{SHOCK,FIST,FROST,FIST}};
    private final int[] pending=new int[4],group=new int[5];
    private int count,next;
    int iceTime;
    float iceX,iceY;
    static int phase(Enemy e){return e.hp*3>2*e.max?1:e.hp*3>e.max?2:3;}
    private int add(int[] list,int n,int offset){
        int best=6;
        for(int i=0;i<3;i++){
            int type=ORDER[(offset+i)%3],same=0;
            for(int j=0;j<n;j++)if(list[j]==type)same++;
            if(same<best){best=same;list[n]=type;}
        }
        return n+1;
    }
    void spawn(Fight f){
        int w=f.wave;
        next=iceTime=0;
        count=EXTRA[w].length;
        int n=FIRST[w].length;
        System.arraycopy(FIRST[w],0,group,0,n);
        System.arraycopy(EXTRA[w],0,pending,0,count);
        if(!f.bossWave()){
            if(f.players>=2)n=add(group,n,w);
            if(f.players>=3)count=add(pending,count,w+1);
            if(f.players==4)n=add(group,n,w+2);
        }
        if(w%3==0)for(int i=0;i<f.players;i++){
            Fight h=f.team[i];h.x=f.players==1?225:130+i*125;h.y=LANE[i];h.invincible=45;
            if(w>0){
                h.health=h.healthTrail=Math.min(h.hero.hp,h.health+(w==6?52:28));
                h.power=Math.min(100,h.power+30);h.sync=Math.min(100,h.sync+24);
            }
        }
        for(int i=0;i<n;i++)arrive(f,i,group[i]);
        f.crateY=w%2==0?552:644;
        f.rest=f.bossWave()?90:38;
        f.say(NAMES[w],68);
    }
    private void arrive(Fight f,int i,int type){
        Enemy e=f.foes[i];
        boolean big=type==TWIN;
        int hp=Math.round((LIFE[type]+(f.wave/3==1?8:0))*(1+(f.players-1)*(big?.67f:.11f)));
        e.spawn(big?940:1090-i*138, big?602:548+(i*41+f.wave*19)%110,hp,big,0);
        e.type=type;e.state=ENTRY;e.wind=big?80:44+i*6;e.z=big?385:0;
    }
    boolean reinforce(Fight f){
        if(next>=count)return false;
        for(int i=0;i<f.foes.length;i++){
            Enemy e=f.foes[i];
            if(e.hp==0&&e.age>=56&&e.max>0){
                arrive(f,i,pending[next++]);
                f.say("BACKUP INCOMING",38);
                break;
            }
        }
        return true;
    }
    void aim(Fight f,Enemy e,int slot,Fight target){
        int phase=e.boss?phase(e):1;
        int[] series=HEADS[phase-1];
        int kind=e.boss?series[e.casts%series.length]:e.type==CHERRY?RUSH:e.type==PALM?REACH:CHILL;
        if(e.split)kind=e.casts%2==0?SHOCK:RUSH;
        int range=kind==FROST?650:kind==SHOCK?231:kind==RUSH?305:kind==REACH?248:kind==CHILL?157:305;
        float dx=target.x-e.x,d=Math.abs(dx),dy=target.y-e.y;
        e.face=dx>=0?1:-1;
        boolean occupied=false;
        float steer=0;
        for(Enemy other:f.foes)if(other!=e&&other.hp>0){
            if(other.state==WINDUP||other.state==STRIKE)occupied=true;
            if(Math.abs(other.x-e.x)<111&&Math.abs(other.y-e.y)<40)steer+=other.y<e.y?1:-1;
        }
        if(!occupied&&e.wait==0&&f.rest==0&&d<range&&Math.abs(dy)<(kind==SHOCK?80:32)){
            e.state=WINDUP;e.age=0;e.pattern=kind;e.casts++;
            e.launch=e.x;e.end=clamp(target.x-e.face*70,78,1202);
            e.duet=!e.split&&phase>=2&&(kind==FIST||kind==FROST);
            e.armored=e.boss&&e.broken==0;
            e.wind=e.boss?50-(phase==3?13:phase==2?5:0)+(kind==SHOCK?9:0):kind==RUSH?38:kind==REACH?44:42;
            return;
        }
        float speed=SPEED[e.type]*(phase==3?1.48f:1);
        float mx=d>range*.68f?e.face*speed:d<85?-e.face*speed*.6f:0;
        if(occupied&&!e.boss&&d<range*.8f)mx=-e.face*speed*.55f;
        float my=clamp(dy+(occupied?(slot%2==0?-55:55):0),-speed*.72f,speed*.72f)+steer;
        e.x=clamp(e.x+mx,80,1200);e.y=clamp(e.y+my,535,658);
        e.moving=Math.abs(mx)+Math.abs(my)>.4;
        if(e.moving)e.walk=(e.walk+(float)Math.hypot(mx,my)/150)%1;
    }
}
