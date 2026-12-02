package com.gt30pro.launcher;

/** Hit geometry for the offline WebView's 15mm-CSS switch and its shared dock. */
final class PageSwitchGeometry {
    private PageSwitchGeometry() {}
    static float dockAnchor(int width,float density) {
        float size=15f*96f/25.4f*density, voice=Math.round(76f*density);
        int margin=Math.round(16f*density)+Math.round(10f*width/70.9f*25.4f/96f);
        float natural=margin+(voice-size)/2f;
        float max=(width-3f*size-voice-2f*density)/2f;
        return Math.min(natural,Math.max(0f,max));
    }
    static int voiceRight(int width,float density) { return Math.round(dockAnchor(width,density)); }
    static int voiceBottom(int width,float density) {
        float size=15f*96f/25.4f*density, voice=Math.round(76f*density);
        return Math.max(0,Math.round(dockAnchor(width,density)-(voice-size)/2f));
    }
    static boolean contains(float x,float y,int width,int height,float density) {
        if (width<=0 || height<=0 || density<=0f) return false;
        float size=15f*96f/25.4f*density;
        float bottom=dockAnchor(width,density);
        return x>=bottom && x<bottom+2f*size && y>=height-bottom-size && y<height-bottom;
    }
    static boolean completes(float dx,float dy,boolean drawer,float density) {
        float directional=dx*(drawer?-1f:1f);
        return directional>=18f*density && directional>Math.abs(dy)*1.5f;
    }
}
