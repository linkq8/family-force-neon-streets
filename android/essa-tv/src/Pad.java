package com.familyforce.essa.tv;

import static android.view.KeyEvent.*;

final class Pad {
    // Preserve Android's HID_PLAYSTATION mapping. Use raw fallback only by explicit choice.
    static int normalize(int key,int scan,boolean legacy){
        if(!legacy)return key;
        switch(scan){
            case 304:return KEYCODE_BUTTON_X;
            case 305:return KEYCODE_BUTTON_A;
            case 306:return KEYCODE_BUTTON_B;
            case 307:return KEYCODE_BUTTON_Y;
            case 308:return KEYCODE_BUTTON_L1;
            case 309:return KEYCODE_BUTTON_R1;
            case 313:return KEYCODE_BUTTON_START;
            default:return key;
        }
    }
    static int action(int key){
        switch(key){
            case KEYCODE_J:case KEYCODE_BUTTON_X:case KEYCODE_DPAD_CENTER:case KEYCODE_ENTER:return Fight.PUNCH;
            case KEYCODE_K:case KEYCODE_BUTTON_Y:return Fight.KICK;
            case KEYCODE_SPACE:case KEYCODE_BUTTON_A:return Fight.LEAP;
            case KEYCODE_L:case KEYCODE_BUTTON_B:return Fight.DASH;
            case KEYCODE_U:case KEYCODE_BUTTON_L1:return Fight.BLOCK;
            case KEYCODE_O:case KEYCODE_BUTTON_L2:return Fight.QUICK;
            case KEYCODE_H:case KEYCODE_BUTTON_R2:return Fight.LINK;
            case KEYCODE_I:case KEYCODE_BUTTON_R1:return Fight.BURST;
            default:return 0;
        }
    }
    static float axis(float stick,float hat){
        if(Math.abs(hat)>.5f)return Math.signum(hat);
        return Math.signum(stick)*Fight.clamp((Math.abs(stick)-.21f)/.79f,0,1);
    }
}
