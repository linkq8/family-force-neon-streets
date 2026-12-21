package com.familyforce.essa.tv;

/** Crown and belt registration per source drawing, in logical 720p pixels.
 * Positive X points along travel, including Sulaiman's separate left sheet.
 * Last row is that sheet. Keep slight natural head motion between drawings. */
final class Stride {
    private static final float[][] X={
        {1.7f,2.45f,-3.2f,-6,.2f},
        {0,-1,.25f,-.65f,1.1f,1.65f,4.1f,0},
        {2.8f,-3.15f,1.5f,-1,2,-2.6f},
        {6,-.18f,-.75f,2,-5,-2},
        {1.85f,1.2f,-1.45f,-.6f,-1.5f,-.3f}
    };
    private static final float[][] Y={
        {0,.25f,0,-.1f,-.45f},
        {.4f,-.75f,.5f,1,.6f,.4f,.5f,1.1f},
        {.8f,1.2f,1.4f,1.2f,1.25f,1},
        {0,3.1f,1.25f,3,-.9f,3},
        {.9f,.9f,-1,-.2f,-1,1.35f}
    };
    static float horizontal(int row,int key){return X[row][key];}
    static float vertical(int row,int key){return Y[row][key];}

    // Fixed offsets, in logical pixels relative to the registered head.
    // Guides: red waist plate, gold girdle, tunic seam below brooch, teal buckle.
    // The drawing of the arm in front of a buckle is not the buckle.
    private static final float[][] BELT_X={
        {0,-3.25f,7.5f,.5f,-1},
        {-.9f,1.3f,.8f,2.7f,-1.3f,-2,-1.4f,1.55f},
        {-.4f,.2f,.4f,1.2f,.65f,1.2f},
        {-.7f,-1.5f,-2.3f,3,-2.5f,1.5f},
        {-1.8f,1.3f,1.6f,1.65f,1.85f,-2.6f}
    };
    private static final float[][] BELT_Y={
        {-1,0,-5.8f,-.45f,-1},
        {-2.1f,-.5f,-1,-1.1f,-2.5f,-.4f,1.2f,.9f},
        {-1.8f,-1.4f,1.1f,1.4f,.9f,1.2f},
        {-1.3f,-1.4f,-.7f,.1f,-.5f,.7f},
        {-.1f,-.7f,-.5f,.55f,-.35f,-.2f}
    };
    static float beltX(int row,int key){return BELT_X[row][key];}
    static float beltY(int row,int key){return BELT_Y[row][key];}
    static float cuff(Hero hero){return hero==Hero.ESSA?94:hero==Hero.ADAM?72:hero==Hero.SHAIKHA?77:80;}
}
