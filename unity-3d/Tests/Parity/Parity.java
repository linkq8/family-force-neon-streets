package com.familyforce.essa.tv;

import java.io.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;

/** Plays Neon 2.7.0's own market and writes one hash of the whole simulation per tick.
 * Parity.cs plays the C# port with the same bot. Any rule that drifts shows up as the
 * first tick whose hash differs. Usage: Parity fields.txt out.bin [shard shards | case tick dump] */
public final class Parity {
    static Fight f;static boolean weak;static int seed;static final int[] mode=new int[4],left=new int[4];
    static int next(int n){seed=seed*1103515245+12345;return ((seed>>>16)&0x7fff)%n;}
    static final float[] AXIS={-1,-.5f,0,.5f,1};
    static void drive(){
        for(int i=0;i<f.players;i++){
            Fight h=f.team[i];h.dx=h.dy=0;h.guard=false;
            if(left[i]--<=0){mode[i]=next(20);left[i]=18+next(46);}
            if(f.travel){h.dx=1;h.dy=AXIS[next(5)]*.4f;continue;}
            int m=mode[i];
            // A passive party: the only way to cover knock-downs, rescues, defeat and retry.
            if(weak&&m>5)continue;
            if(m<3){h.dx=AXIS[next(5)];h.dy=AXIS[next(5)];if(next(20)==0)h.press(1+next(5));continue;}
            if(m<5){h.guard=true;if(next(16)==0)h.press(Fight.PUNCH);continue;}
            float tx=640,ty=536,best=1e9f;
            if(m<8&&f.street!=null){
                for(Bazaar.Part p:f.street.things)if(p.hp>0&&p.owner<0&&p.id!=Bazaar.GRATE){
                    float d=Math.abs(p.x-h.x)+Math.abs(p.y-h.y);if(d<best){best=d;tx=p.x;ty=p.y;}
                }
            }else for(Fight.Enemy e:f.foes)if(e.hp>0){
                float d=Math.abs(e.x-h.x)+2*Math.abs(e.y-h.y);if(d<best){best=d;tx=e.x;ty=e.y;}
            }
            float ax=tx-h.x,ay=ty-h.y;
            if(Math.abs(ax)>104)h.dx=ax>0?1:-1;
            if(Math.abs(ay)>17)h.dy=ay>0?1:-1;
            if(Math.abs(ax)<170&&Math.abs(ay)<52&&next(7)==0){
                int r=next(40);
                h.press(r<18?Fight.PUNCH:r<28?Fight.KICK:r<30?Fight.LEAP:r<33?Fight.DASH:r<36?Fight.BURST:r<38?Fight.LINK:Fight.QUICK);
            }
        }
    }
    static long hash;
    static StringBuilder text;
    static void mix(String name,int v){
        hash=(hash^(v&0xffffffffL))*1099511628211L;if(text!=null)text.append(name).append('=').append(Integer.toHexString(v)).append('\n');
    }
    static final Map<String,Field[]> FIELDS=new LinkedHashMap<>();
    static int ref(Object o){
        if(o==null)return -1;
        if(o instanceof Fight){if(o==f.helper)return 9;for(int i=0;i<4;i++)if(f.team[i]==o)return i;return 99;}
        if(o instanceof Fight.Enemy){for(int i=0;i<5;i++)if(f.foes[i]==o)return i;return 99;}
        if(o instanceof Bazaar.Part){for(int i=0;i<32;i++)if(f.street.things[i]==o)return i;return 99;}
        if(o instanceof Hero)return ((Hero)o).ordinal();
        return 1;
    }
    static int value(Object v){
        if(v instanceof Integer)return (Integer)v;
        if(v instanceof Boolean)return (Boolean)v?1:0;
        if(v instanceof Float)return Float.floatToRawIntBits((Float)v+0f);
        if(v instanceof String){int h=17;String s=(String)v;for(int i=0;i<s.length();i++)h=h*31+s.charAt(i);return h;}
        return ref(v);
    }
    static void dump(String kind,String label,Object o)throws Exception{
        for(Field x:FIELDS.get(kind)){
            Object v=x.get(o);
            if(v!=null&&v.getClass().isArray()&&v.getClass().getComponentType().isPrimitive())
                for(int i=0;i<Array.getLength(v);i++)mix(label+x.getName()+i,value(Array.get(v,i)));
            else mix(label+x.getName(),value(v));
        }
    }
    static void state()throws Exception{
        hash=1469598103934665603L;
        for(int i=0;i<f.players;i++)dump("Fight","team"+i+".",f.team[i]);
        if(f.helper!=null)dump("Fight","helper.",f.helper);
        for(int i=0;i<5;i++)dump("Enemy","foe"+i+".",f.foes[i]);
        dump("Breakup","breakup.",f.breakup);
        if(f.street!=null){
            dump("Bazaar","street.",f.street);
            for(int i=0;i<32;i++)dump("Part","part"+i+".",f.street.things[i]);
            for(int i=0;i<4;i++)mix("hand"+i,ref(f.street.hand[i]));
        }
    }
    static final int[][] TEAMS={{0},{1},{2},{3},{0,1},{1,0},{0,1,2},{3,2,1,0}};
    static final int SEEDS=4,CASES=TEAMS.length*4*SEEDS+8,LIMIT=9000;
    static void begin(int c){
        seed=c*7919+17;Arrays.fill(left,0);weak=c>=TEAMS.length*4*(SEEDS-1)&&c<CASES-8;
        f=new Fight();
        int n=c%TEAMS.length;Hero[] team=new Hero[TEAMS[n].length];
        for(int i=0;i<team.length;i++)team[i]=Hero.ALL[TEAMS[n][i]];
        f.lineup(team,team.length);
        boolean drill=c>=CASES-8;
        if(!drill){f.marketLevel=c/TEAMS.length%4;f.elite=f.marketLevel==3;}
        f.start(drill&&c%2==0);if(drill&&c%2==1)f.trainBoss();
    }
    public static void main(String[] a)throws Exception{
        Class<?>[] types={Fight.class,Fight.Enemy.class,Breakup.class,Bazaar.class,Bazaar.Part.class};
        Set<String> skipped=new TreeSet<>();
        Map<String,Set<String>> wanted=new HashMap<>();
        for(String line:Files.readAllLines(Paths.get(a[0]))){
            String[] p=line.split(" ");wanted.computeIfAbsent(p[0],k->new LinkedHashSet<>()).add(p[1]);
        }
        for(Class<?> t:types){
            List<Field> list=new ArrayList<>();
            for(String name:wanted.get(t.getSimpleName())){Field x=t.getDeclaredField(name);x.setAccessible(true);list.add(x);}
            for(Field x:t.getDeclaredFields())if(!Modifier.isStatic(x.getModifiers())&&!wanted.get(t.getSimpleName()).contains(x.getName()))skipped.add(t.getSimpleName()+"."+x.getName());
            FIELDS.put(t.getSimpleName(),list.toArray(new Field[0]));
        }
        boolean dumping=a.length>4;
        int first=Integer.parseInt(a[2]),every=dumping?CASES:Integer.parseInt(a[3]),stop=dumping?Integer.parseInt(a[3]):-1;
        long ticks=0;int wins=0,losses=0;int[] waves=new int[4];
        try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(new FileOutputStream(a[1])))){
            for(int c=first;c<CASES;c+=every){
                begin(c);int tries=0;
                for(int t=0;t<LIMIT;t++){
                    drive();f.step();ticks++;waves[f.wave]++;
                    if(t==stop)text=new StringBuilder();
                    state();
                    if(t==stop){System.out.print(text);return;}
                    out.writeLong(hash);
                    if(f.won){wins++;break;}
                    if(f.lost){losses++;if(f.practice||f.bossPractice||++tries>8)break;f.retry();}
                }
                out.writeLong(-1);
            }
        }
        System.out.println("java shard "+first+": ticks="+ticks+" wins="+wins+" losses="+losses+" ticksPerWave="+Arrays.toString(waves));
        if(first==0)System.out.println("java-only fields (later stages): "+skipped);
    }
}
