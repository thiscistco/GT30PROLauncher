package com.gt30pro.launcher;

/** Pixel-level drawer geometry, including GridView's STRETCH_COLUMN_WIDTH math. */
public final class DrawerGridGeometryTest {
    private static final float CSS_MM=96f/25.4f;
    private static int dp(float value,float density){return Math.round(value*density);}
    private static int aospColumnWidth(int available,int columns,int requested,int gap){
        // frameworks/base GridView.determineColumns(), STRETCH_COLUMN_WIDTH.
        int leftOver=available-columns*requested-(columns-1)*gap;
        return requested+leftOver/columns;
    }
    private static void visibleGap(int available,int columns,int requested,int plate,int padding,int gridGap){
        int columnWidth=aospColumnWidth(available,columns,requested,gridGap);
        int horizontal=columnWidth-plate+gridGap;
        int vertical=DrawerGridGeometry.matchingVerticalGap(available,columns,plate,padding,gridGap)+2*padding;
        if(horizontal!=vertical) throw new AssertionError("visible gaps differ: horizontal="+horizontal+" vertical="+vertical+
                " available="+available+" columns="+columns+" requested="+requested+" plate="+plate+" padding="+padding+" gap="+gridGap);
    }
    public static void main(String[] args){
        for(int width:new int[]{260,350,500}) visibleGap(width,5,38,38,4,6);
        if(DrawerGridGeometry.matchingVerticalGap(300,1,38,4,6)!=6) throw new AssertionError("single column keeps base gap");
// At Large scale, Android's rounded requested column can be 1 px narrower
        // than plate + padding. The vertical grid gap must shrink by that pixel.
        visibleGap(281,2,132,109,12,17);
    if(DrawerGridGeometry.matchingVerticalGap(281,2,109,12,17)!=16)
        throw new AssertionError("real large-size rounding must match 40 px visible gaps");
    visibleGap(428,2,201,166,18,26);
    if(DrawerGridGeometry.matchingVerticalGap(428,2,166,18,26)!=25)
        throw new AssertionError("density-4 rounding must match 61 px visible gaps");
        for(float density:new float[]{.75f,1f,1.5f,2f,2.625f,2.75f,3f,3.5f,4f})
            for(float scale:new float[]{.8f,1f,1.1f}){
                int plate=dp(10f*CSS_MM*scale,density),padding=dp(4f*scale,density),gap=dp(6f*scale,density);
                int requested=Math.max(dp(48,density),dp((10f*CSS_MM+8)*scale,density));
                for(int available=1;available<=2000;available++){
                    int columns=DrawerGridGeometry.columns(available,requested,gap);
                    if(columns<=1) continue;
                    int leftOver=available-(columns*requested+(columns-1)*gap);
                    int columnWidth=requested+leftOver/columns;
                    int horizontal=columnWidth-plate+gap;
                    int vertical=DrawerGridGeometry.matchingVerticalGap(available,columns,plate,padding,gap)+2*padding;
                    if(horizontal!=vertical) throw new AssertionError("density="+density+" scale="+scale+" available="+available+
                            " columns="+columns+" horizontal="+horizontal+" vertical="+vertical);
                }
            }
        for(int height=1;height<=1000;height++){
            int rows=DrawerGridGeometry.rows(height,56,6);
            if(rows<1 || rows>7) throw new AssertionError("rows bounded");
            if(height>=56 && rows*56+(rows-1)*6>height) throw new AssertionError("rows fit");
        }
        System.out.println("App Drawer columns/rows and exact visible horizontal/vertical plate gaps OK");
    }
}