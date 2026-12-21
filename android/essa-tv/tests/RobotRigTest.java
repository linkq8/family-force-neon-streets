package com.familyforce.essa.tv;

/** Check the two mechanical feet over a complete cycle and its wraparound. */
final class RobotRigTest {
    public static void main(String[] args){
        float last=RobotRig.travel(0);
        int planted=0;
        for(int i=0;i<=1000;i++){
            float u=i/1000f;
            float a=RobotRig.travel(u);
            float y=RobotRig.clearance(u);
            float other=RobotRig.clearance(u+.5f);
            if(!Float.isFinite(a+y+other)||Math.abs(a)>1.001f||y<0||y>1.001f
                ||Math.abs(a-last)>.008f||Math.abs(a-RobotRig.travel(u+1))>.00001f)
                throw new AssertionError("discontinuity "+u);
            if(y>0&&other>0)throw new AssertionError("no planted foot "+u);
            if(i<600&&(y!=0||a>last))throw new AssertionError("stance "+u);
            if(y==0&&other==0)planted++;
            last=a;
        }
        if(planted<195||planted>205||RobotRig.clearance(.8f)<.99f)
            throw new AssertionError("step arc");
        System.out.println("PASS robot stride, opposite support and phase wrapping across 1001 samples");
    }
}
