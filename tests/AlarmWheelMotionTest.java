package com.gt30pro.launcher;
public class AlarmWheelMotionTest {
    private static void eq(int actual,int expected) { if(actual!=expected) throw new AssertionError(actual+" != "+expected); }
    public static void main(String[] args) {
        eq(AlarmWheelMotion.distanceSteps(11,true),0);
        eq(AlarmWheelMotion.distanceSteps(18,false),0);
        eq(AlarmWheelMotion.distanceSteps(18,true),1);
        eq(AlarmWheelMotion.distanceSteps(96,false),3);
        eq(AlarmWheelMotion.distanceSteps(-96,false),-3);
        eq(AlarmWheelMotion.distanceSteps(99999,true),180);
        eq(AlarmWheelMotion.flingSteps(399,1),0);
        eq(AlarmWheelMotion.flingSteps(500,1),1);
        eq(AlarmWheelMotion.flingSteps(1500,1),3);
        eq(AlarmWheelMotion.flingSteps(-1500,-1),-3);
        eq(AlarmWheelMotion.flingSteps(-1500,1),0);
        eq(AlarmWheelMotion.flingSteps(20000,1),8);
        eq(AlarmWheelMotion.wrap(0,-1,59),59);
        eq(AlarmWheelMotion.wrap(23,2,23),1);
        eq(AlarmWheelMotion.wrap(0,-120,59),0);
        System.out.println("Alarm wheel distance, velocity, bounds and wrap OK");
    }
}
