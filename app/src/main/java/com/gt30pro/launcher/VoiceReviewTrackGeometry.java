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
    /**
     * The decorative eye frame expands from the voice anchor to the 5
     * model-mm side margins. Its vertical bounds follow the eye controls.
     */
    static VoiceReviewTrackGeometry calculate(float noX,float noY,float yesX,float yesY,float size,float density,float viewportWidth,float frameMargin,float anchorX,float progress) {
        VoiceReviewTrackGeometry eyes=calculate(noX,noY,yesX,yesY,size,density);
        float openLeft=Math.max(0f,Math.min(frameMargin,viewportWidth/2f));
        float openRight=Math.max(openLeft,viewportWidth-openLeft);
        return calculate(noX,noY,yesX,yesY,size,density,viewportWidth,frameMargin,anchorX,progress,
                openLeft,eyes.top,openRight,eyes.bottom);
    }
    /** Explicit final frame bounds, used when the voice anchor defines them. */
    static VoiceReviewTrackGeometry calculate(float noX,float noY,float yesX,float yesY,float size,float density,float viewportWidth,float frameMargin,float anchorX,float progress,
            float openLeft,float openTop,float openRight,float openBottom) {
        VoiceReviewTrackGeometry eyes=calculate(noX,noY,yesX,yesY,size,density);
        float p=Math.max(0f,Math.min(1f,progress));
        float inset=Math.min(3f*density,size*.08f);
        float closedLeft=anchorX-size/2f+inset,closedRight=anchorX+size/2f-inset;
        float top=eyes.top+(openTop-eyes.top)*p;
        float bottom=eyes.bottom+(openBottom-eyes.bottom)*p;
        return new VoiceReviewTrackGeometry(closedLeft+(openLeft-closedLeft)*p,top,
            closedRight+(openRight-closedRight)*p,bottom);
    }
    /** Final open-frame bounds. */
    static VoiceReviewTrackGeometry calculate(float noX,float noY,float yesX,float yesY,float size,float density,float viewportWidth,float frameMargin) {
        return calculate(noX,noY,yesX,yesY,size,density,viewportWidth,frameMargin,0f,1f);
    }
}
