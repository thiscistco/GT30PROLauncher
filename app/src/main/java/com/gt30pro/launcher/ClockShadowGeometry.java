package com.gt30pro.launcher;

/** Reserve enough drawable bounds for raised shadows, including on small plates. */
final class ClockShadowGeometry {
    private ClockShadowGeometry() {}
    static float inset(float density,float width,float height) {
        return Math.max(0f,Math.min(4f*density,Math.min(width,height)/8f));
    }
    // Skia's blur radius maps approximately to sigma = .57735*radius + .5px.
    // Bound three sigma plus the offset inside the drawable's own bitmap.
    static float raisedBlur(float inset) {
        float limit=(inset-raisedOffset(inset)-1.5f)/1.73205f;
        return Math.max(0f,Math.min(inset*.25f,limit));
    }
    // Two-sigma falloff fills the reserved margin without changing hit targets.
    // CSS shadows are larger; the view's own software layer clips outside bounds.
    static float refinedOffset(float inset) { return Math.max(0f,inset*.30f); }
    static float refinedVerticalOffset(float inset) { return refinedOffset(inset)*1.35f; }
    static float refinedBlur(float inset) {
        float limit=(inset-refinedVerticalOffset(inset)-1f)/1.1547f;
        return Math.max(0f,Math.min(inset*.5f,limit));
    }
    static float raisedOffset(float inset) { return Math.max(0f,inset*.125f); }
}
