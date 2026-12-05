package com.gt30pro.launcher;

import android.util.DisplayMetrics;
import android.util.TypedValue;

/** Native drawer input overlays the very same search surface as Super App.
 * CSS px in the WebView correspond to dp at its initial scale. Physical sizes
 * use Android's millimetre conversion so the app buttons and search margins
 * remain measurable on the device instead of depending on CSS pixels. */
final class SharedSearchGeometry {
    static final float CSS_MM=96f/25.4f;
    static final float APP_BUTTON_MM=15f;
    static final float SEARCH_SIDE_MARGIN_MM=5f;
    final int left,top,width,height,paddingStart,paddingEnd,gridTop;
    final float textSizeSp;

    /** Exact Android physical-unit conversion, including the device's real
     * xdpi. A density-only fallback keeps tests and unusual displays usable
     * when the reported physical density is unavailable. */
    static float physicalMm(DisplayMetrics metrics,float mm){
        if(metrics==null)return 0f;
        float px=TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_MM,mm,metrics);
        if(px>0f)return px;
        return mm*CSS_MM*metrics.density;
    }
    static int appButtonPixels(DisplayMetrics metrics,float scale){
        return Math.max(1,Math.round(physicalMm(metrics,APP_BUTTON_MM*scale)));
    }
    static int searchMarginPixels(DisplayMetrics metrics){
        return Math.max(0,Math.round(physicalMm(metrics,SEARCH_SIDE_MARGIN_MM)));
    }

    SharedSearchGeometry(int viewportWidth,DisplayMetrics metrics,float scale) {
        int base=Math.round(15f*CSS_MM*metrics.density), margin=searchMarginPixels(metrics);
        height=Math.max(1,Math.round(15f*CSS_MM*scale*metrics.density));
        left=margin;width=Math.max(1,viewportWidth-2*margin);
        top=Math.max(0,Math.round(viewportWidth*9.3f/70.66972f)+(base-height)/2);
        // 6mm padding + 5.7mm icon (scaled) + 3mm gap, identical to CSS flex row.
        paddingStart=Math.round((6f+5.7f*scale+3f)*CSS_MM*metrics.density);
        paddingEnd=Math.round(6f*CSS_MM*metrics.density);
        textSizeSp=4.8f*CSS_MM*scale;
        gridTop=Math.max(top+height+Math.round(12*metrics.density),Math.round(viewportWidth*9.3f/70.66972f)+base+Math.round(16*metrics.density));
    }
}
