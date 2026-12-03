package com.gt30pro.launcher;

/** Geometry for the separate decorative mouth below the eye switch. */
final class VoiceReviewFaceGeometry {
    final float left,top,width,height;
    private VoiceReviewFaceGeometry(float l,float t,float w,float h) {left=l;top=t;width=w;height=h;}
    static float reserve(float size) {return Math.max(0,size*.89f);}
    static VoiceReviewFaceGeometry calculate(float noX,float yesX,float panelBottom,float size) {
        float width=Math.abs(yesX-noX)*.78f,height=size*.85f;
        return new VoiceReviewFaceGeometry((noX+yesX-width)/2f,panelBottom+size*.04f,width,height);
    }
}
