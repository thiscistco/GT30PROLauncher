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
    /** Preserve one readable text line when the viewport cannot accommodate the full mouth. */
    static VoiceReviewFaceGeometry expand(VoiceReviewFaceGeometry base,float maxWidth,float textBottom,float bottomMargin,float lineHeight,float textGap,float progress) {
        float p=Math.max(0f,Math.min(1f,progress));
        float available=Math.max(0f,Math.min(textBottom-bottomMargin-base.top,textBottom-textGap-lineHeight-base.top));
        float initial=Math.min(base.height,available);
        float width=base.width+(Math.max(base.width,maxWidth)-base.width)*p;
        float height=initial+(available-initial)*p;
        return new VoiceReviewFaceGeometry(base.left+(base.width-width)/2f,base.top,width,height);
    }
    /** Input occupies the inner switch, so it no longer needs a separate text line below. */
    static VoiceReviewFaceGeometry expandInput(VoiceReviewFaceGeometry base,float maxWidth,float textBottom,float bottomMargin,float progress) {
        float p=Math.max(0f,Math.min(1f,progress));
        float available=Math.max(0f,textBottom-bottomMargin-base.top);
        float initial=Math.min(base.height,available);
        float width=base.width+(Math.max(base.width,maxWidth)-base.width)*p;
        return new VoiceReviewFaceGeometry(base.left+(base.width-width)/2f,base.top,width,initial+(available-initial)*p);
    }
    static float inputLeft(VoiceReviewFaceGeometry f){return f.left+f.width*.06f;}
    static float inputTop(VoiceReviewFaceGeometry f){return f.top+f.height*.12f;}
    static float inputWidth(VoiceReviewFaceGeometry f){return f.width*.88f;}
    static float inputHeight(VoiceReviewFaceGeometry f){return f.height*.76f;}
    static float progress(String text) {
        if(text==null)return 0f;
        return Math.min(1f,text.codePointCount(0,text.length())/160f);
    }
}
