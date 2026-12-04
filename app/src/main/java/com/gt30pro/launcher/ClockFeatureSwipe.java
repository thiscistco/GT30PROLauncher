package com.gt30pro.launcher;

/** Horizontal HUD gestures follow the visible tab order without wrapping. */
final class ClockFeatureSwipe {
    static int target(int current, float dx, float dy, float threshold) {
        if (Math.abs(dx) < threshold || Math.abs(dx) <= Math.abs(dy) * 1.5f) return current;
        int[] order = {1, 0, 2, 3};
        for (int i=0; i<order.length; i++) if (order[i]==current) {
            int next=i+(dx<0 ? 1 : -1);
            return next<0 || next>=order.length ? current : order[next];
        }
        return current;
    }
    private ClockFeatureSwipe() {}
}
