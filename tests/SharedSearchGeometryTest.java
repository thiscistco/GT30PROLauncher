package com.gt30pro.launcher;

/** Native drawer overlay geometry must track the shared CSS search field. */
public final class SharedSearchGeometryTest {
    private static void near(float actual,float expected,float tolerance) {
        if(Math.abs(actual-expected)>tolerance)throw new AssertionError(actual+" != "+expected);
    }
    public static void main(String[] args){
        for(float density:new float[]{.75f,1f,2f,3f})for(float scale:new float[]{.8f,1f,1.1f})for(int widthDp:new int[]{240,320,390,720}){
            int width=Math.round(widthDp*density);
            SharedSearchGeometry g=new SharedSearchGeometry(width,density,scale);
            float mm=96f/25.4f;
            near(g.left,20*density,.51f);near(g.width,width-2*g.left,.01f);
            near(g.height,15*mm*scale*density,.51f);
            near(g.top,width*9.3f/70.66972f+(15*mm*density-g.height)/2f,1.6f);
            near(g.paddingStart,(6+5.7f*scale+3)*mm*density,.51f);
            near(g.paddingEnd,6*mm*density,.51f);near(g.textSizeSp,4.8f*mm*scale,.001f);
            if(g.gridTop<g.top+g.height || g.width<=0)throw new AssertionError("overlap");
        }
        System.out.println("Drawer overlay matches shared search geometry across widths, density and scale");
    }
}
