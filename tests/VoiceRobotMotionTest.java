package com.gt30pro.launcher;
public final class VoiceRobotMotionTest {
    public static void main(String[] args) {
        int blinking=0,moving=0;
        for(int i=0;i<10000;i++) {
            float p=i/10000f,l=VoiceRobotMotion.lift(p);
            boolean blink=VoiceRobotMotion.blink(p),move=Math.abs(l)>.0001f;
            if(blink && move)throw new AssertionError("blink overlaps float at "+p);
            if(blink)blinking++;if(move)moving++;
            if(l<0 || l>1 || p>=.60f && move)throw new AssertionError("invalid float");
        }
        if(blinking==0 || moving==0 || VoiceRobotMotion.blink(.79f) || VoiceRobotMotion.blink(.759f))throw new AssertionError("timing boundaries");
        System.out.println("Vertical float and blink use separate phases");
    }
}
