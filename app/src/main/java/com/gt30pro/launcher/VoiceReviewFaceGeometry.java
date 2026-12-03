package com.gt30pro.launcher;

/** A separate mouth geometry, following the review eyes for future expressions. */
final class VoiceReviewFaceGeometry {
    final float left,top,width,height,opacity;
    private VoiceReviewFaceGeometry(float l,float t,float w,float h,float a) {left=l;top=t;width=w;height=h;opacity=a;}
    static VoiceReviewFaceGeometry calculate(float noX,float noY,float yesX,float yesY,float size,float finalDistance) {
        float width=size*.29f,height=width*.5f;
        float centerX=(noX+yesX)/2f,centerY=(noY+yesY)/2f;
        float progress=finalDistance<=0f?0f:Math.max(0f,Math.min(1f,Math.abs(yesX-noX)/finalDistance));
        return new VoiceReviewFaceGeometry(centerX-width/2f,centerY+size*.16f,width,height,progress);
    }
}
