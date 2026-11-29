package com.gt30pro.launcher;

/** Geometry for aligning the clock navigation and floating voice button with the HUD. */
final class ClockLayout {
    private ClockLayout() {}
    static float alignedTranslation(float current, float fabTop, float fabHeight, float barTop, float barHeight) {
        return current + (fabTop + fabHeight/2f) - (barTop + barHeight/2f);
    }
    // The drawn face is 0.86 times the dial's square size. Keep a usable
    // minimum for very short windows where the dial shrinks almost to zero.
    static int contentInset(int stageWidth, float dialSize, float density, float frameGap) {
        float width=Math.min(Math.max(0f,stageWidth-2f*frameGap),Math.max(dialSize*.86f,128f*density));
        return Math.max(0,Math.round((stageWidth-width)/2f));
    }
    // ClockSurfaceDrawable insets the visible overlay plate by 4dp; compensate so
    // its edge aligns with the circle/content edge rather than the larger View.
    static int overlayInset(int contentInset,float density) {
        return Math.max(0,contentInset-Math.round(4f*density));
    }
    // Keep an overlay inside the HUD frame, also bounded in extremely small windows.
    static int chooserInset(int width,int height,float density,float frameGap) {
        return Math.max(0,Math.min(Math.round(frameGap+8f*density),Math.min(Math.max(0,width),Math.max(0,height))/4));
    }
    // Header and stage have the same horizontal bounds. Include both the outer
    // compact inset and the drawable inset to align the visible plate with HUD.
    static int headerActionMargin(float frameGap,float density,int targetSize,int outerInset) {
        int innerInset=Math.round(ClockShadowGeometry.inset(density,targetSize-2*outerInset,targetSize-2*outerInset));
        return Math.round(frameGap)-outerInset-innerInset;
    }
    // Reserve space for the floating button and its shadow; do not make a negative-width bar.
    static int navigationRightMargin(int stageWidth, int leftMargin, float stageRight, float fabLeft, int gap) {
        return Math.min(Math.max(0,stageWidth-leftMargin),Math.max(0,(int)Math.ceil(stageRight-fabLeft+gap)));
    }
    static int fabRightMargin(int currentMargin, float fabRight, float frameRight) {
        return Math.max(0,currentMargin+Math.round(fabRight-frameRight));
    }
    static int frameMargin(float stageTop, int stageHeight, int currentMargin, float frameInset,
                           float fabTop, int gap, int minimum, int maxMargin) {
        float unreservedBottom=stageTop+stageHeight-frameInset+currentMargin;
        int required=Math.max(minimum,(int)Math.ceil(unreservedBottom-fabTop+gap));
        return Math.min(required,Math.max(minimum,maxMargin));
    }
}
