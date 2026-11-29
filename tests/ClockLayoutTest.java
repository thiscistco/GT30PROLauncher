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
