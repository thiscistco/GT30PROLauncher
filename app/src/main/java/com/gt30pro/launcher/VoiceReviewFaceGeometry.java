package com.gt30pro.launcher;

/** Geometry for the separate decorative mouth below the eye switch. */
final class VoiceReviewFaceGeometry {
    final float left,top,width,height;
    private VoiceReviewFaceGeometry(float l,float t,float w,float h) {left=l;top=t;width=w;height=h;}
    static float reserve(float size,float margin,float gap,float inset) {return Math.max(0,margin-gap-inset+size*.60f);}
    static VoiceReviewFaceGeometry calculate(float noX,float yesX,float panelBottom,float size,float margin,float gap,float inset) {
        float width=Math.abs(yesX-noX)*.60f,height=size*.60f;
        return new VoiceReviewFaceGeometry((noX+yesX-width)/2f,panelBottom+margin-gap-inset,width,height);
    }
}
