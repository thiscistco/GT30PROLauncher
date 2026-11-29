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
    static float raisedOffset(float inset) { return Math.max(0f,inset*.125f); }
    static int dayInset(int width,float density) {
        return Math.min(Math.round(5*density),Math.max(0,(width-Math.round(24*density))/2));
    }
}
