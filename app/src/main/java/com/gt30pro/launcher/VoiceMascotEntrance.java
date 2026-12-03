package com.gt30pro.launcher;

/** Entrance offsets within a clipped mascot window. No rotation or sideways motion. */
final class VoiceMascotEntrance {
    private VoiceMascotEntrance() { }
    static float offset(float phase,float height,float density,boolean below) {
        float t=Math.max(0f,Math.min(1f,phase));
        float h=Math.max(0f,height),bounce=Math.min(h*.05f,Math.max(0f,6f*density));
        float distance;
        if(t<=.72f) {
            float p=t/.72f,remaining=1f-p;
            distance=h+(-bounce-h)*(1f-remaining*remaining*remaining);
        } else {
            float p=(t-.72f)/.28f,smooth=p*p*(3f-2f*p);
            distance=-bounce*(1f-smooth);
        }
        return below?-distance:distance;
    }
}
