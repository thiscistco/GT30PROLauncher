package com.gt30pro.launcher;
public class ClockShadowGeometryTest {
    private static void check(boolean ok,String message) { if(!ok) throw new AssertionError(message); }
    public static void main(String[] args) {
        for(float density : new float[]{.75f,1f,1.5f,2f,3f,4f}) {
            for(int size : new int[]{16,24,32,48,56,100}) {
                float inset=ClockShadowGeometry.inset(density,size*density,size*density);
                float blur=ClockShadowGeometry.raisedBlur(inset),offset=ClockShadowGeometry.raisedOffset(inset);
                check(inset>=0 && blur>=0 && offset>=0,"non-negative");
                if(blur>0) check(3f*(.57735f*blur+.5f)+offset<=inset+.01f,"shadow exceeds drawable on "+size+"dp density "+density);
                float refinedBlur=ClockShadowGeometry.refinedBlur(inset), refinedOffset=ClockShadowGeometry.refinedOffset(inset);
                check(refinedBlur>=0 && refinedOffset>=0,"refined shadow non-negative");
                float refinedY=ClockShadowGeometry.refinedVerticalOffset(inset);
                if(refinedBlur>0) check(2f*(.57735f*refinedBlur+.5f)+refinedY<=inset+.01f,"refined shadow exceeds two-sigma bounds");
                check(refinedY>=refinedOffset,"lower shadow is slightly farther down");
            }
            // 88dp frame less its two insets encloses the 80dp alarm wheels.
            for(float widthDp : new float[]{24f,100f,250f}) {
                float inset=ClockShadowGeometry.inset(density,widthDp*density,88f*density);
                check(88f*density-2*inset>=80f*density-.01f,"alarm frame encloses wheel including partial digits");
            }
            // Four dp between the rows still leaves room for both button plates
            // and their raised shadows, even as weekday squares shrink.
            for(float dayDp : new float[]{16f,24f,32f,48f}) {
                float dayInset=ClockShadowGeometry.inset(density,dayDp*density,dayDp*density);
                float actionInset=ClockShadowGeometry.inset(density,48f*density,48f*density);
                float visibleGap=(4f+(48f-dayDp)/2f)*density+dayInset+actionInset;
                check(visibleGap>=12f*density-.01f,"day and action plates must not touch");
                check(12f*density+actionInset>actionInset,"bottom clearance stays positive");
            }
            // A 64dp city card and each 48dp time display begin at the
            // same content origin; both draw their plate 4dp inside it.
            float cityInset=ClockShadowGeometry.inset(density,200f*density,64f*density);
            for(float displayWidthDp : new float[]{136f,144f,250f}) {
                float timeInset=ClockShadowGeometry.inset(density,displayWidthDp*density,48f*density);
                check(Math.abs(cityInset-timeInset)<.01f,"native city/time visible origins align");
            }
            int wide=Math.round(48*density);
            check(ClockShadowGeometry.inset(density,wide,wide)==Math.min(4f*density,wide/8f),"48dp action plate matches back");
            int narrow=Math.round(24*density);
            check(ClockShadowGeometry.inset(density,narrow,narrow)<=narrow/8f,"responsive day plates retain shadow space");
        }
        check(ClockShadowGeometry.inset(1,0,0)==0,"empty view");
        System.out.println("Clock raised shadow bounds and adaptive day-plate geometry OK");
    }
}
