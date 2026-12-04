package com.gt30pro.launcher;

/**
 * Compact mouth slot inside the eye frame. The eye frame grows downward into a
 * small face frame; recognized text belongs to the separate text panel.
 */
final class VoiceReviewFaceGeometry {
    final float left,top,width,height;
    private VoiceReviewFaceGeometry(float l,float t,float w,float h) {left=l;top=t;width=w;height=h;}
    static float mouthWidth(float size) { return size*.46f; }
    static float mouthHeight(float size) { return size*.24f; }
    static float mouthGap(float size) { return size*.08f; }
    /** Distance from the eye-row panel bottom to the bottom of the face frame. */
    static float frameExtra(float size,float gap,float inset) {
        return Math.max(0f,mouthHeight(size)+2*mouthGap(size)-gap-inset);
    }
    static float frameBottom(float panelBottom,float size,float gap,float inset) {
        return panelBottom+frameExtra(size,gap,inset);
    }
    /** Space the text layout must leave below the eye-row panel for the face frame. */
    static float reserve(float size,float margin,float gap,float inset) {
        return frameExtra(size,gap,inset);
    }
    static VoiceReviewFaceGeometry calculate(float noX,float yesX,float panelBottom,float size,float margin,float gap,float inset) {
        float width=mouthWidth(size),height=mouthHeight(size);
        float eyeFrameBottom=panelBottom-gap-inset;
        return new VoiceReviewFaceGeometry((noX+yesX-width)/2f,eyeFrameBottom+mouthGap(size),width,height);
    }
}
