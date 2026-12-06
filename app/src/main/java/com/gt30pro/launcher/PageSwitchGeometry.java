package com.gt30pro.launcher;

/** Hit geometry for the offline WebView's 15mm-CSS switch and its shared dock. */
final class PageSwitchGeometry {
    private PageSwitchGeometry() {}
    static float dockAnchor(int width,float density) {
        float size=15f*96f/25.4f*density, voice=Math.round(76f*density);
        int margin=Math.round(16f*density)+Math.round(10f*width/70.9f*25.4f/96f);
        float natural=margin+(voice-size)/2f;
        float gap=(8f+96f/25.4f)*density;
        float max=(width-2f*density-width*(1.25f/70.66972f)-1.05f*(3f*size+gap+voice))/2f;
        return Math.min(natural,Math.max(0f,max));
    }
    static int voiceRight(int width,float density) { return Math.round(dockAnchor(width,density)); }
    /** Distance from the screen bottom to the top edge of the page switch frame.
        The shared dock is anchored at dockAnchor() and center-scaled, so its
        visual top sits half an unscaled plate plus half a scaled plate above
        the anchor. The app/module grid reserves the last 5 mm above this line. */
    static float frameTopFromBottom(int width,float density,float requestedScale) {
        if (width<=0 || density<=0f) return 0f;
        float size=15f*96f/25.4f*density;
        float scale=Math.max(0.01f,requestedScale);
        return dockAnchor(width,density)+size*(1f+scale)/2f;
    }
    /** Visual left edge of the center-scaled page switch. */
    static int pageSwitchLeft(int width,float density,float requestedScale) {
        if (width<=0 || density<=0f) return 0;
        float size=15f*96f/25.4f*density, gap=(8f+96f/25.4f)*density;
        float scale=Math.max(0.01f,requestedScale);
        float group=3f*size+gap;
        return Math.max(0,Math.round(dockAnchor(width,density)+group*(1f-scale)/2f));
    }
    /** Visual right-edge distance from the screen for the independently
     * scaled, center-anchored voice button. */
    static int voiceRight(int width,float density,float requestedScale) {
        if (width<=0 || density<=0f) return 0;
        int base=Math.round(76f*density), size=Math.round(76f*density*Math.max(0.01f,requestedScale));
        return Math.max(0,Math.round(dockAnchor(width,density)+(base-size)/2f));
    }
    static int voiceBottom(int width,float density) {
        float size=15f*96f/25.4f*density, voice=Math.round(76f*density);
        return Math.max(0,Math.round(dockAnchor(width,density)-(voice-size)/2f));
    }
    static boolean contains(float x,float y,int width,int height,float density) {
        if (width<=0 || height<=0 || density<=0f) return false;
        return contains(x,y,width,height,density,1f);
    }
    /** Same center-origin group scaling as the WebView dock, including its
        medium-size gap. Coordinates and density are physical pixels. */
    static boolean contains(float x,float y,int width,int height,float density,float requestedScale) {
        if (width<=0 || height<=0 || density<=0f) return false;
        float size=15f*96f/25.4f*density;
        float bottom=dockAnchor(width,density);
        float scale=Math.max(0.01f,requestedScale);
        float gap=(8f+96f/25.4f)*density;
        float groupWidth=3f*size+gap;
        float left=bottom+groupWidth*(1f-scale)/2f;
        float centerY=height-bottom-size/2f;
        return x>=left && x<left+2f*size*scale && y>=centerY-size*scale/2f && y<centerY+size*scale/2f;
    }
    static boolean completes(float dx,float dy,boolean drawer,float density) {
        float directional=dx*(drawer?-1f:1f);
        return directional>=18f*density && directional>Math.abs(dy)*1.5f;
    }
}
