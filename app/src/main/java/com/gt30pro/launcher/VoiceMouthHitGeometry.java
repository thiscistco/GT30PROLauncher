package com.gt30pro.launcher;
/** Hit test uses the visible panel, not the screen or the edit field. */
final class VoiceMouthHitGeometry {
    static boolean below(float x,float y,float left,float top,float right,float bottom,float mouthBottom){
        return x>=left && x<right && y>=Math.max(top,mouthBottom) && y<bottom;
    }
    static boolean tap(float dx,float dy,float slop){return dx*dx+dy*dy<=slop*slop;}
}
