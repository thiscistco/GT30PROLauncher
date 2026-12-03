package com.gt30pro.launcher;
public final class VoiceRobotMotionTest {
    public static void main(String[] args) {
        int blinking=0,moving=0;
        for(int i=0;i<10000;i++) {
            float p=i/10000f,s=VoiceRobotMotion.sway(p),l=VoiceRobotMotion.lift(p);
            boolean blink=VoiceRobotMotion.blink(p),move=Math.abs(s)>.0001f || Math.abs(l)>.0001f;
            if(blink && move)throw new AssertionError("blink overlaps motion at "+p);
            if(blink)blinking++;if(move)moving++;
            if(p>=.60f && move)throw new AssertionError("no idle pause");
        }
        if(blinking==0 || moving==0 || VoiceRobotMotion.blink(.79f) || VoiceRobotMotion.blink(.759f))throw new AssertionError("timing boundaries");
        System.out.println("Sway and blinking use exclusive phases with a pause");
    }
}
