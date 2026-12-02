package com.gt30pro.launcher;

/** Model-grid conversion; the frame is visual only and does not change the hit target. */
final class VoiceFrameGeometry {
    private VoiceFrameGeometry() { }
    static int extraDiameter(int contentWidth) {
        return Math.max(0,Math.round(Math.max(0,contentWidth)*2.5f/70.66972f));
    }
    // The native shadow reserves an inset within the hit target; frame the visible plate.
    static int frameDiameter(int contentWidth,int buttonSize,float shadowInset) {
        return Math.max(0,Math.round(buttonSize-2f*shadowInset+extraDiameter(contentWidth)));
    }
    static float start(int buttonStart,int buttonSize,int frameSize) {
        return buttonStart+(buttonSize-frameSize)/2f;
    }
}
