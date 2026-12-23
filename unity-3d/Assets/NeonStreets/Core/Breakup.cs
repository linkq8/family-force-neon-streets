// Ported from Neon 2.7.0 (android/essa-tv/src/Breakup.java). Names and order match the
// Java source on purpose, so a rule can be compared line by line and the parity test
// (unity-3d/Tests) can prove that both games fight the same way.
using System;

namespace NeonStreets.Core
{
/** Simulation clock for a chain reaction. Frame 1 is the confirmed KO.
 * Contacts run once in update(). Drawing any number of times cannot emit cues. */
public sealed class Breakup {
    public const int CORE=82, END=124;
    public static readonly int[] TIME={1,9,17,34,39,44,61,68,75,CORE};
    public static readonly float[] X={-.33f,.34f,-.18f,.23f,-.32f,.12f,.33f,-.24f,.04f,0};
    public static readonly float[] Y={-.17f,.08f,.22f,-.23f,.06f,.26f,-.06f,-.26f,.05f,0};
    public int age,index;
    private float impactX,impactY;
    public void impact(float px,float py){
        impactX=Fight.clamp((px-x)/width,-.41f,.41f);
        impactY=Fight.clamp((py-y)/height,-.34f,.34f);
    }
    public int phase(){return index<3?0:index<6?1:2;}
    // Local ignition, the reactor, then the outer plates.
    private float origin(int i,float first,float shell){
        if(i<3)return first*(1-i*.32f)+shell*i*.22f;
        return i<6?shell*.28f:shell;
    }
    public float x,y,width,height;
    public readonly Fight.Enemy shell=new Fight.Enemy();
    public void reset(){age=0;index=-1;}
    public void start(float px,float py,float w,float h,Fight.Enemy source){
        if(age!=0)return;
        x=px;y=py;width=w;height=h;
        if(source!=null){
            shell.spawn(px,source.y,source.max,true,0);shell.type=source.type;
            shell.face=source.face;shell.state=Fight.RECOIL;shell.split=source.split;
        }
        age=1;index=0;impactX=-.33f;impactY=-.17f;
    }
    public void advance(){
        if(age==0||age>END)return;
        ++age;
        if(index+1<TIME.Length&&age==TIME[index+1])index++;
    }
    public bool pulse(){return age>0&&age==TIME[index];}
    public int elapsed(){return age==0?999:age-TIME[index];}
    public float progress(int t){return Fight.clamp((t-12f)/(CORE-12),0,1);}
    public float drop(int t){float u=progress(t);return height*.21f*u*u;}
    public float roll(){return progress(age)*shell.face*13;}
    public float cx(int i){return x+width*origin(i,impactX,X[i]);}
    public float cy(int i){return Math.Min(585,y+drop(TIME[i])+height*origin(i,impactY,Y[i]));}
}
}
