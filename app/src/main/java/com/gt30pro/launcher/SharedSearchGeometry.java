package com.gt30pro.launcher;

import android.util.DisplayMetrics;
import android.util.TypedValue;

/** Native drawer input overlays the very same search surface as Super App.
 * CSS px in the WebView correspond to dp at its initial scale. Physical app
 * button sizes use Android's millimetre conversion so they remain measurable
 * on the device. The search field and the app/module grid keep a fixed 5 mm
 * screen-side margin; the first grid row starts exactly 5 mm below the search
 * field's bottom edge. */
final class SharedSearchGeometry {
    static final float CSS_MM=96f/25.4f;
    /** Screen-edge clearance for the search bar and the app/module grid. */
    static final float EDGE_MM=5f;
    final int left,right,top,width,height,paddingStart,paddingEnd,gridTop;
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
    SharedSearchGeometry(int viewportWidth,DisplayMetrics metrics,float scale) {
        int base=Math.round(15f*CSS_MM*metrics.density);
        height=Math.max(1,Math.round(15f*CSS_MM*scale*metrics.density));
        int edge=Math.max(1,Math.round(physicalMm(metrics,EDGE_MM)));
        left=edge;
        right=edge;
        width=Math.max(1,viewportWidth-left-right);
        top=Math.max(0,Math.round(viewportWidth*9.3f/70.66972f)+(base-height)/2);
        // 6mm padding + 5.7mm icon (scaled) + 3mm gap, identical to CSS flex row.
        paddingStart=Math.round((6f+5.7f*scale+3f)*CSS_MM*metrics.density);
        paddingEnd=Math.round(6f*CSS_MM*metrics.density);
        textSizeSp=4.8f*CSS_MM*scale;
        // The first grid row starts exactly 5 mm below the search bar.
        gridTop=Math.max(0,top+height+Math.round(physicalMm(metrics,EDGE_MM)));
    }
}
