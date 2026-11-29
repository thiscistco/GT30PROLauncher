package com.gt30pro.launcher;

/** Geometry shared by drawing and dragging the city chooser's scroll thumb. */
final class CityScrollGeometry {
    private CityScrollGeometry() {}
    static int maxScroll(int content, int viewport) { return Math.max(0, content - Math.max(0, viewport)); }
    static float thumbSize(int content, int viewport, float track, float minimum) {
        if (track <= 0) return 0;
        if (content <= 0 || maxScroll(content,viewport) == 0) return track;
        return Math.min(track, Math.max(minimum, track * Math.max(0,viewport) / content));
    }
    static float thumbOffset(int scroll, int maximum, float track, float thumb) {
        float travel=Math.max(0,track-thumb);
        return maximum <= 0 ? 0 : travel * Math.max(0,Math.min(scroll,maximum)) / maximum;
    }
    static int scrollForOffset(float offset, int maximum, float track, float thumb) {
        float travel=Math.max(0,track-thumb);
        return travel <= 0 || maximum <= 0 ? 0 : Math.round(Math.max(0,Math.min(offset,travel)) / travel * maximum);
    }
}
