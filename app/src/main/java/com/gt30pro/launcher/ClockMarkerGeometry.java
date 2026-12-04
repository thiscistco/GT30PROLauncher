package com.gt30pro.launcher;

/** Clockwise marker angles and thirds of the annulus between the two HUD circles. */
final class ClockMarkerGeometry {
    static double hourDegrees(long hours, int minutes, int seconds) {
        return ((hours % 12) + minutes / 60.0 + seconds / 3600.0) * 30.0;
    }
    static double minuteDegrees(int minutes, int seconds) { return (minutes + seconds / 60.0) * 6.0; }
    static double secondDegrees(int seconds) { return seconds * 6.0; }
    static float edge(float inner, float outer, int edge) { return inner + (outer-inner)*edge/3f; }
    private ClockMarkerGeometry() {}
}
