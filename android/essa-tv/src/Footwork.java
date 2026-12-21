package com.familyforce.essa.tv;

/** Contact points in the released walk drawings in logical 720p pixels.
 * Each pair is (support centre, trailing contact) in local forward X. A
 * passing frame has one support. The feet meet at phase 0 and 1/2, so the
 * two halves still show distinct anatomical legs, not a mirrored half-loop.
 * The small rear boot offsets describe toe-off, not a second walk key. */
final class Footwork {
    static final int COLS=16,ROWS=24;
    private static final float[][] SOLES={
        {32.87f,-37.95f, -3.02f,0, 58.5f,-65.02f, -5.83f,0, 37.59f,-41.58f},
        {25.48f,-24.14f, 17.84f,-22.35f, -1.59f,0, -2.93f,0,
         21.91f,-27.13f, 14.42f,-26.57f, -1.59f,0, -4.77f,0},
        {24.19f,-26.36f, -.38f,0, 32.13f,-36.2f, -2.44f,0, 18.04f,-25.61f, -1.51f,0},
        {24.02f,-27.87f, -1.85f,0, 33.29f,-40.62f, -3.48f,0, 24.22f,-20, .45f,0},
        {30.63f,-28.37f, -3.63f,0, 38.08f,-33.95f, -5.88f,0, 24.3f,-26.68f, 21.17f,0}
    };
    final float[] vertices=new float[2*(COLS+1)*(ROWS+1)];
    float rise,torso,sole,settle;
    static int index(Hero hero,int face,float phase){
        int k=MarketMotion.heroStep(hero,phase,face);
        if(hero!=Hero.ESSA)return k-8;
        return k==12&&phase>.029f&&phase<.125f?4:k-12;
    }
    void evaluate(Hero hero,int face,float phase,int index,float x0,float y0,float width,float height){
        boolean armor=hero==Hero.ESSA,left=hero==Hero.SULAIMAN&&face<0;
        int dir=left?-1:1;
        float[] feet=SOLES[left?4:hero.ordinal()];
        float fore=feet[index*2],rear=feet[index*2+1],stride=MarketMotion.stride(hero);
        float scale=hero.scale,half=phase>=.5f?phase-.5f:phase;
        float target=(.25f-half)*stride;
        boolean contact=rear!=0;
        // The heel rolls onto the flat. During stance dx/distance = -1.
        // Keep the swing foot independent while the rear one leaves the floor.
        boolean trailing=contact&&half>.25f;
        sole=trailing?rear:fore;
        float gap=contact?Math.abs(target):0;
        float frontDX=contact?gap-fore:target-fore;
        float rearDX=contact?-gap-rear:frontDX;
        // A flat plateau keeps both edges of the loaded sole on the same
        // trajectory. Blend toward the free boot only beyond the heel.
        float spread=Math.min(gap*1.29f,26*scale);
        float edge=trailing?spread:0;
        // No time-dependent transform above the thigh, even while stopping.
        // The head and belt have independent, fixed registrations per drawing.
        int row=left?4:hero.ordinal();
        float carry=1-settle;
        torso=Stride.horizontal(row,index);
        rise=-Stride.vertical(row,index);
        float beltX=Stride.beltX(row,index),beltY=Stride.beltY(row,index);
        float cuff=Stride.cuff(hero);

        // Take the trailing toe off the ground before the pass and place
        // the new heel gently before loading. No offset to the support sole.
        float roll=MarketMotion.ease((Math.abs(half-.25f)-.11f)/.115f);
        float clearance=(1-roll)*carry*scale*(armor?8:6);
        float progress=Fight.clamp((half-.125f)*4,0,1);
        float through=MarketMotion.ease(progress);
        float reach=(through*(armor?23:14)-(armor?8:5))*scale;
        float lower=armor?(index==1?12:13):hero==Hero.ADAM?8:hero==Hero.SULAIMAN?9:3;
        float drop=scale*lower*(1-.17f*carry*4*progress*(1-progress));
        float flex=armor?(index==1?3:4.5f):hero==Hero.SHAIKHA?1:4;
        int n=0;
        for(int j=0;j<=ROWS;j++){
            float y=y0+height*j/ROWS;
            float h=-y/scale;
            float chest=MarketMotion.ease((168-h)/44);
            float baseX=torso+chest*beltX,baseY=-rise+chest*beltY;
            float leg=MarketMotion.ease((cuff-h)/(cuff-17));
            float ankle=MarketMotion.ease((70-h)/48);
            float knee=MarketMotion.ease((cuff-h)/23);
            float bend=MarketMotion.ease((cuff-h)/20)*MarketMotion.ease((h-30)/45);
            // Hold the offset across the airborne boot and taper only
            // near the planted sole, below the lifted toe.
            float clear=Fight.clamp((h-7)/20,0,1);
            for(int i=0;i<=COLS;i++){
                float x=(x0+width*i/COLS)*dir;
                float side=contact?Fight.clamp((x-rear-edge)/(fore-rear-spread),0,1):1;
                float weight=rearDX+(frontDX-rearDX)*side;
                float vertical=0;
                if(contact){
                    float free=trailing?side:1-side;
                    vertical=-clearance*ankle*free;
                }else{
                    // Only the forward, airborne leg. At floor height the
                    // stride remains locked to the distance actually covered.
                    float forward=(x-fore)/scale;
                    float free=Fight.clamp((forward-4)/32,0,1);
                    float swing=free*knee;
                    // Lower the knee through the pass. Fade this extra
                    // bend above the ankle so the boot retains its height.
                    vertical=drop*swing*clear + scale*flex*free*bend;
                    weight+=reach*free*clear;
                }
                vertices[n++]=(x+baseX+(weight-baseX)*leg)*dir;
                vertices[n++]=y+vertical+baseY*(1-leg);
            }
        }
    }
}
