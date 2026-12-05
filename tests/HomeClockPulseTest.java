package com.gt30pro.launcher;

public class HomeClockPulseTest {
    private static void near(float actual,float expected) {
        if (Math.abs(actual-expected)>.00001f) throw new AssertionError("expected "+expected+" got "+actual);
    }
    public static void main(String[] args) {
        near(HomeClockPulse.position(-1f),0f);
        near(HomeClockPulse.position(0f),0f);
        near(HomeClockPulse.position(2.5f),.5f);
        near(HomeClockPulse.position(5f),0f);
        near(HomeClockPulse.position(7.5f),.5f);
        near(HomeClockPulse.intensity(-1f),1f);
        near(HomeClockPulse.intensity(0f),0f);
        near(HomeClockPulse.intensity(.25f),.5f);
        near(HomeClockPulse.intensity(.5f),1f);
        near(HomeClockPulse.intensity(3f),1f);
        near(HomeClockPulse.intensity(4.5f),1f);
        near(HomeClockPulse.intensity(4.75f),.5f);
        near(HomeClockPulse.intensity(4.999f),.002f);
        near(HomeClockPulse.intensity(5f),0f);
        near(HomeClockPulse.intensity(5.001f),.002f);
        System.out.println("Five-second rounded-line sweep: fade in, steady pass, fade out, clean wrap, reduced motion: OK");
    }
}
