using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Reflection;
using System.Text;
using NeonStreets.Core;

/// <summary>The C# half of the parity test. See Parity.java for the idea.
/// Usage: fields fields.txt | run java.bin shard shards | dump case tick</summary>
static class Parity
{
    static Fight f;static bool weak;static uint seed;static readonly int[] mode=new int[4],left=new int[4];
    static int next(int n){seed=unchecked(seed*1103515245u+12345u);return (int)((seed>>16)&0x7fff)%n;}
    static readonly float[] AXIS={-1,-.5f,0,.5f,1};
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
                foreach(var p in f.street.things)if(p.hp>0&&p.owner<0&&p.id!=Bazaar.GRATE){
                    float d=Math.Abs(p.x-h.x)+Math.Abs(p.y-h.y);if(d<best){best=d;tx=p.x;ty=p.y;}
                }
            }else foreach(var e in f.foes)if(e.hp>0){
                float d=Math.Abs(e.x-h.x)+2*Math.Abs(e.y-h.y);if(d<best){best=d;tx=e.x;ty=e.y;}
            }
            float ax=tx-h.x,ay=ty-h.y;
            if(Math.Abs(ax)>104)h.dx=ax>0?1:-1;
            if(Math.Abs(ay)>17)h.dy=ay>0?1:-1;
            if(Math.Abs(ax)<170&&Math.Abs(ay)<52&&next(7)==0){
                int r=next(40);
                h.press(r<18?Fight.PUNCH:r<28?Fight.KICK:r<30?Fight.LEAP:r<33?Fight.DASH:r<36?Fight.BURST:r<38?Fight.LINK:Fight.QUICK);
            }
        }
    }
    static ulong hash;static StringBuilder text;
    static void mix(string name,int v){
        hash=unchecked((hash^(uint)v)*1099511628211UL);if(text!=null)text.Append(name).Append('=').Append(((uint)v).ToString("x")).Append('\n');
    }
    static readonly Type[] TYPES={typeof(Fight),typeof(Fight.Enemy),typeof(Breakup),typeof(Bazaar),typeof(Bazaar.Part)};
    // The solo guest rule is a deliberate difference, and object graphs are walked by state().
    static readonly string[] SKIP={"pairOnly","team","foes","things","hand","contacts@Bazaar","f","lead","breakup","street","shell"};
    static readonly Dictionary<Type,FieldInfo[]> FIELDS=TYPES.ToDictionary(t=>t,t=>
        t.GetFields(BindingFlags.Instance|BindingFlags.Public|BindingFlags.NonPublic|BindingFlags.DeclaredOnly)
         .Where(x=>!SKIP.Contains(x.Name)&&!SKIP.Contains(x.Name+"@"+t.Name)).ToArray());
    static int reference(object o){
        if(o==null)return -1;
        if(o is Fight){if(o==f.helper)return 9;int i=Array.IndexOf(f.team,o);return i<0?99:i;}
        if(o is Fight.Enemy){int i=Array.IndexOf(f.foes,o);return i<0?99:i;}
        if(o is Bazaar.Part){int i=Array.IndexOf(f.street.things,o);return i<0?99:i;}
        if(o is Hero hero)return hero.ordinal();
        return 1;
    }
    static int value(object v){
        switch(v){
            case int n:return n;
            case bool b:return b?1:0;
            case float x:return BitConverter.SingleToInt32Bits(x+0f);
            case string s:{int h=17;foreach(char c in s)h=unchecked(h*31+c);return h;}
            default:return reference(v);
        }
    }
    // Fields that never change were compared, but the bot did not exercise them.
    static readonly Dictionary<string,int> seen=new Dictionary<string,int>();static readonly SortedSet<string> still=new SortedSet<string>();
    static void dump(string label,object o){
        foreach(var x in FIELDS[o.GetType()]){
            object v=x.GetValue(o);
            int now=v is int[] q?q.Aggregate(7,(s,y)=>unchecked(s*31+y)):v is float[] w?w.Aggregate(7,(s,y)=>unchecked(s*31+value(y))):value(v);
            string id=o.GetType().Name+"."+x.Name;
            if(!seen.TryGetValue(id,out int was)){seen[id]=now;still.Add(id);}else if(was!=now)still.Remove(id);
            if(v is int[] n)for(int i=0;i<n.Length;i++)mix(label+x.Name+i,n[i]);
            else if(v is float[] r)for(int i=0;i<r.Length;i++)mix(label+x.Name+i,value(r[i]));
            else mix(label+x.Name,value(v));
        }
    }
    static void state(){
        hash=1469598103934665603UL;
        for(int i=0;i<f.players;i++)dump("team"+i+".",f.team[i]);
        if(f.helper!=null)dump("helper.",f.helper);
        for(int i=0;i<5;i++)dump("foe"+i+".",f.foes[i]);
        dump("breakup.",f.breakup);
        if(f.street!=null){
            dump("street.",f.street);
            for(int i=0;i<32;i++)dump("part"+i+".",f.street.things[i]);
            for(int i=0;i<4;i++)mix("hand"+i,reference(f.street.hand[i]));
        }
    }
    static readonly int[][] TEAMS={new[]{0},new[]{1},new[]{2},new[]{3},new[]{0,1},new[]{1,0},new[]{0,1,2},new[]{3,2,1,0}};
    const int SEEDS=4,LIMIT=9000;static readonly int CASES=TEAMS.Length*4*SEEDS+8;
    static void begin(int c){
        seed=(uint)(c*7919+17);Array.Clear(left,0,4);weak=c>=TEAMS.Length*4*(SEEDS-1)&&c<CASES-8;
        f=new Fight{pairOnly=false};
        int n=c%TEAMS.Length;var team=TEAMS[n].Select(i=>Hero.ALL[i]).ToArray();
        f.lineup(team,team.Length);
        bool drill=c>=CASES-8;
        if(!drill){f.marketLevel=c/TEAMS.Length%4;f.elite=f.marketLevel==3;}
        f.start(drill&&c%2==0);if(drill&&c%2==1)f.trainBoss();
    }
    static ulong read(BinaryReader r){var b=r.ReadBytes(8);Array.Reverse(b);return BitConverter.ToUInt64(b,0);}
    static int Main(string[] a){
        if(a[0]=="fields"){
            File.WriteAllLines(a[1],TYPES.SelectMany(t=>FIELDS[t].Select(x=>t.Name+" "+x.Name)));return 0;
        }
        bool dumping=a[0]=="dump";
        using var java=dumping?null:new BinaryReader(new BufferedStream(File.OpenRead(a[1])));
        int first=int.Parse(a[dumping?1:2]),every=dumping?CASES:int.Parse(a[3]),stop=dumping?int.Parse(a[2]):-1;
        long ticks=0;int wins=0,losses=0;var waves=new int[4];
        for(int c=first;c<CASES;c+=every){
            begin(c);int tries=0;
            for(int t=0;t<LIMIT;t++){
                drive();f.step();ticks++;waves[f.wave]++;
                if(t==stop)text=new StringBuilder();
                state();
                if(t==stop){Console.Write(text);return 0;}
                if(!dumping&&read(java)!=hash){Console.WriteLine($"PARITY FAIL case={c} tick={t}");return 1;}
                if(f.won){wins++;break;}
                if(f.lost){losses++;if(f.practice||f.bossPractice||++tries>8)break;f.retry();}
            }
            if(!dumping&&read(java)!=ulong.MaxValue){Console.WriteLine($"PARITY FAIL case={c} length");return 1;}
        }
        Console.WriteLine($"c#   shard {first}: ticks={ticks} wins={wins} losses={losses} ticksPerWave=[{string.Join(", ",waves)}]");
        Console.WriteLine($"PARITY PASS shard {first}  fields per tick: "+string.Join(", ",TYPES.Select(t=>t.Name+" "+FIELDS[t].Length)));
        foreach(var x in still)Console.WriteLine("idle "+x);
        return 0;
    }
}
