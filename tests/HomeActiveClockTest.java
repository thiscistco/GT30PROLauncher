package com.gt30pro.launcher;
public class HomeActiveClockTest {
    private static void check(boolean timer,boolean sw,String latest,String want) {
        String got=HomeActiveClock.choose(timer,sw,latest);
        if(!want.equals(got)) throw new AssertionError(timer+" "+sw+" "+latest+": "+got+" != "+want);
    }
    public static void main(String[] args) {
        for(String latest:new String[]{"", "timer", "stopwatch", "unknown", null}) {
            check(false,false,latest,""); check(true,false,latest,"timer"); check(false,true,latest,"stopwatch");
            check(true,true,latest,"stopwatch".equals(latest)?"stopwatch":"timer");
        }
        System.out.println("Running home clock priority and fallback OK");
    }
}
