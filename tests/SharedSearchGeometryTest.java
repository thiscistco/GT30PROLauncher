package com.gt30pro.launcher;

/** Native drawer overlay geometry must track the shared CSS search field. */
public final class SharedSearchGeometryTest {
    private static void near(float actual,float expected,float tolerance) {
        if(Math.abs(actual-expected)>tolerance)throw new AssertionError(actual+" != "+expected);
    }
    public static void main(String[] args){
        for(float density:new float[]{.75f,1f,2f,3f})for(float scale:new float[]{.8f,1f,1.1f})for(int widthDp:new int[]{240,320,390,720}){
            int width=Math.round(widthDp*density);
            android.util.DisplayMetrics metrics=new android.util.DisplayMetrics();
            metrics.density=density;metrics.xdpi=160f*density;
            SharedSearchGeometry g=new SharedSearchGeometry(width,metrics,scale);
            float mm=96f/25.4f;
            float physicalMm=metrics.xdpi/25.4f;
            near(g.left,PageSwitchGeometry.pageSwitchLeft(width,density,scale),.51f);
            near(g.right,PageSwitchGeometry.voiceRight(width,density,scale),.51f);
            near(g.width,width-g.left-g.right,.01f);
            near(SharedSearchGeometry.appButtonPixels(metrics,scale),12.5f*physicalMm*scale,.51f);
            near(g.height,15*mm*scale*density,.51f);
            near(g.top,width*9.3f/70.66972f+(15*mm*density-g.height)/2f,1.6f);
            near(g.paddingStart,(6+5.7f*scale+3)*mm*density,.51f);
            near(g.paddingEnd,6*mm*density,.51f);near(g.textSizeSp,4.8f*mm*scale,.001f);
            if(g.gridTop<g.top+g.height || g.width<=0)throw new AssertionError("overlap");
        }
        android.util.DisplayMetrics physical=new android.util.DisplayMetrics();
        physical.density=2f;physical.xdpi=200f;
        near(SharedSearchGeometry.appButtonPixels(physical,1f),12.5f*200f/25.4f,.51f);
        System.out.println("Drawer overlay tracks the scaled page switch left edge and voice right edge, uses physical 12.5mm buttons and matches shared search geometry across widths, density and scale");
    }
}
