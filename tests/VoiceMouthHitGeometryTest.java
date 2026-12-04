package com.gt30pro.launcher;
public final class VoiceMouthHitGeometryTest {
    static void check(boolean actual,boolean want){if(actual!=want)throw new AssertionError("hit test");}
    public static void main(String[] args){
        check(VoiceMouthHitGeometry.below(50,151,10,20,110,180,150),true);
        check(VoiceMouthHitGeometry.below(50,149,10,20,110,180,150),false);
        check(VoiceMouthHitGeometry.below(9,160,10,20,110,180,150),false);
        check(VoiceMouthHitGeometry.below(110,160,10,20,110,180,150),false);
        check(VoiceMouthHitGeometry.below(50,180,10,20,110,180,150),false);
        check(VoiceMouthHitGeometry.below(50,179,10,20,110,180,180),false);
        check(VoiceMouthHitGeometry.tap(3,4,5),true);check(VoiceMouthHitGeometry.tap(5,5,5),false);
        System.out.println("Below-mouth hit region and drag tolerance OK");
    }
}
