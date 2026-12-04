package com.gt30pro.launcher;

/** Shared wheel gesture rules in density-independent units. */
final class AlarmWheelMotion {
    private AlarmWheelMotion() {}
    static int distanceSteps(float distanceDp, boolean released) {
        float distance=Math.abs(distanceDp);
        if(distance<12f) return 0;
        int steps=(int)(distance/32f);
        if(released) steps=Math.max(1,steps);
        return (distanceDp<0 ? -1 : 1)*Math.min(180,steps);
    }
    static int flingSteps(float velocityDpPerSecond,int direction) {
        float speed=velocityDpPerSecond*direction;
        if(direction==0 || speed<400f) return 0;
        return direction*Math.min(8,1+(int)((speed-400f)/400f));
    }
    static int wrap(int value,int delta,int max) {
        return Math.floorMod(value+delta,max+1);
    }
}
