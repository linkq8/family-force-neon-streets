package com.familyforce.essa.tv;

import android.graphics.Rect;

/** Windows in the original native RGBA strips. x, y, width, height. */
final class RelayArt {
    private RelayArt(){}
    private static Rect union(int[][] frames){
        Rect bounds=new Rect();
        for(int[] r:frames)bounds.union(r[0],r[1],r[0]+r[2],r[1]+r[3]);
        return bounds;
    }
    static final int[][] RAIL={{817,284,128,161},{1014,278,142,167},{1209,277,161,168}};
    static final int[][] DOCK={{775,298,156,153},{1015,289,146,159},{1241,273,170,178}};
    static final int[][] PALACE={{796,281,152,172},{1015,281,126,172},{1205,271,175,182}};
    static final int[][] RAILSTRIKE={{784,299,175,136},{989,293,178,142},{1202,294,206,141}};
    static final int[][] DOCKSTRIKE={{725,304,221,137},{984,296,203,145},{1235,289,231,152}};
    static final int[][] PALACESTRIKE={{773,304,188,120},{993,306,167,117},{1201,303,197,120}};
    static final int[][] CARGO={{584,315,230,103},{843,320,132,98},{1007,305,152,114},{1190,301,98,122},{1317,301,131,122},{1468,341,145,79}};
    static final int[][] WEAPONS={{549,313,140,96},{717,318,141,86},{884,314,171,95},{1081,313,163,96},{1270,314,173,95},{1470,317,152,92}};
    static final int[][] AMMO={{582,322,142,81},{753,311,131,100},{921,318,143,88},{1090,323,137,74},{1257,327,159,68},{1451,317,139,89}};
    static final int[][] KITS={{558,313,136,109},{749,305,133,118},{932,309,127,113},{1107,305,126,118},{1285,313,136,109},{1470,320,145,93}};
    static final int[][] IMPACT={{688,320,111,90},{862,318,112,98},{1025,311,123,105},{1197,320,125,91},{1371,347,110,41}};
    static final int[][] SIDE={{572,326,239,81},{842,346,140,61},{1011,319,146,88},{1184,316,83,91},{1299,319,107,88},{1437,360,179,47}};
    static final Rect HITS=union(IMPACT), ICONS=union(KITS);
}
