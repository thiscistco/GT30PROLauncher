package com.gt30pro.launcher;
public class ClockLayoutTest {
    private static void near(float a,float b) { if(Math.abs(a-b)>.01f) throw new AssertionError(a+" != "+b); }
    public static void main(String[] args) {
        // The coordinate is already translated; calculating again should converge, not drift.
        float shift=ClockLayout.alignedTranslation(0,700,56,720,64); near(shift,-24);
        near(ClockLayout.alignedTranslation(shift,700,56,720+shift,64),shift);
        near(ClockLayout.alignedTranslation(shift,680,56,720+shift,64),-44);
        int right=ClockLayout.fabRightMargin(35,380,372);
        if(right!=43 || ClockLayout.fabRightMargin(right,372,372)!=right) throw new AssertionError("FAB right alignment/drift");
        if(ClockLayout.fabRightMargin(right,372,382)!=33) throw new AssertionError("FAB right realignment");
        if(ClockLayout.fabRightMargin(0,10,100)!=0) throw new AssertionError("FAB margin bounded");
        // Visible compact action plate right edge coincides with the frame edge
        // for multiple densities and short-window frame gaps.
        for(float density : new float[]{.75f,1f,1.5f,2f,3f}) {
            int target=Math.round(48*density),outer=0;
            int inner=Math.round(ClockShadowGeometry.inset(density,target-2*outer,target-2*outer));
            for(float gap : new float[]{2*density,8*density}) {
                int margin=ClockLayout.headerActionMargin(gap,density,target,outer);
                if(margin+outer+inner!=Math.round(gap)) throw new AssertionError("header plate/frame alignment");
            }
        }
        // Panel tracks the visible circle (diameter .86 of dial), not the outer frame.
        if(ClockLayout.contentInset(400,300,1,8)!=71) throw new AssertionError("circle inset");
        if(ClockLayout.contentInset(400,160,1,8)!=131) throw new AssertionError("small circle inset");
        if(ClockLayout.contentInset(400,0,1,8)!=136) throw new AssertionError("short-screen fallback");
        if(ClockLayout.contentInset(100,0,1,5)!=5) throw new AssertionError("width cap");
        if(ClockLayout.contentInset(800,600,2,16)!=142) throw new AssertionError("density scaling");
        // Visible overlay surface includes its drawable's 4dp inset and tracks the circle.
        if(ClockLayout.overlayInset(71,1)!=67 || ClockLayout.overlayInset(142,2)!=134) throw new AssertionError("overlay circle edge");
        if(ClockLayout.overlayInset(2,1)!=0 || ClockLayout.overlayInset(0,1)!=0) throw new AssertionError("overlay bounded");
        // Settings visible border gaps match around the dial, including stroke.
        for(float density : new float[]{.75f,1f,1.5f,2f,3f}) for(int logicalWidth : new int[]{180,240,320,400,600}) for(int logicalHeight : new int[]{400,600,800,1200}) {
            int width=Math.round(logicalWidth*density), height=Math.round(logicalHeight*density);
            float gap=Math.min(8*density,Math.min(width,height)*.05f);
            float dial=Math.max(0,Math.min(width-2*gap,height-2*gap-380*density));
            int top=Math.max(0,Math.min(height,Math.round(gap+dial+4*density)));
            int bottom=ClockLayout.overlayBottomInset(height,top,dial,density);
            if(bottom<0 || bottom>height-top) throw new AssertionError("bounded settings panel");
            float stroke=Math.max(1,density), inset=4*density;
            float above=top+inset-gap-.93f*dial-stroke;
            float below=bottom+inset-gap;
            // When there is insufficient height, the bounded panel is more important.
            float desired=top-.93f*dial-stroke;
            if(dial>0 && desired>=0 && desired<=height-top && Math.abs(above-below)>.51f) throw new AssertionError("unequal visible spacing: "+above+" vs "+below);
        }
        if(ClockLayout.overlayBottomInset(50,50,0,1)!=0) throw new AssertionError("zero available space");
        // The transparent tab viewport begins at the HUD edge and clears the FAB.
        int navLeft=8;
        int navRight=ClockLayout.navigationRightMargin(400,navLeft,420,345,16);
        if(navRight!=91 || 420-navRight!=345-16) throw new AssertionError("navigation spacing");
        if(ClockLayout.navigationRightMargin(100,80,120,30,16)!=20) throw new AssertionError("non-negative bar width");
        // Frame bottom plus 12px gap never reaches the FAB when enough space exists.
        int margin=ClockLayout.frameMargin(80,600,24,8,650,12,24,500);
        if(margin!=58) throw new AssertionError("gap: "+margin);
        int next=ClockLayout.frameMargin(80,566,margin,8,650,12,24,500);
        if(next!=margin) throw new AssertionError("margin drift: "+next);
        if(ClockLayout.frameMargin(80,600,24,8,800,12,24,500)!=24) throw new AssertionError("minimum");
        if(ClockLayout.frameMargin(80,600,24,8,300,12,24,90)!=90) throw new AssertionError("small viewport cap");
        System.out.println("Clock geometry: FAB center alignment, stable frame clearance and small-screen bound OK");
    }
}
