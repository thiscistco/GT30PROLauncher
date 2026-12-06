package com.gt30pro.launcher;
public class RefinedSurfaceStyleTest {
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args){
        int[] light=RefinedSurfaceStyle.neutralGradient(0xFFE9EAEC,false);
        int[] dark=RefinedSurfaceStyle.neutralGradient(0xFF30353C,true);
        check(light[0]==0xFFF2F3F5 && light[1]==0xFFE1E3E6,"light gradient");
        check(dark[0]==0xFF3B4048 && dark[1]==0xFF2A2E34,"dark gradient");
        check(RefinedSurfaceStyle.neutralGradient(0xFFFFF1C9,false)==null,"custom colors retained");
        check(RefinedSurfaceStyle.raisedLight(false)==0xB3FFFFFF && RefinedSurfaceStyle.raisedShadow(false)==0x40000000,"light raised");
        check(RefinedSurfaceStyle.raisedLight(true)==0x35FFFFFF && RefinedSurfaceStyle.raisedShadow(true)==0xB3000000,"dark raised");
        check(RefinedSurfaceStyle.insetShadow(false)==0x885B6472 && RefinedSurfaceStyle.insetLight(false)==0xDDFFFFFF,"light inset");
        check(RefinedSurfaceStyle.insetShadow(true)==0xBB000000 && RefinedSurfaceStyle.insetLight(true)==0x66697584,"dark inset");
        System.out.println("Preview-matched neutral gradients and raised/inset shadow colors; custom colors preserved");
    }
}
