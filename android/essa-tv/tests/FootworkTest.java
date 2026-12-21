package com.familyforce.essa.tv;
import java.util.Locale;
/** Check the actual foot contact, triangle orientation and rigid belt on both sides. */
final class FootworkTest {
    static final int[][][] KEYS={
        {{0,556,310,653,581},{1110,1580,1314,653,581},{548,1160,843,671,615},
            {1640,2172,1876,671,615},{556,1108,836,653,581}},
        {{0,560,331,627,528},{560,1080,833,627,528},{1080,1560,1300,627,528},{1560,2172,1777,627,528},
            {0,564,314,651,567},{564,1100,816,651,567},{1100,1600,1346,651,567},{1600,2172,1842,651,567}},
        {{0,594,379,626,503},{610,1060,846,627,503},{0,618,373,652,553},{1100,1550,1327,651,553},
            {620,1080,861,651,553},{1600,2172,1794,651,553}},
        {{0,594,369,618,480},{610,1060,814,621,480},{0,600,341,664,595},{1100,1540,1322,668,595},
            {620,1080,810,664,595},{1600,2172,1790,668,595}},
        {{0,594,345,645,555},{1140,1620,1358,666,590},{0,566,329,659,590},{610,1060,842,641,555},
            {596,1104,834,659,590},{1620,2172,1846,645,555}}
    };
    static float sample(float[] vertices,float u,float v,int axis){
        float x=u*Footwork.COLS,y=v*Footwork.ROWS;
        int i=(int)x,j=(int)y;
        x-=i;y-=j;
        int a=axis+2*(j*(Footwork.COLS+1)+i),b=a+2,c=a+2*(Footwork.COLS+1),d=c+2;
        if(x+y<=1)return vertices[a]*(1-x-y)+vertices[b]*x+vertices[c]*y;
        return vertices[d]*(x+y-1)+vertices[c]*(1-x)+vertices[b]*(1-y);
    }
    static float area(float[] p,int a,int b,int c){
        return (p[b]-p[a])*(p[c+1]-p[a+1])-(p[b+1]-p[a+1])*(p[c]-p[a]);
    }
    static void mesh(float[] p,int cols,int rows,String name){
        for(int j=0;j<rows;j++)for(int i=0;i<cols;i++){
            int a=2*(j*(cols+1)+i),b=a+2,c=a+2*(cols+1),d=c+2;
            if(!(area(p,a,b,c)>0&&area(p,d,c,b)>0&&area(p,a,b,d)>0&&area(p,a,d,c)>0))
                throw new AssertionError("Folded "+name+" at cell "+i+", "+j);
        }
    }

    public static void main(String[] args){
        for(Hero h:Hero.ALL)for(int face:new int[]{1,-1}){
            int row=h==Hero.SULAIMAN&&face<0?4:h.ordinal();
            int local=row==4?-1:1,mask=0;
            Footwork mesh=new Footwork();
            double worst=0;
            for(int settle=0;settle<4;settle++)for(int n=0;n<1200;n++){
                mesh.settle=settle/4f;
                float phase=n/1200f;
                int key=Footwork.index(h,face,phase);
                mask|=1<<key;
                if(h!=Hero.ESSA&&MarketMotion.heroStep(h,phase,face)!=8+key)
                    throw new AssertionError("walk draw key mismatch "+h+" "+phase);
                if(key==Footwork.index(h,face,(phase+.5f)%1))throw new AssertionError("same opposite key");
                int[] k=KEYS[row][key];
                float scale=211*h.scale/k[4],left=(k[0]-k[2])*scale,width=(k[1]-k[0])*scale;
                mesh.evaluate(h,face,phase,key,left,-k[3]*scale,width,724*scale);
                mesh(mesh.vertices,Footwork.COLS,Footwork.ROWS,h+" "+face+" "+phase+" "+key);
                // Verify every vertex in the rigid waist band and all static rows above it.
                for(int j=0;j<=Footwork.ROWS;j++){
                    float y=(-k[3]+724f*j/Footwork.ROWS)*scale;
                    float height=-y/h.scale;
                    if(height<Stride.cuff(h))break;
                    float belt=MarketMotion.ease((168-height)/44);
                    for(int i=0;i<=Footwork.COLS;i++){
                        int v=(j*(Footwork.COLS+1)+i)*2;
                        float dx=mesh.vertices[v]-(left+width*i/Footwork.COLS);
                        float dy=mesh.vertices[v+1]-y;
                        if(Math.abs(dx-(mesh.torso+Stride.beltX(row,key)*belt)*local)>.001||Math.abs(dy+mesh.rise-Stride.beltY(row,key)*belt)>.001)
                            throw new AssertionError("non-rigid upper body "+h);
                    }
                }
                float u=(mesh.sole*local-left)/width, v=k[3]/724f;
                float x=sample(mesh.vertices,u,v,0)*local;
                float y=sample(mesh.vertices,u,v,1);
                double error=Math.hypot(x+(phase%.5f-.25f)*MarketMotion.stride(h),y);
                worst=Math.max(worst,error);
            }
            if(worst>.1)throw new AssertionError("anchor error "+worst);
            System.out.printf(Locale.US,"PASS %s dir=%d phases=1200 settle=4 waist=PASS keys=%d mesh-anchor=%.5fpx%n",h,face,Integer.bitCount(mask),worst);
        }
    }
}
