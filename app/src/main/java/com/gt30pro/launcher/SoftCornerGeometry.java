package com.gt30pro.launcher;

/** A proportional corner, bounded so large panels do not swallow their contents. */
final class SoftCornerGeometry {
    private SoftCornerGeometry() {}
    static float radius(float extent,float density) {
        return Math.min(Math.max(0f,extent)*.25f, Math.max(0f,density)*12f);
    }
}
