package com.gt30pro.launcher;

/** Bounds of the decorative frame following the moving review plates. */
final class VoiceReviewTrackGeometry {
    final float left,top,right,bottom;
    private VoiceReviewTrackGeometry(float l,float t,float r,float b) {left=l;top=t;right=r;bottom=b;}
    static float stageTranslationY(float anchorTop,float anchorHeight,float panelTop,float childTop,float childHeight) {
        return anchorTop+anchorHeight/2f-panelTop-childTop-childHeight/2f;
    }
    static VoiceReviewTrackGeometry calculate(float noX,float noY,float yesX,float yesY,float size,float density) {
        float radius=Math.max(0,size/2f-Math.min(3f*density,size*.08f));
        return new VoiceReviewTrackGeometry(Math.min(noX,yesX)-radius,Math.min(noY,yesY)-radius,
            Math.max(noX,yesX)+radius,Math.max(noY,yesY)+radius);
    }
}
