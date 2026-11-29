package com.gt30pro.launcher;

/** Geometry for aligning the clock navigation to the unchanged floating voice button. */
final class ClockLayout {
    private ClockLayout() {}
    static float alignedTranslation(float current, float fabTop, float fabHeight, float barTop, float barHeight) {
        return current + (fabTop + fabHeight/2f) - (barTop + barHeight/2f);
    }
    static int frameMargin(float stageTop, int stageHeight, int currentMargin, float frameInset,
                           float fabTop, int gap, int minimum, int maxMargin) {
        float unreservedBottom=stageTop+stageHeight-frameInset+currentMargin;
        int required=Math.max(minimum,(int)Math.ceil(unreservedBottom-fabTop+gap));
        return Math.min(required,Math.max(minimum,maxMargin));
    }
}
