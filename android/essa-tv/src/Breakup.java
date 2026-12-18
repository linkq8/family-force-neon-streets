package com.familyforce.essa.tv;

/** Simulation clock for a chain reaction. Frame 1 is the confirmed KO.
 * Contacts run once in update(). Drawing any number of times cannot emit cues. */
final class Breakup {
    static final int CORE=82, END=124;
    static final int[] TIME={1,15,27,38,48,57,65,71,76,CORE};
    static final float[] X={-.33f,.34f,-.18f,.23f,-.32f,.12f,.33f,-.24f,.04f,0};
    static final float[] Y={-.17f,.08f,.22f,-.23f,.06f,.26f,-.06f,-.26f,.05f,0};
    int age,index;
    float x,y,width,height;
    District stage;
    final Fight.Enemy shell=new Fight.Enemy();
    void reset(){age=0;index=-1;}
    void start(District d,float px,float py,float w,float h,Fight.Enemy source){
        if(age!=0)return;
        x=px;y=py;width=w;height=h;stage=d;
        if(source!=null){
            shell.spawn(px,source.y,source.max,true,0);shell.type=source.type;
            shell.face=source.face;shell.state=Fight.RECOIL;shell.split=source.split;
        }
        age=1;index=0;
    }
    void advance(){
        if(age==0||age>END)return;
        ++age;
        if(index+1<TIME.length&&age==TIME[index+1])index++;
    }
    boolean pulse(){return age>0&&age==TIME[index];}
    int elapsed(){return age==0?999:age-TIME[index];}
    float progress(int t){return Fight.clamp((t-12f)/(CORE-12),0,1);}
    float drift(int t){
        float u=progress(t);
        return stage==District.SKY?-118*u*u:stage==District.GULF?-68*u:0;
    }
    float drop(int t){
        float u=progress(t);
        if(stage==District.OCEAN)return Math.min(Math.max(0,553-y),height*.71f)*u*u;
        if(stage==District.SKY)return Math.min(Math.max(0,509-y),200)*u*u;
        if(stage==District.GULF)return 18*u;
        return height*.21f*u*u;
    }
    float roll(){float u=progress(age);return u*(stage==District.SKY?-27:stage==District.OCEAN?14:stage==District.GULF?-5:shell.face*13);}
    float cx(int i){return x+drift(TIME[i])+width*X[i];}
    float cy(int i){return Math.min(585,y+drop(TIME[i])+height*Y[i]);}
}
