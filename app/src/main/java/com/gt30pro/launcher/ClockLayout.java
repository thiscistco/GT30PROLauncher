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
