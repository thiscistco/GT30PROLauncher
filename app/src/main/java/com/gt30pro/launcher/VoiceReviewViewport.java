package com.gt30pro.launcher;

/** Clip the overlay to Android's visible window when IME resize is unavailable. */
final class VoiceReviewViewport {
    static int height(int rootHeight,int rootTopOnScreen,int visibleBottomOnScreen){
        int bottom=visibleBottomOnScreen-rootTopOnScreen;
        return bottom>0?Math.min(rootHeight,bottom):rootHeight;
    }
    private VoiceReviewViewport(){}
}
