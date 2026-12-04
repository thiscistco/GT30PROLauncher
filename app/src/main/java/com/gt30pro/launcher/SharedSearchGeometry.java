package com.gt30pro.launcher;

/** Native drawer input overlays the very same search surface as Super App.
 * CSS px in the WebView correspond to dp at its initial scale. */
final class SharedSearchGeometry {
    static final float CSS_MM=96f/25.4f;
    final int left,top,width,height,paddingStart,paddingEnd,gridTop;
    final float textSizeSp;
    SharedSearchGeometry(int viewportWidth,float density,float scale) {
        int base=Math.round(15f*CSS_MM*density), margin=Math.round(20f*density);
        height=Math.max(1,Math.round(15f*CSS_MM*scale*density));
        left=margin;width=Math.max(1,viewportWidth-2*margin);
        top=Math.max(0,Math.round(viewportWidth*9.3f/70.66972f)+(base-height)/2);
        // 6mm padding + 5.7mm icon (scaled) + 3mm gap, identical to CSS flex row.
        paddingStart=Math.round((6f+5.7f*scale+3f)*CSS_MM*density);
        paddingEnd=Math.round(6f*CSS_MM*density);
        textSizeSp=4.8f*CSS_MM*scale;
        gridTop=Math.max(top+height+Math.round(12*density),Math.round(viewportWidth*9.3f/70.66972f)+base+Math.round(16*density));
    }
}
