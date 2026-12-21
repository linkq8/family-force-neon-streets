package com.familyforce.essa.tv;

import android.graphics.*;
import static com.familyforce.essa.tv.EssaActivity.Arena.*;

final class DisplayArt {
    private static final int INK=0xff0a0b19, IVORY=0xfffff5da, GOLD=0xffffc633, MINT=0xff48f8cd,
        RED=0xffff5043, GREY=0xffbec2d8, GLASS=0xed101222;
    private static final Typeface HEAVY=Typeface.create("sans-serif-black",Typeface.NORMAL);
    private static final Typeface CONDENSED=Typeface.create("sans-serif-condensed",Typeface.BOLD);
    private final BlastArt blasts=new BlastArt();
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final RectF dest=new RectF();
    private final LinearGradient shade=new LinearGradient(0,0,1040,0,
        new int[]{0xee090917,0xc00a0b1e,0x11091420},new float[]{0,.43f,1},Shader.TileMode.CLAMP);
    private final LinearGradient top=new LinearGradient(0,0,0,178,0xf0090b1d,0x00090b1d,Shader.TileMode.CLAMP);
    private final LinearGradient bottom=new LinearGradient(0,610,0,720,0x00090b1d,0xee090b1d,Shader.TileMode.CLAMP);
    private final EssaActivity.Arena a;
    private final Fight f;
    private final Art art;
    private final char[] digits=new char[9];
    private final String[] pad={"LEFT STICK / D-PAD","SQUARE","TRIANGLE","CROSS","CIRCLE","L1  •  HOLD","R1","OPTIONS"};
    private final String[] touchKeys={"LEFT STICK","PUNCH","KICK","JUMP","DASH","GUARD  •  HOLD","SPECIAL","PAUSE  Ⅱ"};
    private final String[] moves={"Move across lanes","Double punch","Kick / combo finish","Jump kick","Evade","Guard / timed parry","Neon Break","Pause / resume"};
    private Canvas c;
    private StillFrame still;

    // The simulation is paused for the stage card and boss reveal. Record the
    // unchanged world once, leaving the card, actors on it and inputs live.
    @android.annotation.TargetApi(29)
    private final class StillFrame {
        final RenderNode node=new RenderNode("Stage backdrop");
        final int screen=a.screen;
        final boolean touch=a.touch.visible;
        StillFrame(){
            // Reuse drawing commands only. A forced compositing layer allocates
            // a full-screen render target on the first frame of every reveal.
            node.setPosition(0,0,1280,720);
        }
        void paint(Canvas target){
            if(!node.hasDisplayList()){
                Canvas layer=node.beginRecording(1280,720);
                try{
                    drawWorld(layer,true);
                }finally{
                    node.endRecording();
                    c=target;
                }
            }
            target.drawRenderNode(node);
        }
    }

    void load(District district){
        still=null;
        seatLabels=null;
        art.select(district,f.hero);
        for(int i=0;i<a.crew.size;i++){
            Hero h=a.crew.picks[i];art.warm(h);
            if(Hero.ALL[(h.ordinal()+1)%4]==Hero.SULAIMAN)art.warm(Hero.SULAIMAN);
        }
    }
    DisplayArt(EssaActivity.Arena arena,Art graphics){a=arena;f=a.f;art=graphics;}
    private void rect(float x,float y,float w,float h,int color){
        pen.setColor(color);c.drawRect(x,y,x+w,y+h,pen);
    }
    private void gradient(Shader shader){
        pen.setColor(Color.WHITE);pen.setShader(shader);
        // Transparent parts of a full-screen quad still cost fill rate on TV GPUs.
        int y0=shader==bottom?610:0;
        c.drawRect(0,y0,1280,shader==top?178:720,pen);
        pen.setShader(null);
    }
    private void plate(float x,float y,float w,float h,int color){
        if(h<=0)return;
        // The HUD slant is constant. Submit a transformed rectangle instead of
        // rebuilding a convex path for each plate at each display refresh.
        c.save();c.translate(x+13,y);c.skew(-13/h,0);
        rect(0,0,w-13,h,color);c.restore();
    }
    private void style(int size,int color,Paint.Align align){
        pen.setTypeface(size>=30?HEAVY:CONDENSED);pen.setTextSize(size);pen.setColor(color);pen.setTextAlign(align);
    }
    private void text(String label,float x,float y,int size,int color){
        style(size,color,Paint.Align.LEFT);c.drawText(label,x,y,pen);
    }
    private void center(String label,float x,float y,int size,int color){
        style(size,color,Paint.Align.CENTER);c.drawText(label,x,y,pen);
    }
    private void number(int n,int places,float x,float y,int size,int color,Paint.Align align){
        for(int i=places-1;i>=0;i--){digits[i]=(char)('0'+n%10);n/=10;}
        style(size,color,align);c.drawText(digits,0,places,x,y,pen);
    }
    private void menu(float x,float y,float width,float pitch){
        String[] rows=a.rows();
        for(int i=0;i<rows.length;i++){
            boolean focus=a.choice==i;
            float offset=focus?10:0,py=y+i*pitch,h=pitch-8;
            plate(x+offset,py,width,h,focus?GOLD:GLASS);
            if(focus){
                plate(x+offset-8,py,20,h,IVORY);
                float b=(float)Math.sin(a.animation*.12)*3;
                text(">",x+offset+22+b,py+h/2+9,27,INK);
                for(int k=0;k<3;k++)plate(x+offset+width-72+k*17,py,22,h,0x3a9c3217);
            }
            text(rows[i],x+offset+54,py+h/2+9,26,focus?INK:IVORY);
        }
    }
    private final Paint scan=new Paint();
    private static final float[] LINES=scanLines();
    private static float[] scanLines(){
        float[] lines=new float[180*4];
        for(int i=0;i<180;i++){
            lines[i*4+1]=lines[i*4+3]=i*4+1;
            lines[i*4+2]=1280;
        }
        return lines;
    }
    private void reward(){
        if(f.breakup.age>0||a.reveal>0)return;
        float x=Fight.clamp(a.gainX,100,1180),y=Fight.clamp(a.gainY,210,538);
        if(a.counterAge>0||a.dodgeAge>0){
            float t=1-Math.max(a.counterAge,a.dodgeAge)/24f;
            int col=a.counterAge>0?MINT:IVORY;
            if(a.shake&&!a.pacing.busy){
                pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(4-3*t);
                pen.setColor(col);pen.setAlpha((int)(145*(1-t)));
                c.drawCircle(f.x,f.y-f.z-92,44+80*t,pen);pen.setStyle(Paint.Style.FILL);
            }
            center(a.counterAge>0?"PARRY":"DODGE",Fight.clamp(f.x,90,1190),f.y-f.z-238*f.hero.scale-15*t,23,col);
        }else if(a.gainAge>0&&f.solo()&&a.shake&&!a.pacing.busy){
            int n=a.gain,digits=n>9999?5:n>999?4:n>99?3:n>9?2:1;
            int alpha=Math.min(255,26*a.gainAge)<<24;
            y-=(34-a.gainAge)*1.07f;
            text("+",x-10-digits*6,y,19,alpha|0xffdc77);
            number(n,digits,x+digits*7+4,y,21,alpha|0xffdc77,Paint.Align.RIGHT);
        }
    }
    void draw(Canvas canvas){
        boolean frozen=(a.screen==INTRO&&(f.enhanced()||f.gulf!=null||f.district==District.RELAY))
                ||(a.screen==GAME&&a.reveal>0);
        if(frozen&&android.os.Build.VERSION.SDK_INT>=29&&canvas.isHardwareAccelerated()){
            if(still==null||still.screen!=a.screen||still.touch!=a.touch.visible)still=new StillFrame();
            c=canvas;
            still.paint(canvas);
            if(a.screen==INTRO){if(f.district==District.RELAY)relayEntry();else if(f.street!=null)marketEntry();intro();}else challenge();
        }else{
            still=null;
            drawWorld(canvas,false);
        }
        if(a.screen==GAME)reward();
        if(a.crt){scan.setColor(0x1b030921);scan.setStrokeWidth(1);canvas.drawLines(LINES,scan);}
    }
    // Stage the briefing in the existing 96 ticks. The crew and sentries
    // arrive in separate beats so the GPU needn't upload all their textures
    // on the first playable frame. No stepping the fight during the card.
    // Show the actual street through the darkened briefing. Bring the
    // static props, portraits and actors in on separate texture uploads.
    // No extra clock steps, blocking texture reads or delay to skip.
    private void marketEntry(){
        int t=a.screenAge;
        if(t>=6&&c.isHardwareAccelerated())prepareSeats();
        if(t>=12){
            art.bazaar.scene(c,f.street,false,true);
            art.bazaar.fenceThrough(c,f.street,Float.MAX_VALUE,false);
        }
        if(t>=21)pickups();
        if(t>=26&&f.showCrate())art.encore.crate(c,f);
        for(int i=0;i<f.players;i++){
            int at=32+9*i;
            if(t<at)break;
            Fight h=f.team[i];
            float progress=a.shake?MarketMotion.ease((t-at)/16f):1;
            art.shadow(c,h.x,h.y,85*h.hero.scale*progress);
            art.afterimage(c,h,(int)(255*progress));
        }
        if(t>=74)for(Fight.Enemy e:f.foes)if(e.visible())drawRival(e);
        shadeBriefing();
    }
    private void relayEntry(){
        int t=a.screenAge;
        if(t>=72){
            scene();
            if(t>=80){
                c.save();
                if(a.shake)c.translate(0,-186*(1-MarketMotion.ease((t-80)/14f)));
                hud();c.restore();
            }
            return;
        }
        if(t>=9&&c.isHardwareAccelerated())prepareSeats();
        if(t>=6&&a.shake)weather();
        if(t>=12)pickups();
        if(t>=18&&a.shake)environment();
        int n=0;
        for(int i=0;i<f.players;i++){
            Fight h=f.team[i];int at=23+6*i;
            if(t<at)break;
            int j=n++;
            while(j>0&&order[j-1].y>h.y){order[j]=order[j-1];j--;}
            order[j]=h;
        }
        for(int i=0;i<n;i++){
            Fight h=order[i];
            int seat=0;while(f.team[seat]!=h)seat++;
            float u=a.shake?MarketMotion.ease((t-23-6*seat)/18f):1;
            c.save();c.translate(-52*(1-u),0);
            art.shadow(c,h.x,h.y,85*h.hero.scale*u);
            if(u>0)art.afterimage(c,h,(int)(255*u));
            c.restore();
        }
        int at=48;
        for(Fight.Enemy e:f.foes)if(e.visible()){
            if(t>=at){
                float u=a.shake?MarketMotion.ease((t-at)/12f):1;
                c.save();c.translate(48*(1-u),0);
                art.shadow(c,e.x,e.y,84*u);
                drawRival(e);c.restore();
            }
            at+=5;
        }
    }
    private void drawWorld(Canvas canvas,boolean backdropOnly){
        c=canvas;
        art.railCharge=f.district==District.RELAY&&!f.travel?MarketMotion.pulse(f.discharge(),124,148,160):0;
        art.fabric(a.shake&&!a.pacing.lighter&&f.players<=2);
        int world=c.save();
        if(a.screen==GAME&&a.shake&&f.breakup.age>0&&f.breakup.age<110){
            float zoom=1+.042f*MarketMotion.pulse(f.breakup.age,1,33,110);
            c.scale(zoom,zoom,Fight.clamp(f.breakup.x,275,1010),Fight.clamp(f.breakup.y,240,505));
        }
        if(a.screen==GAME&&a.shake&&f.breakup.elapsed()<5){
            float force=(5-f.breakup.elapsed())*(f.breakup.age>=Breakup.CORE?1.22f:.4f);
            c.translate((f.breakup.age%2==0?1:-1)*force,-force*.47f);
        }
        if(a.screen==GAME&&a.shake&&f.freeze>0)c.translate((f.clock%2==0?1:-1)*f.freeze,f.freeze*.5f);
        if(a.screen==HOME){home();c.restoreToCount(world);return;}
        if(a.screen==ROSTER){roster();c.restoreToCount(world);return;}
        boolean arena=a.screen==GAME||a.screen==INTRO||a.screen==PAUSE||a.screen==RESULT;
        if(a.screen==INTRO&&f.street!=null){
            dest.set(-16-f.scroll,-8,2192-f.scroll,728);
            c.drawBitmap(art.street,null,dest,art.paint);
            c.restoreToCount(world);
            if(!backdropOnly){marketEntry();intro();}
            return;
        }
        if(a.screen==INTRO&&f.district==District.RELAY){
            // The storm briefing opens on the actual location. Keep the busy
            // combat overlays for the playfield.
            dest.set(-16-f.scroll,-8,2192-f.scroll,728);
            c.drawBitmap(art.street,null,dest,art.paint);
            c.restoreToCount(world);
            gradient(top);gradient(bottom);
            if(!backdropOnly){relayEntry();intro();}
            return;
        }
        if(a.screen==INTRO&&f.sundae()){
            // The palace briefing is a still location and a moving cast pose.
            // Avoid first-frame joint masks, floor reflections and shadows of
            // the whole team behind the opaque card, especially in four-player.
            art.sundae.background(c,f,true);
            c.restoreToCount(world);shadeBriefing();
            if(!backdropOnly)intro();
            return;
        }
        if(arena&&f.gulf!=null){
            art.gulf.draw(c,f.gulf,a.shake&&!a.pacing.lighter,a.screen==GAME&&a.reveal==0,art,a.touch.visible);
            c.restoreToCount(world);
            if(a.screen==INTRO)shadeBriefing();
            if(backdropOnly)return;
            if(a.screen==INTRO)intro();
            else if(a.screen==PAUSE)pause();
            else if(a.screen==RESULT)results();
            else if(a.reveal>0)challenge();
            return;
        }
        if(arena)dest.set(-16-f.scroll,-8,2192-f.scroll,728);
        else dest.set(-26,-17,1306,729);
        if(a.screen==GAME&&a.shake&&f.breakup.age>0&&f.breakup.age<66){
            float punch=(float)Math.sin(Math.PI*f.breakup.age/66);
            float zoom=1+.048f*punch;
            c.scale(zoom,zoom,Fight.clamp(f.breakup.x,285,995),420);
        }else if(a.screen==GAME&&a.shake&&f.kickback>3){
            float zoom=1+.002f*(f.kickback-3);
            c.scale(zoom,zoom,640,436);
        }
        if(a.screen==GAME&&a.shake&&f.linkTime>0&&f.breakup.age==0){
            float zoom=1+.024f*Math.min(1,f.linkTime/10f);
            c.scale(zoom,zoom,640,433);
        }
        if(arena&&f.sundae())art.sundae.background(c,f,a.pacing.busy);
        else c.drawBitmap(arena?art.street:art.market,null,dest,art.paint);
        if(a.screen==SELECT)select();
        else if(a.screen==GUIDE)guide();
        else{
            if(a.screen!=RESULT)scene();
            c.restoreToCount(world);
            gradient(top);gradient(bottom);
            if(a.screen==GAME)hud();
            else if(a.screen==INTRO&&f.enhanced())shadeBriefing();
            if(backdropOnly)return;
            if(a.screen==INTRO)intro();
            else if(a.screen==GAME){if(a.reveal>0)challenge();}
            else if(a.screen==PAUSE)pause();
            else results();
            return;
        }
        c.restoreToCount(world);
    }
    private void home(){
        art.bazaar.prime(c);
        dest.set(0,0,1280,720);
        if(a.shake){
            float drift=(float)Math.sin(a.animation*.009);
            dest.set(-13+10*drift,-7,1293+10*drift,727);
        }
        c.drawBitmap(art.cast.backdrop,null,dest,art.paint);
        for(int i=0;i<HOME_ROWS.length;i++){
            boolean active=a.choice==i;
            float y=340+i*81;
            if(active){
                plate(65,y,302,74,0xfff28919);plate(65,y,302,68,GOLD);
                for(int j=0;j<3;j++)plate(326+j*14,y,17,68,INK);
            }
            int save=c.save();c.translate(active?126:117,y+49);c.skew(-.14f,0);
            if(!active)text(HOME_ROWS[i],2,3,31,INK);
            text(HOME_ROWS[i],0,0,31,active?INK:IVORY);
            c.restoreToCount(save);
        }
    }
    private static final String[] SEATS={"P1","P2","P3","P4"};
    private static final int[] PLAYER_COLORS={0xff54eed3,0xffffc633,0xffe893ff,0xff8ac6ff};
    private final LinearGradient foot=new LinearGradient(0,460,0,640,0x00040714,0xf5090e1c,Shader.TileMode.CLAMP);
    private void roster(){
        Hero lead=a.crew.picks[0];
        for(Hero h:Hero.ALL){
            int seat=a.crew.owner(h);
            boolean selected=seat>=0;
            int accent=selected?(a.crew.size==1?GOLD:PLAYER_COLORS[seat]):IVORY;
            float x=h.ordinal()*320;
            dest.set(x,0,x+320,720);
            if(selected&&a.shake&&a.screenAge<12&&a.choice==h.ordinal()){
                float t=1-a.screenAge/12f;
                art.cast.card(c,h,false,dest);
                c.save();c.clipRect(x,0,x+320*(1-t*t),720);
                art.cast.card(c,h,true,dest);c.restore();
                rect(x+320*(1-t*t)-2,0,3,640,0x92fff2c5);
            }else art.cast.card(c,h,selected,dest);
            if(!selected)rect(x,0,320,640,0x54030a21);
            pen.setShader(foot);rect(x,460,320,180,Color.WHITE);pen.setShader(null);
            if(selected){
                rect(x,0,320,4,accent);rect(x,0,4,636,accent);
                rect(x+316,0,4,636,accent);rect(x,632,320,5,accent);
                plate(x+117,0,86,54,accent);center(SEATS[seat],x+160,39,25,INK);
                if(a.shake&&a.screenAge<18){
                    int save=c.save();c.clipRect(x,0,x+320,630);
                    c.translate(x-95+a.screenAge*36,0);c.skew(-.22f,0);
                    rect(0,0,74,636,0x2fffffff);c.restoreToCount(save);
                }
            }
            int save=c.save();c.translate(x+160,596);c.skew(-.15f,0);
            center(h.name(),1,3,31,INK);center(h.name(),0,0,31,accent);c.restoreToCount(save);
        }
        rect(0,637,1280,83,0xff0b1020);
        plate(35,656,58,47,a.crew.size==1?GOLD:PLAYER_COLORS[0]);center("P1",64,688,22,INK);
        text(a.trainingMode?"TRAINING":lead.role,104,669,15,GREY);
        text(lead.special,104,698,25,IVORY);
        stat("HP",lead.hp,145,458);
        stat("SPEED",Math.round(lead.speed*100),120,626);
        stat("POWER",lead.burstDamage,65,794);
        if(a.touch.visible){
            plate(928,646,133,64,0xff292f46);center("BACK",994,687,23,IVORY);
            plate(1067,646,188,64,GOLD);center("READY  »",1161,687,25,INK);
        }else{
            plate(1080,655,166,48,GOLD);
            center("✕   READY",1163,687,23,INK);
            if(a.crew.size<4)center("✕ JOIN",1001,687,17,GREY);
        }
    }
    private void stat(String label,int value,int max,float x){
        text(label,x,679,17,GREY);number(value,value>=100?3:2,x+133,679,18,IVORY,Paint.Align.RIGHT);
        rect(x,689,133,6,0xff3e4259);rect(x,689,value*133f/max,6,GOLD);
    }
    private void select(){
        gradient(shade);gradient(bottom);
        teamStrip(1164,62,62);
        text((a.trainingMode?"TRAINING   /   ":a.choice==0?Bazaar.LEVEL[a.marketLevel]+"   /   ":a.expert?"EXPERT   /   ":"ARCADE   /   ")+f.hero.name(),94,90,24,f.hero.color);
        boolean resume=!a.trainingMode&&!a.prefs.getString(a.slot(a.choice),"").isEmpty();
        text(a.trainingMode?"CHOOSE DRILL":resume?"RESUME STAGE":"CHOOSE STAGE",91,154,52,IVORY);
        menu(82,PICK_TOP,475,a.pitch());
        boolean free=a.trainingMode&&a.choice==0;
        District district=District.ALL[Math.max(0,a.choice-(a.trainingMode?1:0))];
        rect(603,168,590,382,GLASS);
        dest.set(613,178,1183,368);
        c.save();c.clipRect(dest);
        if(a.shake){
            float drift=33*(float)Math.sin(a.animation*.014);
            dest.set(573+drift,165,1223+drift,381);
        }
        c.drawBitmap(art.preview(district),null,dest,art.paint);c.restore();
        rect(613,368,570,4,RED);
        text(free?"PRACTICE ROOM":district.mini,642,417,24,MINT);
        text(free?"TRAIN WITHOUT DAMAGE":a.trainingMode?"BOSS TRAINING":"BOSS",642,462,20,GREY);
        text(free?"FREE TRAINING":district.names[2],642,511,district.vehicle()?28:33,IVORY);
        if(a.touch.visible){
            plate(75,642,178,65,GOLD);center("START  »",164,684,25,INK);
            plate(262,642,185,65,0xff292f46);center("BACK",353,684,24,IVORY);
        }else{hint(2,111,"START");hint(3,262,"BACK");}
        if(district.vehicle()){
            c.save();
            if(a.shake)c.translate(4*(float)Math.sin(a.animation*.047), (district==District.GULF?1:4)*(float)Math.cos(a.animation*.074));
            art.gulf.preview(c,f.hero.ordinal()+4*district.route());c.restore();
            text(a.trainingMode?"LEVEL 3    /    BOSS ONLY":district==District.OCEAN?"4 SECTORS    /    SURF THE WAVES":district==District.SKY?"4 SECTORS    /    DODGE THE STORM":"4 SECTORS    /    AUTO DRIVE    /    1 - 4 PLAYERS",619,592,22,IVORY);
        }else if(a.trainingMode){
            text(free?"COMBOS   /   PARRY   /   SPECIAL":"BOSS ONLY    /    NO RECORDS OR MEDALS",619,592,22,IVORY);
        }else if(district==District.MARKET){
            dest.set(1056,384,1164,492);
            art.marketBadge(c,2,dest);
            text((a.touch.visible?"TAP SCENE   /   ":"◀   ")+Bazaar.LEVEL[a.marketLevel]+(a.touch.visible?"":"   ▶     DIFFICULTY"),619,592,22,GOLD);
            route(956,584,70);
        }else if(district==District.SUNDAE){
            text("7 ENCOUNTERS    /    3 AREAS",619,592,22,IVORY);
            for(int i=0;i<7;i++)rect(968+32*i,579,23,6,i==6?GOLD:MINT);
        }else text(district==District.RELAY?"4 ENCOUNTERS   /   DODGE THE LIVE RAIL":"4 ENCOUNTERS    /    6 FOES",619,592,22,IVORY);
        if(!a.trainingMode){
            int d=district.ordinal();
            text(Fight.CONTRACTS[d],619,672,19,(a.contracts&(1<<d))!=0?MINT:IVORY);
            text("BEST   "+a.records[d*4+f.hero.ordinal()],960,672,19,GOLD);
            text("NO FALLS      /      BOSS "+Fight.LIMITS[d]+"s      /      "+Fight.GOALS[d]+" GOLD",619,632,19,GOLD);
        }
    }
    private void teamStrip(float right,float y,float size){
        for(int i=0;i<a.crew.size;i++){
            Hero h=a.crew.picks[i];
            badge(right-size-(a.crew.size-i-1)*(size+12),y,size,
                a.crew.size>1?PLAYER_COLORS[i]:h.color,-1,h);
        }
    }
    private void guide(){
        c.drawColor(0xeb080a19);
        badge(565,72,69,f.hero.color,-1,f.hero);
        boolean touch=a.touch.visible;
        text("SETTINGS",83,103,54,IVORY);text(touch?"TOUCH CONTROLS":"DUALSENSE   /   ANDROID TV",85,144,23,MINT);
        boolean road=f.gulf!=null&&a.previous==PAUSE;
        if(road){
            text(f.district.title+"    /    AUTO",85,201,28,GOLD);
            text(touch?"DRAG ON THE LEFT":"UP / DOWN   OR   LEFT STICK",85,262,22,MINT);
            text("Line up your cannon with the robots.",85,292,23,IVORY);
            text(touch?"HOLD THE RIGHT SIDE":"CROSS / R2   OR   SPACE",85,361,22,MINT);
            text("Keep firing. Destroy crates and collect gears.",85,391,23,IVORY);
            text(touch?"SWIPE UP ON THE RIGHT":"SQUARE / CIRCLE   OR   SHIFT",85,460,22,MINT);
            text("Jump over barriers and mines.",85,490,23,IVORY);
            text("Three gears upgrade every cannon.",85,557,23,GOLD);
            text("Chain kills to trigger team overdrive.",85,603,22,GREY);
        }else for(int i=0;i<pad.length;i++){
            float y=185+i*44;rect(85,y+13,555,1,0xff474456);
            if(!touch&&i>=1&&i<=4)button(i-1,103,y-8);
            text(touch?touchKeys[i]:pad[i],!touch&&i>=1&&i<=4?134:86,y,22,GOLD);text(i==6?f.hero.special:moves[i],328,y,23,IVORY);
        }
        String[] rows=a.rows();
        text("OPTIONS",724,138,26,IVORY);
        if(a.unlocked()&&a.previous!=PAUSE)text("Cycle suits to switch difficulty",856,137,18,GOLD);
        for(int i=0;i<rows.length;i++){
            int color=a.choice==i?INK:IVORY;
            plate(713,166+i*59,488,53,a.choice==i?GOLD:0xff272b41);
            text(touch&&i==0?"GAMEPAD LAYOUT":rows[i],746,201+i*59,22,color);
            String setting=i==0?(a.legacy?"LEGACY":"STANDARD"):i==1?(a.audio.enabled?"ON":"OFF"):i==2?(a.shake?"ON":"OFF"):"";
            if(i==7)setting=a.crt?"ON":"OFF";
            if(i==5)setting=touch?"EDIT":"TOUCH ONLY";
            if(i==6){
                int n=Integer.bitCount(a.medals)+Integer.bitCount(a.contracts);
                setting=a.unlocked()?(a.expert?"EXPERT  /  ":"ARCADE  /  ")+SUITS[f.suit]:
                        n<3?"LOCKED  "+n+"/3":SUITS[f.suit]+"  "+n+"/36";
            }
            style(22,color,Paint.Align.RIGHT);c.drawText(setting,1169,201+i*59,pen);
        }
        if(road)return;
        text(touch?"PUNCH  x 3":"L2   /   O",86,541,22,GOLD);text("Short combo",328,541,23,IVORY);
        text(touch?"LINK":"R2   /   H",86,585,22,GOLD);text("Family attack",328,585,23,IVORY);
        text(touch?"LINK uses full blue or shared power.":"R2 on full blue or shared power   /   R1 at 50 power",86,620,20,GREY);
        if(touch){
            text("SPECIAL costs 50 power in combat.",86,663,21,IVORY);
            return;
        }
        text("CROSS   /   CHANGE            CIRCLE   /   BACK",87,663,21,IVORY);
    }
    private static final int[] LIGHT_X={53,100,195,213,321,359,473,602,654,738,920,1010};
    private static final int[] LIGHT_Y={65,67,70,137,80,120,143,134,139,144,145,155};
    private static Bitmap glow(){
        Bitmap b=Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888);
        Paint p=new Paint();
        p.setShader(new RadialGradient(48,48,48,0xfffca72e,0x00ff6731,Shader.TileMode.CLAMP));
        new Canvas(b).drawRect(0,0,96,96,p);
        return b;
    }
    private final Bitmap lantern=glow();
    private final Paint light=new Paint(Paint.FILTER_BITMAP_FLAG);
    // Cache the existing Canvas strokes once. These thin ellipses otherwise
    // go through Skia's path atlas repeatedly, even when only their position changes.
    private final Paint filtered=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Rect strokeSrc=new Rect();
    private final Bitmap strokes=strokeCache();
    private static Bitmap strokeCache(){
        Bitmap b=Bitmap.createBitmap(6*160,4*32+2*16,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(b);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);
        for(Hero hero:Hero.ALL){
            float w=76*hero.scale,y=hero.ordinal()*32+16;
            for(int i=0;i<6;i++){
                float x=i*160+80;
                p.setColor(i<4?PLAYER_COLORS[i]:i==4?MINT:GOLD);
                canvas.drawArc(x-w,y-11,x+w,y+12,8,164,false,p);
            }
        }
        p.setStrokeWidth(1.6f);
        for(int t=0;t<22;t++){
            float x=t%11*56+28,y=136+16*(t/11),rx=3+.97f*t;
            p.setColor(Color.argb((22-t)*5,170,213,255));
            canvas.drawOval(x-rx,y-rx*.18f,x+rx,y+rx*.18f,p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x7765e2ff);canvas.drawOval(620,131,676,141,p);
        p.setColor(0x323cdeff);canvas.drawOval(702,135,886,153,p);
        b.prepareToDraw();return b;
    }
    private void stroke(int x,int y,int w,int h,float cx,float cy){
        strokeSrc.set(x,y,x+w,y+h);
        dest.set(cx-w*.5f,cy-h*.5f,cx+w*.5f,cy+h*.5f);
        c.drawBitmap(strokes,strokeSrc,dest,filtered);
    }
    private final float[] drops=new float[39*4];
    private static final String[] NEXT={"NEXT    /    CROSSROADS","NEXT    /    NIGHT BAZAAR","NEXT    /    MARKET ENFORCER"};
    // Two depths of rain and short ripples. Anchor the puddles to the street.
    private void weather(){
        boolean crowded=f.street!=null||f.district==District.RELAY&&(f.players>=3||f.discharge()>=135);
        for(int layer=0;layer<2;layer++){
            int n=0,clock=(f.clock%630)*(7+layer*5);
            float origin=2900-f.scroll*(.7f+layer*.58f);
            for(int i=layer;i<(a.pacing.lighter?28:crowded?54:78);i+=2){
                int t=(clock+i*53)%630;
                float x=(i*367+origin)%1390-t*.105f;
                drops[n++]=x;drops[n++]=12+t;
                drops[n++]=x-2-layer;drops[n++]=23+t+layer*9;
            }
            pen.setStrokeWidth(layer==0?1:1.6f);
            pen.setColor(layer==0?0x32c5ecff:0x48a8d9ff);
            c.drawLines(drops,0,n,pen);
        }
        if(a.pacing.busy)return;
        for(int i=0;i<(a.pacing.lighter?4:crowded?14:28);i++){
            int t=(f.clock+i*17)%51;
            if(t>=22)continue;
            float x=(i*283+2330-f.scroll)%1360-36, y=467+i*61%225;
            stroke(t%11*56,128+t/11*16,56,16,x,y);
        }
        pen.setStyle(Paint.Style.FILL);
    }
    private void streetLights(){
        if(f.foes[0].boss)c.drawColor(f.phaseTwo?0x36b01b36:0x22161961);
        // Anchors measured on a 1080 x 360 reduction of the market panorama.
        boolean lite=a.pacing.lighter||f.street!=null&&f.players>=3;
        for(int i=0;i<LIGHT_X.length;i++){
            float x=LIGHT_X[i]*736/360f-16-f.scroll;
            if(x< -160||x>1440)continue;
            float y=LIGHT_Y[i]*736/360f-8;
            float pulse=(float)Math.sin(f.clock*.048+i*4);
            light.setAlpha((int)(88+pulse*22));
            dest.set(x-90,y-102,x+90,y+102);c.drawBitmap(lantern,null,dest,light);
            if(!lite){
                float floor=484+i%3*12;
                light.setAlpha((int)(45+pulse*10));
                dest.set(x-95,floor-155,x+95,floor+155);c.drawBitmap(lantern,null,dest,light);
            }
        }
        for(int i=0;i<(lite?6:f.street!=null?16:44);i++){
            int t=(f.clock+67*i)%280;
            float x=(i*557+2410-f.scroll*1.14f)%1480-85+14*(float)Math.sin(.028*t+i);
            pen.setColor(Color.argb(Math.min(184,Math.min(t,280-t)*4),255,202,96));
            c.drawCircle(x,454-t*1.35f,1+i%3,pen);
        }
        if(a.shake)weather();
        if(!lite||f.street==null)art.reflection(c,f,null);
        if(!lite)for(Fight.Enemy e:f.foes)if(e.visible())art.reflection(c,f,e);
    }
    private final RadialGradient warm=new RadialGradient(0,0,1,
        new int[]{0x10eab688,0x45ebbd97,0x00f0cfb2},new float[]{0,.76f,1},Shader.TileMode.CLAMP);
    private final RadialGradient cool=new RadialGradient(0,0,1,
        new int[]{0x0cc6e7ef,0x48acddeb,0x00b0eaf2},new float[]{0,.76f,1},Shader.TileMode.CLAMP);
    private void drawRival(Fight.Enemy e){
        art.enemy(c,e,f.clock);
    }
    private void danger(Fight.Enemy e){
        if(e.state!=Fight.WINDUP&&(e.state!=Fight.STRIKE||e.age>16))return;
        boolean shock=e.pattern==Fight.SHOCK,rush=e.pattern==Fight.RUSH;
        float progress=e.state==Fight.WINDUP?e.age/(float)e.wind:1;
        boolean ice=e.pattern==Fight.FROST||e.pattern==Fight.CHILL||e.duet;
        float r=shock?Fight.SHOCK_RANGE:(rush?Math.abs(e.end-e.launch)+140:e.reach())*.5f;
        float h=shock?Fight.SHOCK_DEPTH:rush?Fight.RUSH_DEPTH:e.depth();
        float alpha=e.state==Fight.STRIKE?Math.min(1,(16-e.age)/8f):Math.min(1,progress*4);
        if(e.duet){
            pen.setStrokeWidth(4);pen.setColor(0x59a7def4);pen.setAlpha((int)(80*alpha));
            for(int i=-1;i<=1;i++)c.drawLine(e.x,e.y,e.x+e.face*r*2,e.y+r*.4f*i,pen);
        }
        c.save();c.translate((rush?e.launch:e.x)+(shock?0:e.face*r),e.y);
        c.save();c.scale(r,h);
        pen.setShader(ice?cool:warm);pen.setAlpha((int)(225*alpha));c.drawCircle(0,0,1,pen);
        pen.setShader(null);c.restore();
        pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(1.65f);
        pen.setColor(ice?0xffd3eff5:0xffffdbc1);pen.setAlpha((int)((66+68*progress)*alpha));
        c.drawArc(-r*.93f,-h*.93f,r*.93f,h*.93f,90-180*progress,360*progress,false,pen);
        pen.setAlpha(255);pen.setStyle(Paint.Style.FILL);c.restore();
    }
    private final EnergyArt energy=new EnergyArt();
    private void special(Fight f){
        energy.attack(c,f,a.shake&&!a.pacing.busy&&(f.lead.street==null||f.lead.players<=2));
    }
    private void guard(Fight f){
        float x=f.x+f.face*28*f.hero.scale,y=f.y-108*f.hero.scale;
        float radius=91*f.hero.scale;
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeWidth(f.parry>0?6:3);
        pen.setColor(f.parry>0?GOLD:MINT);
        pen.setAlpha(f.parry>0?244:156);
        c.drawArc(x-radius,y-radius,x+radius,y+radius,f.face>0?-65:115,130,false,pen);
        pen.setStyle(Paint.Style.FILL);
    }
    private final Rect trainWindow=new Rect(0,187,705,443);
    private final Paint atmosphere=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private void environment(){
        int t=f.clock;
        float offset=-f.scroll-16;
        if(f.district==District.TRANSIT){
            // Source a passing carriage only from the station painting.
            float x=(t*4)%1880-755;
            if(x>0)return;
            c.save();c.translate(offset,0);c.clipRect(0,183,691,431);
            dest.set(x,182,x+705,442);c.drawBitmap(art.street,trainWindow,dest,atmosphere);
            for(int j=0;j<6;j++)rect(x+26+j*111,313,68,2,0x89ffd8ae);
            c.restore();
        }else if(f.district==District.HARBOR){
            for(int i=0;i<22;i++){
                float x=offset+698+i*31+(float)Math.sin(t*.043+i)*18;
                rect(x,367+i%7*8,12+8*(i%4),1.8f,i%3==0?0x64ffdd9c:0x6a75def3);
            }
            float x=offset+572,hook=x+21*(float)Math.sin(t*.021);
            float y=232+12*(float)Math.cos(t*.031);
            atmosphere.setStrokeWidth(3);atmosphere.setColor(0xe6092336);
            c.drawLine(x,139,hook,y,atmosphere);c.drawCircle(hook,y,8,atmosphere);
            c.drawLine(hook,y,hook,y+17,atmosphere);
            if(t%95<54)blasts.glow(c,hook,y,16,158);
        }else if(f.district==District.RELAY){
            float strength=MarketMotion.pulse(f.discharge(),146,201,232);
            for(int j=0;j<4;j++){
                float x=offset+(j<2?211+j*106:1869+(j-2)*106);
                if(x< -110||x>1390)continue;
                atmosphere.setColor(0x7765e2ff);atmosphere.setStrokeWidth(2);
                float y=177-((t+j*17)%46)*1.8f;
                stroke(618,128,60,16,x,y);
                if(strength>0)blasts.glow(c,x,y,108,(int)(145*strength));
            }
        }else if(f.district==District.PALACE){
            for(int i=-1;i<=1;i+=2){
                float top=offset+1100+i*280,lower=top+(float)Math.sin(t*.016+i)*333;
                path.reset();path.moveTo(top,26);path.lineTo(lower-74,477);path.lineTo(lower+74,477);
                path.close();atmosphere.setColor(i<0?0x16ffc570:0x218cbeff);c.drawPath(path,atmosphere);
            }
        }
    }
    private void districtMotion(){
        if(!a.shake||a.pacing.busy||f.street!=null)return;
        if(f.market()){
            float train=(f.clock*3)%1760-440;
            if(train>242&&train<1090){
                c.save();c.clipRect(685,143,1080,176);
                for(int j=0;j<3;j++){
                    float x=train+j*143;
                    rect(x,149,140,21,0xb81b1e3f);rect(x,168,140,2,0x9fff9171);
                    for(int i=0;i<6;i++)rect(x+8+i*21,152,14,10,0x95ffe2a7);
                }
                c.restore();
            }
        }else if(f.sundae()){
            for(int i=0;i<24;i++){
                int t=(f.clock+i*9)%51;
                float x=(i%2==0?174:1106)+(i%5-2)*t*.68f;
                pen.setColor(0x72bbecff);c.drawCircle(x,352-t*(5.7f-.112f*t),2+i%2,pen);
                if(!a.pacing.lighter){
                    pen.setColor(0x98f4fbff);
                    c.drawCircle((i*127+12*(float)Math.sin(f.clock*.017+i))%1290,
                        (f.clock*(.51f+(i%3)*.22f)+i*81)%492,1.5f+i%2,pen);
                }
            }
        }else environment();
    }
    private void pickups(){
        if(f.travel||f.transition!=0)return;
        if(f.coin){
            float y=f.coinY-33+(a.shake?4*(float)Math.sin(f.clock*.10):0);
            pen.setColor(0x4affca47);c.drawCircle(f.coinX,y,23,pen);
            art.gulf.pickup(c,Gulf.COIN,f.coinX,y,43);
        }
        float x=f.tableX,y=f.tableY;
        if(f.tableLife>0&&!f.market()){
            // A lit rail that can be smashed with a kick or a thrown robot.
            art.shadow(c,x,y,78);
            int led=f.district==District.PALACE?0xffec81db:f.district==District.RELAY?GOLD:MINT;
            for(int j=-1;j<=1;j+=2){
                float leg=x+57*j;
                rect(leg-7,y-62,14,59,0xff161d36);rect(leg-4,y-57,6,45,0xff728093);
                rect(leg-17,y-8,34,7,0xff303b56);rect(leg-14,y-8,28,2,led);
            }
            plate(x-78,y-69,156,43,0xff13152a);plate(x-75,y-66,150,35,0xff354665);
            rect(x-69,y-63,137,3,led);rect(x-68,y-38,135,3,0xff192238);
            for(int j=0;j<6;j++)if(f.tableLife>1||j!=2&&j!=3)
                plate(x-66+j*23,y-56,13,14,led);
        }else if(f.tableLife>0){
            int tableState=c.save();
            if(f.street!=null)StreetArt.baseline(c,x,f.street.pitch(x,y)*.18f);
            art.shadow(c,x,y,74);
            for(int j=-1;j<=1;j+=2){rect(x+j*48-5,y-44,11,43,0xff3b222a);rect(x+j*48-4,y-43,3,40,0xffac6040);}
            plate(x-74,y-60,148,20,f.street==null?0xffd98445:0xff744130);
            rect(x-63,y-46,125,10,f.street==null?0xff6f3130:0xff44232a);
            rect(x-61,y-48,121,3,f.street==null?0xffffc676:0xffb06e45);
            if(f.street!=null){
                rect(x-61,y-57,112,2,0xff90543c);
                rect(x-36,y-53,90,2,0xff532e29);
                for(int j=-1;j<=1;j+=2)rect(x+j*49-5,y-46,12,9,0xff292031);
            }
            if(f.tableLife==1)plate(x-11,y-60,23,24,0xff392632);
            for(int j=0;j<f.tableLife;j++)rect(x-48+j*72,y-43,23,3,f.street==null?GOLD:0xffc08658);
            c.restoreToCount(tableState);
        }else if(f.tableDrop){
            pen.setColor(0xd1223749);c.drawCircle(x,y-31,17,pen);
            rect(x-9,y-33,18,4,MINT);rect(x-2,y-40,4,18,MINT);
        }
        if(f.tableFx>0&&a.shake)for(int i=0;i<9;i++){
            float t=22-f.tableFx;
            rect(x+(i-4)*t*1.45f,y-48-t*(6+i%4-.52f*t),10,5,0xe5f6aa70);
        }
    }
    private void scene(){
        if(f.district==District.MARKET){
            if(!a.pacing.busy)streetLights();
            else{
                if(f.foes[0].boss)c.drawColor(f.phaseTwo?0x36b01b36:0x22161961);
                if(a.shake)weather();
            }
        }
        if(f.district==District.RELAY){
            if(a.shake&&!a.pacing.busy)weather();
            if(!f.travel&&f.transition==0&&f.discharge()>=151&&f.discharge()<223){
                boolean flash=f.discharge()>=210;
                float y=f.liveRail();
                // Two compact texture strips are ready before the first discharge.
                c.drawBitmap(art.rails[flash?1:0],0,y-36,null);
                plate(577,y-14,126,28,GLASS);center(flash?"LIVE":"MOVE",640,y+6,17,IVORY);
            }
        }
        districtMotion();
        if(f.street!=null&&!f.travel)art.bazaar.scene(c,f.street,a.shake,a.pacing.busy);
        if(f.sundae()&&!a.pacing.busy){
            for(int i=0;i<f.players;i++)art.reflection(c,f.team[i],null);
            for(Fight.Enemy e:f.foes)if(e.visible())art.reflection(c,f,e);
        }
        for(Fight.Enemy e:f.foes)if(e.hp>0)danger(e);
        if(f.bossWave()&&f.rest>52&&!f.practice&&!f.enhanced()){
            float t=Fight.clamp((90-f.rest)/13f,0,1);
            float extent=390*(1-(1-t)*(1-t));
            rect(640-extent,194,2*extent,60,GLASS);
            rect(640-extent,191,2*extent,3,GOLD);
            if(t>.7f)center(f.district.names[2],640,236,34,GOLD);
        }
        if(f.enhanced()&&f.travel)rect(0,f.sundae()?594:Fight.FORK-1,1280,2,0x66ffffff);
        pickups();
        if(f.showCrate())art.encore.crate(c,f);
        if(f.prize>0&&!f.travel&&f.transition==0){
            float y=f.crateY-43+4*(float)Math.sin(f.clock*.11);
            pen.setColor(0xd5223b4b);c.drawCircle(f.crateX,y,18,pen);
            art.gulf.pickup(c,Gulf.REPAIR,f.crateX,y,39);
        }
        if(f.skate>0){
            pen.setColor(0x3c9fe7ff);pen.setAlpha(Math.min(65,f.skate*4));
            c.drawOval(f.frostX-158,f.frostY-51,f.frostX+158,f.frostY+51,pen);
            for(int i=-2;i<=2;i++)rect(f.frostX-88+24*i,f.frostY+15*i,123,2,0x509ee8ff);
        }
        if(f.street==null&&f.cache()&&f.clock%120<32)blasts.shock(c,f.crateX,f.crateY-40,9+f.clock%120,GOLD,1.4f);
        int count=0;
        for(int i=0;i<f.players;i++){
            Fight h=f.team[i];
            if(a.shake&&!a.pacing.lighter){
                int rim=f.sundae()?0x30ffd5b2:f.district==District.PALACE?0x3dc480ff:0x323cdeff;
                pen.setColor(rim);
                float span=92*h.hero.scale-h.z*.14f;
                if(f.district==District.RELAY){
                    strokeSrc.set(700,133,888,155);dest.set(h.x-span-2,h.y-10,h.x+span+2,h.y+11);
                    c.drawBitmap(strokes,strokeSrc,dest,filtered);
                }else c.drawOval(h.x-span,h.y-8,h.x+span,h.y+9,pen);
            }
            art.shadow(c,h.x,h.y,85*h.hero.scale-h.z*.2f);
            int j=count++;
            while(j>0&&order[j-1].y>h.y){order[j]=order[j-1];j--;}
            order[j]=h;
        }
        for(Fight.Enemy e:f.foes)if(e.visible())art.shadow(c,e.x,e.y,84);
        if(f.sundae()&&f.bossWave()){
            Fight.Enemy boss=f.foes[0];
            if(boss.hp>0&&boss.state<Fight.ENTRY)for(int i=0;i<f.players;i++){
                Fight h=f.team[i];
                if(h.health<=0||!Fight.twinRange((boss.x-h.x)*h.face,boss.y-h.y,135))continue;
                // One soft reflection, on the side facing the player.
                pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(3);pen.setColor(0x8596edde);
                c.drawArc(boss.x-103,boss.y-24,boss.x+103,boss.y+24,h.x<boss.x?132:-48,96,false,pen);
                pen.setStyle(Paint.Style.FILL);break;
            }
        }
        int visible=0;
        for(Fight.Enemy e:f.foes)if(e.visible()){
            int j=visible++;
            while(j>0&&rivals[j-1].y>e.y){rivals[j]=rivals[j-1];j--;}
            rivals[j]=e;
        }
        if(f.guestVisible()){
            Fight h=f.helper;
            art.shadow(c,h.x,h.y,72*h.hero.scale);
            if(h.age>7&&h.age<32)special(h);
            art.afterimage(c,h,Math.min(235,Math.min(h.age+1,f.linkTime)*48));
            art.sparks(c,h);
        }
        Breakup end=f.breakup;
        if(end.age>0&&end.age<Breakup.CORE+4){
            c.save();blasts.wreckPose(c,end,a.shake);
            end.shell.age=Math.min(9,end.age/4);
            art.enemy(c,end.shell,f.clock);c.restore();
        }
        int next=0;
        boolean street=f.street!=null&&!f.travel;
        for(int i=0;i<count;i++){
            Fight h=order[i];
            while(next<visible&&rivals[next].y<=h.y){
                if(street)art.bazaar.fenceThrough(c,f.street,rivals[next].y,a.shake);
                drawRival(rivals[next++]);
            }
            if(street)art.bazaar.fenceThrough(c,f.street,h.y,a.shake);
            hero(h);
            if(f.street!=null)art.bazaar.held(c,f.street,h);
        }
        while(next<visible){
            if(street)art.bazaar.fenceThrough(c,f.street,rivals[next].y,a.shake);
            drawRival(rivals[next++]);
        }
        if(street)art.bazaar.fenceThrough(c,f.street,Float.MAX_VALUE,a.shake);
        for(int i=0;i<count;i++){
            Fight h=order[i];art.sparks(c,h);
            if(h.fxTicks>0&&a.shake&&!a.pacing.busy){
                int t=11-h.fxTicks;
                for(int j=0;j<(h.chargedHit?7:4);j++){
                    float x=h.fx+h.face*(t*(3+j%4)+4),y=h.fy+t*(j*2-7+t*.32f);
                    rect(x,y,3+j%3,2,j%2==1?0xd9ffdd97:0xccd1eaff);
                }
                if(h.chargedHit&&t<6)blasts.pool(c,h.fx,h.y,117,76-t*12);
            }
        }
        accents();
        if(f.dropTime>0){
            float x=f.moduleX,y=f.moduleY-46+(a.shake?4*(float)Math.cos(f.clock*.12):0);
            pen.setColor(GLASS);c.drawCircle(x,y,36,pen);
            art.gulf.module(c,f.module(),x,y,60);
            rect(x-32,y+36,64,4,GLASS);rect(x-32,y+36,64*f.dropTime/300f,4,MINT);
        }
        if(!f.solo())locateTeam();
        if(end.age>0){
            if(a.shake&&!a.pacing.busy)blasts.reflection(c,end,f.team,f.players);
            blasts.aftermath(c,end,a.shake&&!a.pacing.busy);
        }
        for(Fight.Enemy e:f.foes)if(e.visible()){
            float height=e.boss?f.district.heights[2]:e.type==3?149:f.district.heights[e.type];
            if(e.boss&&e.hp>0&&e.hp<=e.max*.7f)
                blasts.core(c,e.x,e.y-e.z-height*.54f,height*.077f,e.hp/(float)e.max,f.clock,a.shake&&!a.pacing.busy);
            if(e.boss&&e.hp>0&&e.state==Fight.WINDUP){
                float u=Fight.clamp(e.age/(float)Math.max(1,e.wind),0,1);
                float yy=e.y-height*.55f;
                if(a.shake&&!a.pacing.busy)blasts.glow(c,e.x,yy,46+18*u,(int)(145*u));
                blasts.shock(c,e.x,yy,26-17*u,0x97ffde99,2);
            }
            if(e.hp>0&&e.state<Fight.ENTRY)blasts.damage(c,e.x+e.face*height*.12f,e.y-height*.58f,
                    height*.56f,e.hp/(float)e.max,f.clock,a.shake&&!a.pacing.busy);
            else if(!e.boss&&e.state==Fight.FALL&&e.age<30)
                blasts.fire(c,e.x,e.y-height*.34f,50,e.age,e.type*7,a.shake&&!a.pacing.busy,false);
        }
        if(f.combat()&&!a.pacing.busy)for(Fight.Enemy e:f.foes){
            if(!e.visible()||e.hp*3>e.max||e.state==Fight.ENTRY)continue;
            int tint=f.sundae()?0x9d88eeff:0xa1ffb36d;
            int debris=e.state==Fight.FALL&&e.boss?22:4;
            for(int j=0;j<debris;j++){
                int t=(f.clock+13*j)%37;
                float x=e.x+(j%2==0?-1:1)*(t*(1+j%5)+7);
                float y=e.y-109-t*(6+j%3-t*.22f);
                if(f.sundae()){
                    pen.setColor(tint);c.drawCircle(x,y,2+(j%4),pen);
                }else rect(x,y,4+j%6,3,tint);
            }
        }
        for(int i=0;i<f.players;i++){
            Fight h=f.team[i];
            if(h.counter>0){
                float u=Fight.clamp(h.x,80,1200);
                plate(u-47,h.y+9,94,24,GLASS);center("COUNTER",u,h.y+26,16,MINT);
                rect(u-45,h.y+32,90*h.counter/26f,2,MINT);
            }
        }
        for(Fight.Enemy e:f.foes)if(e.hp>0&&e.broken>0&&e.state!=Fight.WINDUP){
            float y=e.y-206;plate(e.x-44,y-20,88,25,GLASS);center("BREAK",e.x,y,17,GOLD);
            rect(e.x-37,y+5,74*e.broken/120f,2,GOLD);
        }
        for(Fight.Enemy e:f.foes)if(e.ice>0){
            float y=Math.max(248,e.y-(e.boss?309:245));
            plate(e.x-62,y-32,124,42,INK);center("FROZEN",e.x,y-3,22,0xff88efff);
            rect(e.x-48,y+7,96*e.ice/54f,4,0xff88efff);
        }
        for(Fight.Enemy e:f.foes)if(e.hp>0&&e.state==Fight.WINDUP){
            float x=Fight.clamp(e.x,138,1142),y=Math.max(216,e.y-(e.boss?306:260));
            String cue=e.pattern==Fight.RUSH?"DODGE":e.armored?"EVADE":"GUARD";
            if(e.pattern==Fight.SHOCK)cue=e.wind-e.age>Fight.JUMP_CUE?"READY":"JUMP";
            float w=152;
            plate(x-w/2,y,w,42,0xc52a3245);
            if(a.touch.visible)center(cue.equals("DODGE")||cue.equals("EVADE")?"DASH":cue,x,y+30,24,IVORY);
            else if(cue.equals("READY"))center(cue,x,y+30,24,IVORY);
            else{
                button(cue.equals("JUMP")?2:cue.equals("GUARD")?4:3,x-43,y+21);
                center(cue,x+18,y+29,22,IVORY);
            }
            rect(x-w/2,y+42,w,3,INK);rect(x-w/2,y+42,w*e.age/e.wind,3,0xbad5dbe0);
        }
    }
    private final Fight.Enemy[] rivals=new Fight.Enemy[5];
    private final Fight[] order=new Fight[4];
    private void accents(){
        for(Fight.Enemy e:f.foes)if(e.hp>0&&e.state<Fight.ENTRY){
            if(e.role==1&&e.broken==0&&e.state==Fight.READY){
                float sx=e.x+e.face*54;
                pen.setColor(e.pulse>0?0xad9de8fa:0x4b8bd7f1);
                c.drawOval(sx-10,e.y-144,sx+10,e.y-28,pen);
            }
            if(e.role==2&&(e.repair>0||e.pulse>0)){
                float yy=e.y-e.z-135;
                rect(e.x-9,yy,18,5,0xc377edcd);rect(e.x-2,yy-6,5,17,0xc377edcd);
                if(e.pulse>0)blasts.shock(c,e.x,yy,44-e.pulse,MINT,2);
            }
            if(e.disarmed||e.split)blasts.damage(c,e.x-48*e.face,e.y-165,88,.12f,f.clock,a.shake&&!a.pacing.busy);
        }
        for(int i=0;i<f.players;i++){
            Fight h=f.team[i];
            if(h.capacitor>0)for(int j=0;j<h.capacitor;j++)
                rect(h.x-17+j*12,h.y+5,9,4,0xcf88dcff);
        }
        if(f.shards>0)for(int j=0;j<10;j++){
            int t=20-f.shards;
            float x=f.shardX+(j%2==0?1:-1)*t*(j%5+3),y=f.shardY+(j%5-4)*t*2+t*t*.36f;
            rect(x,y,5,9,0xa3cffaff);
        }
        if(!a.shake||a.pacing.busy)return;
        if(f.duoTime>0&&f.linkTime>0&&f.partner!=null){
            Fight left=f.team[f.linkStarter],right=f.partner;
            float x=(left.x+right.x)*.5f,y=(left.y+right.y)*.5f-96;
            int t=38-f.duoTime,id=f.duo;
            if(f.street==null&&(id==3||id==5||id==9))blasts.shock(c,x,y,t*5,0x85ffc183,3);
            if(f.street==null&&(id==3||id==6||id==10))blasts.shock(c,x,y,15+(t*8)%160,0x85a9deff,3);
            if(id==5||id==6||id==12)for(int k=0;k<6;k++){
                float theta=k*1.047f+t*.068f;
                rect(x+t*4*(float)Math.cos(theta),y+t*3*(float)Math.sin(theta),5,12,0xbcdefaff);
            }
            if(id==9||id==10||id==12)Art.arc(c,pen,left.x,left.y-96,right.x,right.y-96,Math.min(10,f.duoTime));
        }
        Fight h=f.finisher;int t=f.breakup.age;
        if(h==null||t<=9||t>=48)return;
        float x=f.breakup.x,y=f.breakup.y;
        if(h.hero==Hero.ESSA)blasts.shock(c,x,y+58,(t-8)*6,0x92ffb06b,4);
        else if(h.hero==Hero.ADAM){
            blasts.glow(c,x,y,149,(48-t)*4);
            blasts.shock(c,x,y,6*t,0x9681bdff,3);
        }else if(h.hero==Hero.SHAIKHA){
            for(int i=-4;i<=4;i++)rect(x+i*39,y-127+(t*7+19*i)%199,4,33,0xb6baf5ff);
        }else Art.arc(c,pen,h.x,h.y-91,x,y,Math.min(11,48-t));
    }
    // Resolve collisions in tag space only. Labels keep their stable seat order
    // when two heroes cross, even during grabs or a linked strike.
    private final float[] tagX=new float[4],tagY=new float[4];
    private void locateTeam(){
        for(int i=0;i<f.players;i++){
            Fight h=f.team[i];
            if(h.health<=0)continue;
            float x=h.x,y=Math.min(648,h.y+27);
            for(int attempt=0;attempt<5;attempt++){
                boolean clear=true;
                for(int j=0;j<i;j++)if(f.team[j].health>0&&Math.abs(tagX[j]-x)<49&&Math.abs(tagY[j]-y)<27){clear=false;break;}
                if(clear)break;
                x=Fight.clamp(h.x+(attempt%2==0?1:-1)*(1+attempt/2)*50,47,1233);
            }
            tagX[i]=x;tagY[i]=y;
            int color=PLAYER_COLORS[i];
            if(Math.abs(x-h.x)>24){pen.setColor(color);pen.setStrokeWidth(2);c.drawLine(h.x,h.y,x,y-14,pen);}
            plate(x-21,y-19,42,24,GLASS);center(SEATS[i],x,y,17,color);
            if(h.boost>0)rect(x-19,y+4,38*Math.min(1,h.boost/(f.carry==Fight.POWER?240f:135f)),3,GOLD);
        }
    }
    private void hero(Fight h){
        int seat=0;while(f.team[seat]!=h)seat++;
        int color=f.solo()?(h.power==100?GOLD:MINT):PLAYER_COLORS[seat];
        if(h.health>0){
            int column=f.solo()?(h.power==100?5:4):seat;
            stroke(column*160,h.hero.ordinal()*32,160,32,h.x,h.y);
            if(!f.solo()){
                if(f.players<=2&&h.chain>1&&h.comboTime>22){
                    float cy=h.y-211*h.hero.scale-h.z-17;
                    plate(h.x-36,cy-20,72,26,GLASS);
                    text("×",h.x-21,cy,20,color);
                    number(h.chain,h.chain>9?2:1,h.x+16,cy,20,IVORY,Paint.Align.RIGHT);
                }
            }
        }
        if(h.action==Fight.BURST&&h.age>=6&&h.age<(h.linked?32:25))special(h);
        if(a.shake&&!a.pacing.busy&&(h.action==Fight.DASH||h.blitz||h.action==Fight.BURST&&!h.linked&&(h.hero==Hero.SULAIMAN||h.hero==Hero.ADAM))&&h.age<13){
            for(int j=a.pacing.lighter||f.street!=null&&f.players>=3?1:3;j>0;j--){
                c.save();c.translate(-j*(h.action==Fight.DASH?h.dashX:h.face)*18,h.action==Fight.DASH?-j*h.dashY*12:0);
                art.afterimage(c,h,(4-j)*26);c.restore();
            }
        }
        boolean overlap=false;
        if(!f.solo())for(int i=0;i<f.players;i++){
            Fight other=f.team[i];
            if(other!=h&&other.health>0&&(other.y<h.y||other.y==h.y&&i<seat)
               &&Math.abs(h.x-other.x)<83&&h.y-other.y<80)overlap=true;
        }
        float lean=a.shake?MarketMotion.lean(h)*h.face:0;
        float plant=h.plantWeight();
        if(lean!=0||plant>0){
            c.save();
            if(plant>0)c.translate((h.plantX-h.x)*plant,(h.plantY-h.y)*plant);
            if(lean!=0)c.rotate(lean,h.x,h.y-h.z);
        }
        if(overlap)art.afterimage(c,h,172);else art.fighter(c,h);
        if(lean!=0||plant>0)c.restore();
        if(h.arcTicks>0)Art.arc(c,pen,h.arcX,h.arcY,h.arcEndX,h.arcEndY,h.arcTicks);
        if(h.hero==Hero.ADAM&&h.charge>0)for(int i=0;i<4;i++)
            rect(h.x-22+i*11,h.y-4,9,4,i<h.charge?GOLD:INK);
        if(h.aid>0||h.boost>0&&f.solo()){
            float y=h.y-h.z-236*h.hero.scale;
            plate(h.x-57,y-23,114,30,GLASS);
            center(h.aid>0?"RESCUE":"POWER UP",h.x,y,17,h.aid>0?MINT:GOLD);
            rect(h.x-50,y+4,100*(h.aid>0?h.aid/54f:Math.min(1,h.boost/(f.carry==Fight.POWER?240f:135f))),4,h.aid>0?MINT:GOLD);
        }
        if(h.action==Fight.BLOCK)guard(h);
    }
    private final float[] ticks=new float[36];
    private void bar(float x,float y,float w,float h,int value,int trail,int max,int color){
        rect(x-2,y-2,w+4,h+4,INK);
        if(value<max)rect(x+w*value/max,y,w*(max-value)/max,h,0xff383950);
        if(trail>value)rect(x,y,w*trail/max,h,IVORY);
        rect(x,y,w*value/max,h,color);rect(x,y,w*value/max,3,0x62ffffff);
        for(int i=1,n=0;i<10;i++){
            float px=x+w*i/10+1;
            ticks[n++]=px;ticks[n++]=y;ticks[n++]=px;ticks[n++]=y+h;
        }
        pen.setStrokeWidth(2);pen.setColor(0x870a0b19);c.drawLines(ticks,pen);
    }
    private void badge(float x,float y,float side,int color,int type){
        badge(x,y,side,color,type,f.hero);
    }
    private void badge(float x,float y,float side,int color,int type,Hero current){
        float edge=side-10;
        rect(x-3,y-3,side+6,side+6,INK);
        rect(x,y,side,side,color);
        rect(x+3,y+3,side-6,side-6,0xff18182c);
        rect(x+3,y+3,side-6,side-6,0x46000000|(color&0xffffff));
        plate(x+6,y+4,edge*.47f,edge+2,0x28ffffff);
        dest.set(x+3,y+3,x+side-3,y+side-3);
        if(type<0)art.portrait(c,current,dest);else art.portrait(c,type,dest);
        rect(x,y,side,2,0x84ffffff);
    }
    private void rival(Fight.Enemy e,float y){
        boolean boss=e.boss,attacking=e.state==Fight.WINDUP;
        int accent=attacking?GOLD:e.ice>0?0xff88efff:boss?0xffff883d:e.type==1?0xffffba43:RED;
        float side=boss?100:64,x=boss?806:856,w=boss?274:260;
        plate(x-22,y,1232-x,side,GLASS);
        badge(1216-side,y,side,accent,e.type);
        if(boss){
            text(e.exposed>0?"CORE OPEN   /   STRIKE":f.enhanced()?(Sundae.phase(e)==3?"PHASE 3   /   CORE":Sundae.phase(e)==2?(f.sundae()?(e.split?"PHASE 2   /   SOLO":"PHASE 2   /   DUET"):"PHASE 2   /   SURGE"):"PHASE 1") : f.phaseTwo?"BOSS   /   PHASE  2":"BOSS",x,y+24,19,accent);
            text(f.district.names[e.type],x,y+53,f.district==District.RELAY?21:25,IVORY);
        }else text(f.district.names[e.type],x,y+28,23,IVORY);
        number(e.hp,e.hp>=1000?4:3,x+w,y+(boss?52:28),23,accent,Paint.Align.RIGHT);
        bar(x,y+(boss?66:38),w,boss?20:14,e.hp,e.trail,e.max,attacking?GOLD:RED);
        if(boss&&f.enhanced())for(int i=1;i<=2;i++)rect(x+w*i/3-2,y+63,4,26,IVORY);

    }
    private static final int[] BUTTONS={0xffff93d1,0xff59ffcc,0xff80c6ff,0xffff7167};
    private void button(int key,float x,float y){
        pen.setColor(INK);
        if(key>=4){
            c.drawRoundRect(x-20,y-15,x+20,y+15,6,6,pen);
            center(key==4?"L1":"R1",x,y+7,20,IVORY);
            return;
        }
        c.drawCircle(x,y,17,pen);
        pen.setColor(BUTTONS[key]);pen.setStrokeWidth(3.2f);pen.setStyle(Paint.Style.STROKE);
        if(key==0)c.drawRect(x-8,y-8,x+8,y+8,pen);
        if(key==1){
            path.rewind();path.moveTo(x,y-10);path.lineTo(x+10,y+8);path.lineTo(x-10,y+8);path.close();c.drawPath(path,pen);
        }
        if(key==2){c.drawLine(x-7,y-7,x+7,y+7,pen);c.drawLine(x+7,y-7,x-7,y+7,pen);}
        if(key==3)c.drawCircle(x,y,9,pen);
        pen.setStyle(Paint.Style.FILL);
    }
    private void hint(int key,float x,String label){
        button(key,x,664);text(label,x+28,672,22,IVORY);
    }
    private void route(float x,float y,float span){
        if(f.sundae())span*=.5f;
        for(int i=0;i<f.district.waves();i++){
            float left=x+i*span;
            boolean done=i<f.wave||i==f.wave&&(f.transition>0||f.travel||f.won);
            int color=done?MINT:i==f.wave?GOLD:0xff545974;
            if(i<f.district.waves()-1){
                rect(left,y-2,span,4,0xff545974);
                float part=i<f.wave?1:i==f.wave&&f.travel?f.progress():0;
                rect(left,y-2,span*part,4,MINT);
            }
            c.save();c.rotate(45,left,y);
            rect(left-8,y-8,16,16,INK);
            rect(left-6,y-6,12,12,color);
            if(i==f.wave&&!done)rect(left-2,y-2,4,4,INK);
            c.restore();
        }
    }
    private void fork(){
        plate(369,167,542,86,GLASS);
        center(f.sundae()?Sundae.NAMES[f.wave+1]:NEXT[f.wave],640,201,26,GOLD);
        center("Move right in the lane you want",640,234,22,IVORY);

        float x=f.x>830?78:900;
        if(a.touch.visible)x=f.x>830?320:665;
        for(int i=0;i<2;i++){
            boolean on=f.upperLane()==(i==0);
            float y=f.sundae()?504+106*i:429+126*i;
            int accent=i==0?GOLD:MINT;
            plate(x,y,295,62,on?accent:GLASS);
            String reward=f.laneLabel(i==0);
            text(reward,x+28,y+41,29,on?INK:IVORY);
            for(int j=0;j<2;j++){
                float start=x+218+j*20+(on?4*(float)Math.sin(f.clock*.19):0);
                path.rewind();path.moveTo(start,y+17);path.lineTo(start+14,y+31);path.lineTo(start,y+45);
                pen.setColor(on?INK:accent);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(6);c.drawPath(path,pen);pen.setStyle(Paint.Style.FILL);
            }
        }
    }
    // Portraits, plates and seat names are constant for one selected team.
    // Keep the mutable gauges, scores and combo notices outside the list.
    private Bitmap seatLabels;
    private void labels(){
        for(int i=0;i<f.players;i++){
            Fight h=f.team[i];
            boolean multi=!f.solo();
            float x=64+(i/2)*210,y=39+(i%2)*73,w=multi?120:268,side=multi?60:83;
            int col=multi?PLAYER_COLORS[i]:h.hero.color;
            plate(x+15,y,w+side+12,side,GLASS);
            badge(x,y,side,col,-1,h.hero);
            text(multi?SEATS[i]:h.hero.name(),x+side+10,y+(multi?19:25),multi?18:24,col);
        }
    }
    // A small, immutable team strip avoids uploading the full 1672x941
    // roster texture and allocating an offscreen GPU layer at HUD reveal.
    private void prepareSeats(){
        if(seatLabels!=null)return;
        Bitmap strip=Bitmap.createBitmap(500,184,Bitmap.Config.ARGB_8888);
        Canvas parent=c;c=new Canvas(strip);
        try{labels();}finally{c=parent;}
        strip.prepareToDraw();
        seatLabels=strip;
    }
    private void relayLabels(){
        prepareSeats();
        c.drawBitmap(seatLabels,0,0,null);
    }
    private void hud(){
        if((f.district==District.RELAY||f.street!=null)&&c.isHardwareAccelerated()&&android.os.Build.VERSION.SDK_INT>=29)
            relayLabels();
        else labels();
        for(int i=0;i<f.players;i++){
            Fight h=f.team[i];
            boolean multi=!f.solo();
            float x=64+(i/2)*210,y=39+(i%2)*73,w=multi?120:268,side=multi?60:83;
            float bx=x+side+10;
            int hp=h.health;
            number(hp,hp>99?3:hp>9?2:1,bx+w,y+(multi?19:25),multi?18:24,IVORY,Paint.Align.RIGHT);
            int life=hp<=h.hero.hp/4?RED:MINT;
            if(life==RED&&hp>0&&a.shake&&f.clock%42<12)life=GOLD;
            bar(bx,y+(multi?25:32),w,multi?12:17,hp,h.healthTrail,h.hero.hp,life);
            bar(bx,y+(multi?42:55),multi?w:w-85,8,h.power,0,100,GOLD);
            if(f.combat()){
                float meter=multi?w:w-85;
                rect(bx,y+(multi?53:68),meter,4,0xff354057);
                rect(bx,y+(multi?53:68),meter*h.sync/100,4,0xff87cff3);
            }
            if(multi&&f.players>2&&h.chain>1&&h.comboTime>0){
                text("×",bx+w-76,y+19,16,GOLD);
                number(h.chain,h.chain>9?2:1,bx+w-44,y+19,16,GOLD,Paint.Align.RIGHT);
            }
            if(!multi)text(h.sync==100?(a.touch.visible?"LINK":"R2 LINK"):h.power>=h.specialCost()?(a.touch.visible?"SPECIAL":"R1 GO"):"POWER",bx+w-72,y+70,18,h.sync==100?MINT:h.power>=h.specialCost()?GOLD:GREY);
        }
        if(f.bonusTicks>0&&f.solo()){
            plate(69,141,211,41,MINT);center(f.bonus,174,169,22,INK);
        }
        c.save();
        if(a.touch.visible&&a.touch.inlinePause)c.scale(.69f,1,767,38);
        plate(513,38,254,79,GLASS);
        if(f.practice||f.bossPractice)center("TRAINING",640,79,24,GOLD);
        else{
            number(f.score,7,640,79,32,IVORY,Paint.Align.CENTER);
            route(550,100,60);
        }
        c.restore();
        int row=0;
        for(Fight.Enemy e:f.foes)if(e.hp>0){
            if(row<3||e.boss)rival(e,39+row*72);
            else{
                float x=942+(row-3)*145;
                badge(x,255,42,e.ice>0?MINT:GOLD,e.type);
                bar(x+46,271,80,10,e.hp,e.trail,e.max,RED);
            }
            row++;
        }
        if(f.travel){
            if(f.enhanced()){fork();return;}
            float go=1038+(float)Math.sin(a.animation*.15)*8;
            plate(go,187,164,58,GOLD);text("GO  >>",go+27,229,36,INK);
            center("MOVE RIGHT TO CONTINUE",640,672,23,IVORY);
            return;
        }
        boolean warning=false;
        for(Fight.Enemy e:f.foes)if(e.state==Fight.WINDUP)warning=true;
        if(f.street!=null&&f.street.messageAge>0&&!warning&&f.linkTime==0&&f.transition==0&&a.reveal==0){
            int span=f.street.message.length()>36?280:192;
            plate(640-span,157,span*2,31,0xd1101222);center(f.street.message,640,179,17,IVORY);
        }else if(f.noticeTicks>0&&!warning&&(!f.practice||f.linkTime>0||f.chain>0)&&f.linkTime==0){
            String msg=f.notice;
            if(a.touch.visible){
                if(msg.startsWith("L2"))msg="TAP PUNCH  x 3";
                if(msg.startsWith("R2"))msg=f.solo()?"LINK  /  FULL POWER NEEDED":"LINK  /  TWO HEROES WITH 50 POWER";
            }
            plate(418,151,409,46,GLASS);center(msg,622,182,21,GOLD);
        }
        if(f.chain>1&&f.bonusTicks==0&&f.solo()){
            plate(66,154,177,54,GLASS);number(f.chain,f.chain>99?3:2,158,193,38+Math.max(0,f.comboTime-68),GOLD,Paint.Align.RIGHT);
            text("HITS",170,190,21,IVORY);rect(72,204,155*f.comboTime/75,4,MINT);
        }
        if(f.transition>0)return;
        if(a.touch.visible){
            if(f.linkTime>0)center("FAMILY FORCE",570,664,23,GOLD);
            return;
        }
        if(f.practice&&f.linkTime==0){
            plate(192,641,896,46,GLASS);
            center("L2   SHORT COMBO           R1   SPECIAL           R2   FAMILY ATTACK",640,672,22,IVORY);
        }else if(f.linkTime>0){
            center(f.noticeTicks>0?f.notice:"F A M I L Y   F O R C E",640,663,28,GOLD);
        }else if(f.linkReady()){
            plate(376,640,528,45,GLASS);center(f.solo()&&f.power>=f.specialCost()?"R1   SPECIAL        /        R2   FAMILY ATTACK":"R2    FAMILY ATTACK READY",640,671,22,GOLD);
        }
    }
    private void challenge(){
        float enter=a.shake?Math.min(1,(85-a.reveal)/15f):1;
        float extent=440*enter;
        rect(640-extent,222,extent*2,146,GLASS);rect(640-extent,219,extent*2,4,GOLD);
        if(enter<1)return;
        if(f.gulf!=null){
            float arrival=a.shake?Math.max(0,1-(84-a.reveal)/38f):0;
            c.save();c.translate(954+(f.gulf.route==0?190:72)*arrival,508+(f.gulf.route==2?-160:78)*arrival);
            c.rotate((f.gulf.route==2?-18:6)*arrival);
            c.scale(.71f,.71f);
            art.gulf.target(c,0,0,f.gulf.route);c.restore();
        }
        center("BOSS    /    0"+(a.stage+1),640,254,21,MINT);
        center(f.district.names[2],640,309,46,IVORY);
        center(f.district==District.OCEAN?"TURRETS    /    HULL    /    WAVE SHOT":
            f.district==District.SKY?"ENGINES    /    SHIELD    /    CLIMB + FIRE":
            f.gulf!=null?"CANNONS    /    CORE    /    JUMP SHOT":
            f.sundae()?"HIT BOTH HEADS   /   BREAK THE ICE":"DODGE THE RUSH   /   JUMP THE SHOCKWAVE",640,346,21,GOLD);
    }
    private void shadeBriefing(){
        c.drawColor(0x65080e21);gradient(shade);
        plate(57,116,682,421,0xe3091023);rect(90,143,7,357,GOLD);
        text("0"+(a.stage+1)+"     /     "+f.district.title,124,202,29,MINT);
    }
    private static final String[] BRIDGE={
        "The city calls for help.","The power trail leads to the ice palace.",
        "The convoy is escaping. Take the wheel.","Leave the cars at the station gates.",
        "Follow the night train to the docks.","Board the fleet. Clear the shipping lane.",
        "The storm signal comes from the roof.","The relay has opened the palace gates.",
        "The last fortress is airborne. Scramble!"};
    private void connection(){
        int age=a.screenAge;
        float t=Math.min(1,age/42f);
        int from=a.stage-1;
        rect(0,0,1280,720,0xff081127);
        float cut=1140-1000*t*t*(3-2*t);
        for(int i=0;i<2;i++){
            c.save();c.clipRect(i==0?0:cut,98,i==0?cut:1280,478);
            float pan=90*t;
            dest.set(-pan,98,1440-pan,578);
            c.drawBitmap(art.previews[from+i],null,dest,art.paint);
            c.restore();
        }
        rect(cut-2,98,4,380,GOLD);
        text(District.ALL[from].mini,77,65,26,GREY);
        text(f.district.mini,72,551,47,IVORY);text(BRIDGE[a.stage],75,606,30,MINT);
        float x=80+1116*t;
        rect(81,650,1116,3,0xff354b67);rect(81,650,1116*t,3,GOLD);
        plate(x-6,645,13,13,GOLD);
        if(f.gulf!=null){
            c.save();c.translate(110*t-190,-34);
            art.gulf.preview(c,f.hero.ordinal()+4*f.district.route());c.restore();
        }
    }
    private void handoff(){
        if(f.carry==0)return;
        int color=f.team[f.sourceSeat].hero.color;
        plate(844,19,386,59,GLASS);rect(845,24,4,49,color);
        art.gulf.module(c,f.carry,890,49,49);
        text(Fight.DELIVERY[f.carry],930,58,25,color);
    }
    private void intro(){
        if(a.bridge&&a.shake&&a.stage>0&&a.screenAge<62){connection();handoff();return;}
        handoff();
        if(a.continuing){
            plate(252,258,776,155,GLASS);
            center("CHECKPOINT    /    "+f.district.title,640,314,32,MINT);
            center(f.bossWave()?f.district.names[2]:"WAVE  "+(f.wave+1),640,378,44,IVORY);
            center(a.touch.visible?"TAP TO SKIP":"CROSS   /   SKIP",640,661,21,GOLD);
            return;
        }
        if(f.enhanced()||f.gulf!=null){
            final int part=Math.min(2,a.screenAge/90);
            float t=(a.screenAge%90)/90f;
            float x=932+(a.shake?95*(1-t)*(1-t):0);
            String title=part==0?"INCOMING SIGNAL":part==1?"THE TARGET":"MOVE OUT";
            String line=f.gulf!=null?(part==0?
                (f.gulf.route==1?"The fleet has sealed off the bay.":f.gulf.route==2?"A flying fortress controls the storm.":"A rogue convoy has seized the Gulf bridge."):
                part==1&&f.gulf.route==1?"Ride the wave to hit the upper core.":
                part==1&&f.gulf.route==2?"Break both engines. Climb above the beam.":part==1?
                "Break the guns. Jump to hit the roof.":a.touch.visible?"Drag left to steer. Hold right and flick up.":"Steer up or down. Hold R2. Jump with Square."):
                f.sundae()?(part==0?"The freeze has reached the palace.":part==1?"Two reactor heads. One shared core.":"Close the gap and shatter the ice."):
                (part==0?"The market gates have gone dark.":part==1?"The Enforcer has locked down the streets.":f.street!=null?"Hold Guard by a tool. Guard + Punch throws.":"Clear four ambushes. Free the market.");
            text(title,122,296,49,GOLD);text(line,124,359,24,IVORY);
            text(part==1?f.district.names[2]:f.hero.name(),124,426,29,MINT);
            for(int i=0;i<3;i++){
                rect(125+i*179,470,165,6,0xff364260);
                if(i<=part)rect(125+i*179,470,i==part?165*t:165,6,GOLD);
            }
            int level=f.district.ordinal();
            text("NO FALLS     /     BOSS "+Fight.LIMITS[level]+"s     /     "+Fight.GOALS[level]+" GOLD",126,530,21,GOLD);
            if(part==1&&f.gulf==null)badge(x-141,201,282,GOLD,2);
            else if(part==1)art.gulf.target(c,x,365,f.gulf.route);
            else{
                art.shadow(c,x,585,150);
                art.cast.figure(c,f.hero,part==0?Cast.FRONT:Cast.GUARD,x,585,422,255);
            }
            center(a.touch.visible?"TAP TO SKIP":"CROSS   /   SKIP",640,666,20,IVORY);
            return;
        }
        plate(292,129,696,150,GLASS);center("STAGE   0"+(a.stage+1),640,178,25,MINT);
        center(f.district.title,640,247,55,GOLD);center(a.touch.visible?"TAP TO SKIP":"CROSS   /   SKIP",640,666,20,IVORY);
    }
    private void pause(){
        c.drawColor(0xa3090c1d);plate(311,97,658,512,GLASS);
        center("PAUSED",640,188,60,GOLD);
        center(a.disconnected?"CONTROLLER LOST  /  RECONNECT TO PLAY":f.practice||f.bossPractice?"TRAINING":f.district.title,640,231,23,MINT);
        if(f.enhanced()&&!a.disconnected)center(f.sundae()?Sundae.NAMES[f.wave]:Fight.MARKET_NAMES[f.wave],640,261,20,IVORY);
        menu(426,277,420,68);
        for(int i=0;i<f.players;i++){
            Fight h=f.team[i];
            float left=640-((f.players==1?412:f.players*141)/2f)+141*i;
            badge(left,550,46,f.players==1?h.hero.color:PLAYER_COLORS[i],-1,h.hero);
            if(f.gulf!=null){
                text("HP  "+h.health,left+56,581,20,MINT);
                if(f.players==1)text("CANNON  LV "+f.gulf.level,left+219,581,20,GOLD);
            }else if(f.players==1){
                text("HP   "+h.health+" / "+h.hero.hp,left+65,581,22,MINT);
                text("POWER   "+h.power+" / 100",left+228,581,22,GOLD);
            }else{
                text("HP  "+h.health,left+54,568,16,MINT);
                text("PWR  "+h.power,left+54,590,16,GOLD);
            }
        }
    }
    private void results(){
        c.drawColor(0xc6070819);
        float reveal=a.shake?Math.max(0,1-a.screenAge/18f):0;
        gradient(shade);
        int star=f.mvp();
        Hero hero=f.team[star].hero;
        float base=f.players>2?224:332;
        int pair=f.bestDuo();
        boolean together=f.won&&Integer.bitCount(pair)==2;
        if(together){
            for(int i=0;i<f.players;i++)if((pair&(1<<i))!=0){
                int x=i==Integer.numberOfTrailingZeros(pair)?817:1065;
                art.shadow(c,x,base+73,92);art.cast.figure(c,f.team[i].hero,Cast.WIN,x,base+73,base-20,255);
            }
            center("BEST DUO   /   MVP  "+hero.name(),936,base+116,28,GOLD);
        }else{
        art.shadow(c,936,base+73,122);
        if(f.won&&a.shake){
            float t=Math.min(1,a.screenAge/28f);
            for(int i=0;i<9;i++){
                double theta=i*.698+hero.ordinal()*.47;
                float radius=hero==Hero.ADAM?172:hero==Hero.ESSA?151:186;
                float x=936+radius*t*(float)Math.cos(theta),y=base-82+radius*t*(float)Math.sin(theta);
                pen.setColor(hero.color);pen.setAlpha((int)(176*(1-t)));
                c.drawCircle(x,y,4+5*t,pen);
            }
        }
        float tx=reveal*60,ty=0;
        if(f.won&&a.shake){
            if(hero==Hero.ESSA)ty=-54*reveal*reveal+7*MarketMotion.pulse(a.screenAge,14,18,24);
            if(hero==Hero.SULAIMAN)tx=-270*reveal*reveal;
            if(hero==Hero.ADAM)ty=-52*MarketMotion.pulse(a.screenAge,0,9,20);
            if(hero==Hero.SHAIKHA)ty=38*reveal;
        }
        art.cast.figure(c,hero,f.won?(a.shake&&a.screenAge<14?Cast.GUARD:Cast.WIN):Cast.GUARD,936+tx,base+73+ty,base+15+ty,255);
        center((f.solo()?"":"MVP   /   ")+hero.name(),936,base+116,31,GOLD);
        }
        for(int i=0;i<f.players;i++){
            Fight h=f.team[i];Gulf.Driver d=f.gulf==null?null:f.gulf.team[i];
            float y=base+136+62*i;
            plate(676,y,520,56,GLASS);badge(695,y+4,48,h.hero.color,-1,h.hero);
            text(SEATS[i],760,y+36,20,PLAYER_COLORS[i]);
            text("KO  "+(d==null?h.kills:d.kills),806,y+36,20,IVORY);
            text(d==null?"DODGE  "+h.dodges:"AIR  "+d.airKills,899,y+36,20,MINT);
            text("SAVE  "+(d==null?h.rescues:d.rescues),1043,y+36,20,GOLD);
        }
        text(f.won?(f.market()?"MARKET CLEAR":"STAGE CLEAR"):"TRY AGAIN",84,125,62,f.won?GOLD:IVORY);
        if(!f.market())text(f.district.title,88,61,21,MINT);
        text(a.record?"NEW RECORD":"SCORE",88,176,23,GOLD);
        number(f.score,7,84,244,64,IVORY,Paint.Align.LEFT);
        text(f.bossPractice?"TRAINING    /    UNRANKED":"BEST   "+a.high,90,283,23,GREY);
        if(f.won&&!f.bossPractice){
            plate(493,159,145,121,INK);center("RANK",565,190,22,IVORY);
            center(f.grade(),565,260,76,GOLD);
        }else if(f.gulf!=null)center("LV  "+f.gulf.level,547,227,32,MINT);
        else if(!f.won)center("FOES  "+f.defeated+(f.market()?" / 8":f.sundae()?" / "+f.totalFoes():" / 6"),547,227,25,IVORY);
        rect(86,308,553,3,0x66525e88);
        text(f.gulf!=null?"BEST STREAK":"BEST COMBO",88,350,21,GREY);text(f.bestChain+(f.gulf!=null?" KOs":" HITS"),88,388,29,IVORY);
        text(f.market()?"FLAWLESS":"DEFEATED",294,350,21,GREY);text(f.gulf!=null?Integer.toString(f.defeated):f.market()?f.perfect+" / 4":f.defeated+" / "+f.totalFoes(),294,388,29,MINT);
        text("TIME",496,350,21,GREY);text(f.clock/60+" s",496,388,29,IVORY);
        if(f.won&&!f.practice&&!f.bossPractice){
            int level=f.district.ordinal(),marks=f.medals();
            for(int i=0;i<3;i++){
                int x=89+180*i;boolean earned=(marks&(1<<i))!=0;
                plate(x,399,176,31,earned?0xe14c3a26:GLASS);
                center(i==0?"NO FALLS":i==1?"BOSS "+Fight.LIMITS[level]+"s":"GOLD "+f.relics+"/"+Fight.GOALS[level],x+88,421,19,earned?GOLD:GREY);
            }
        }
        if(f.won&&!f.bossPractice){
            float y=base+156+62*f.players;
            int idx=f.district.ordinal()*4+hero.ordinal();
            text(Fight.CONTRACTS[f.district.ordinal()]+(f.contract()?"   +":""),
                686,y,17,f.contract()?MINT:GREY);
            text("BEST   "+a.records[idx],967,y,17,GOLD);
            Fight h=f.team[star];
            Gulf.Driver d=f.gulf==null?null:f.gulf.team[star];
            text(d==null?"HITS  "+h.hits+"      DAMAGE TAKEN  "+h.damageTaken:
                 "NEAR  "+d.near+"      PERFECT RAMPS  "+d.perfect+"      DAMAGE  "+d.loss,686,y+27,17,IVORY);
        }
        menu(77,439,501,74);
    }
}
