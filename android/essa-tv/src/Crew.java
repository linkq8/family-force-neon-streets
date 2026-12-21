package com.familyforce.essa.tv;

import static android.view.KeyEvent.*;

/** Ordered controller seats. -1 is Android's virtual keyboard, not an empty seat. */
final class Crew {
    static final int NONE=Integer.MIN_VALUE;
    final int[] ids={NONE,NONE,NONE,NONE};
    final Hero[] picks=Hero.ALL.clone();
    final Input[] input={new Input(),new Input(),new Input(),new Input()};
    int size=1;
    void reset(int device,Hero hero){
        size=1;ids[0]=device;picks[0]=hero;
        for(int i=1;i<4;i++)ids[i]=NONE;
        clear();
    }
    void clear(){for(Input pad:input)pad.clear();}
    int seat(int id){
        for(int i=0;i<size;i++)if(ids[i]==id)return i;
        return -1;
    }
    int vacancy(){return seat(NONE);}
    int owner(Hero h){
        for(int i=0;i<size;i++)if(picks[i]==h)return i;
        return -1;
    }
    boolean join(int id){
        if(id==NONE||seat(id)>=0||size==4)return false;
        for(Hero h:Hero.ALL)if(owner(h)<0){
            ids[size]=id;picks[size++]=h;return true;
        }
        return false;
    }
    void leave(int i){
        if(i<1||i>=size)return;
        for(;i<size-1;i++){ids[i]=ids[i+1];picks[i]=picks[i+1];}
        ids[--size]=NONE;clear();
    }
    void cycle(int i,int direction){
        int next=(picks[i].ordinal()+direction+4)%4;
        int j=owner(Hero.ALL[next]);
        if(j>=0)picks[j]=picks[i];
        picks[i]=Hero.ALL[next];
    }
    static final class Input {
        boolean up,down,left,right,guard,l2,r2;
        int firing;
        boolean shot,hop;
        void roadTrigger(float value){
            if(value>.65f&&!r2){r2=true;shot=true;}
            if(value<.24f)r2=false;
        }
        void roadKey(Fight f,int k,boolean pressed){
            int action=Pad.action(k);
            if(k==KEYCODE_BUTTON_X||k==KEYCODE_SHIFT_LEFT||k==KEYCODE_SHIFT_RIGHT||action==Fight.DASH||action==Fight.BURST){
                if(pressed)hop=true;
            }else if(action!=0){
                int bit=1<<action;
                if(pressed){firing|=bit;shot=true;}else firing&=~bit;
            }else key(f,k,pressed);
        }
        void drive(Gulf.Driver p){
            p.throttle=left||right?(right?1:0)-(left?1:0):Math.abs(x)>.16f?Fight.clamp(x,-1,1):0;
            p.drag=false;p.stick=up||down?(down?1:0)-(up?1:0):y;
            p.fire=firing!=0||r2;p.tap|=shot;p.jumpRequest|=hop;shot=hop=false;
        }
        float x,y;
        int latch;
        void clear(){firing=0;shot=hop=false;up=down=left=right=guard=l2=r2=false;x=y=0;latch=0;}
        void apply(Fight f){
            float mx=left||right?(right?1:0)-(left?1:0):x;
            float my=up||down?(down?1:0)-(up?1:0):y;
            float len=Math.max(1,(float)Math.hypot(mx,my));
            f.dx=mx/len;f.dy=my/len;f.guard=guard;
        }
        void triggers(Fight f,float l,float r){
            if(l>.65f&&!l2){f.press(Fight.QUICK);l2=true;}
            if(r>.65f&&!r2){f.press(Fight.LINK);r2=true;}
            if(l<.24f)l2=false;
            if(r<.24f)r2=false;
        }
        void key(Fight f,int k,boolean pressed){
            switch(k){
                case KEYCODE_DPAD_LEFT:case KEYCODE_A:left=pressed;break;
                case KEYCODE_DPAD_RIGHT:case KEYCODE_D:right=pressed;break;
                case KEYCODE_DPAD_UP:case KEYCODE_W:up=pressed;break;
                case KEYCODE_DPAD_DOWN:case KEYCODE_S:down=pressed;break;
                default:
                    int action=Pad.action(k);
                    if(action==Fight.BLOCK)guard=pressed;
                    else if(pressed&&action!=0)f.press(action);
            }
        }
    }
}
