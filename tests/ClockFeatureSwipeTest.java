package com.gt30pro.launcher;
public class ClockFeatureSwipeTest {
    private static void check(int actual,int expected){if(actual!=expected)throw new AssertionError(actual+" != "+expected);}
    public static void main(String[] args){
        int[] order={1,0,2,3};
        for(int i=0;i<order.length;i++) {
            check(ClockFeatureSwipe.target(order[i],-64,0,64),order[Math.min(3,i+1)]);
            check(ClockFeatureSwipe.target(order[i],64,0,64),order[Math.max(0,i-1)]);
            check(ClockFeatureSwipe.target(order[i],-63,0,64),order[i]);
            check(ClockFeatureSwipe.target(order[i],-90,65,64),order[i]);
            check(ClockFeatureSwipe.target(order[i],0,120,64),order[i]);
        }
        check(ClockFeatureSwipe.target(99,-100,0,64),99);
        System.out.println("HUD swipe order, thresholds, direction and bounds OK");
    }
}
