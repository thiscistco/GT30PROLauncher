package com.gt30pro.launcher;

/** Gentle vertical float only, followed by a separate blink. */
final class VoiceRobotMotion {
    private VoiceRobotMotion() { }
    static float lift(float phase) {
        return phase<0f || phase>=.60f?0f:(float)Math.sin(phase/.60f*Math.PI);
    }
    static boolean blink(float phase) { return phase>=.76f && phase<.79f; }
}
