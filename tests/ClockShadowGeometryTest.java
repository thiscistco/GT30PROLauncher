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
