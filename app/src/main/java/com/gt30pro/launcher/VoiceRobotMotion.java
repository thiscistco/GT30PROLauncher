package com.gt30pro.launcher;

/** Shared idle timing: movement ends before the isolated blink interval. */
final class VoiceRobotMotion {
    private VoiceRobotMotion() { }
    static float sway(float phase) {
        return phase<0f || phase>=.60f?0f:(float)Math.sin(phase/.60f*2*Math.PI);
    }
    static float lift(float phase) {
        return phase<0f || phase>=.60f?0f:(float)Math.sin(phase/.60f*Math.PI);
    }
    static boolean blink(float phase) { return phase>=.76f && phase<.79f; }
}
