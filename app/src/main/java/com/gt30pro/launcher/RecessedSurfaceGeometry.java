package com.gt30pro.launcher;

/** Inner edge shading remains inside the plate, even on small date and tab controls. */
final class RecessedSurfaceGeometry {
    private RecessedSurfaceGeometry() {}
    static float depth(float density,float width,float height) {
        return Math.max(0f,Math.min(4f*density,Math.min(width,height)*.20f));
    }
    static int shadow(boolean dark) { return dark ? 0xB8000000 : 0x94525D6B; }
    static int highlight(boolean dark) { return dark ? 0x8A8795A7 : 0xE8FFFFFF; }
}
