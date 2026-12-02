package com.gt30pro.launcher;

/** Hit geometry for the offline WebView's 15mm-CSS switch and its shared dock. */
final class PageSwitchGeometry {
    private PageSwitchGeometry() {}
    static boolean contains(float x,float y,int width,int height,float density) {
        if (width<=0 || height<=0 || density<=0f) return false;
        float size=15f*96f/25.4f*density;
        int nativeSize=Math.round(76f*density);
        int margin=Math.round(16f*density)+Math.round(10f*width/70.9f*25.4f/96f);
        float bottom=margin+nativeSize/2f-size/2f;
        return x>=bottom && x<bottom+2f*size && y>=height-bottom-size && y<height-bottom;
    }
    static boolean completes(float dx,float dy,boolean drawer,float density) {
        float directional=dx*(drawer?-1f:1f);
        return directional>=18f*density && directional>Math.abs(dy)*1.5f;
    }
}
