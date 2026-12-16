package com.familyforce.essa.tv;

import android.content.Context;
import android.graphics.PixelFormat;
import android.content.res.AssetManager;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.FrameLayout;
import java.io.File;

/** Use the production view and decoder on a TV display without installing a package. */
final class IntroProbe {
    private OpeningPlayer view;
    private long begin;
    private void finish(){
        long wall=(System.nanoTime()-begin)/1000000;
        System.out.println("OPENING wallMs="+wall+" size="+view.width+"x"+view.height+
                " display="+view.getWidth()+"x"+view.getHeight()+" hz="+view.getDisplay().getRefreshRate());
        System.out.println("frames="+view.frames+" lastUs="+view.lastUs+" played="+view.played+
                " underruns="+view.starved+" stamps="+view.stamps+" maxSkewMs="+view.maxSkewNs/1e6);
        boolean ok=!view.failed&&view.frames==1260&&view.lastUs==20983333&&view.width==1280&&view.height==720&&
                view.getWidth()==1280&&view.getHeight()==720&&wall<23000&&wall>=20500&&
                view.played==1008000&&view.starved==0&&view.stamps>10&&view.maxSkewNs<100000000L;
        System.out.println("Decoder check "+(ok?"PASS":"FAIL"));
        view.close();
        System.exit(ok?0:1);
    }
    void run(Context ctx,AssetManager assets)throws Exception{
        int type=WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        Context shell=ctx.createPackageContext("com.android.shell",0);
        Display screen=shell.getSystemService(android.hardware.display.DisplayManager.class).getDisplay(0);
        Context window=shell.createWindowContext(screen,type,null);
        WindowManager wm=window.getSystemService(WindowManager.class);
        FrameLayout root=new FrameLayout(window);
        WindowManager.LayoutParams lp=new WindowManager.LayoutParams(-1,-1,type,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED|
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,PixelFormat.OPAQUE);
        lp.packageName=shell.getPackageName();
        lp.setTitle("FFIntroProbe");lp.preferredRefreshRate=60;lp.setFitInsetsTypes(0);
        view=new OpeningPlayer(window,assets,true,this::finish);
        root.addView(view,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
        wm.addView(root,lp);
        begin=System.nanoTime();
        view.open(Uri.fromFile(new File("/sdcard/Movies/ff-opening.mp4")));
        new Handler(Looper.getMainLooper()).postDelayed(()->System.exit(2),30000);
        Looper.loop();
    }
}
