package com.gt30pro.launcher;

/**
 * Compact mouth inside the original eye frame. The bottom of the mouth rests
 * 2.5 model millimetres above the bottom edge of the eye frame; recognized text
 * is displayed by the expanded black mouth below it, not by a separate panel.
 */
final class VoiceReviewFaceGeometry {
    final float left,top,width,height;
    private VoiceReviewFaceGeometry(float l,float t,float w,float h) {left=l;top=t;width=w;height=h;}
    static float mouthWidth(float size) { return size*.46f; }
    static float mouthHeight(float size) { return size*.24f; }
    static float mouthGap(float size) { return size*.08f; }
    /** Bottom edge of the restored eye-only frame. */
    static float eyeFrameBottom(float panelBottom,float gap,float inset) {
        return panelBottom-gap-inset;
    }
    /** The mouth is raised 2.5 model mm from the bottom edge of the eye frame. */
    static float mouthBottom(float panelBottom,float size,float margin,float gap,float inset) {
        return eyeFrameBottom(panelBottom,gap,inset)-margin;
    }
    static VoiceReviewFaceGeometry calculate(float noX,float yesX,float panelBottom,float size,float margin,float gap,float inset) {
        float width=mouthWidth(size),height=mouthHeight(size);
        float bottom=mouthBottom(panelBottom,size,margin,gap,inset);
        return new VoiceReviewFaceGeometry((noX+yesX-width)/2f,bottom-height,width,height);
    }
    /** Mouth placement when the open eye-frame bottom is known explicitly. */
    static VoiceReviewFaceGeometry calculateAtFrameBottom(float noX,float yesX,float frameBottom,float size,float margin) {
        float width=mouthWidth(size),height=mouthHeight(size);
        float bottom=frameBottom-margin;
        return new VoiceReviewFaceGeometry((noX+yesX-width)/2f,bottom-height,width,height);
    }
    /** Space reserved for the black text mouth and its readable lower area. */
    static float reserve(float size,float margin,float gap,float inset) {
        return mouthHeight(size)+2*margin;
    }
    /** Interpolate from the small face mouth to the black text mouth bounds. */
    VoiceReviewFaceGeometry expandTo(float targetLeft,float targetTop,float targetWidth,float targetHeight,float progress) {
        float p=Math.max(0f,Math.min(1f,progress));
        return new VoiceReviewFaceGeometry(
                left+(targetLeft-left)*p,
                top+(targetTop-top)*p,
                width+(Math.max(0f,targetWidth)-width)*p,
                height+(Math.max(0f,targetHeight)-height)*p);
    }
}
