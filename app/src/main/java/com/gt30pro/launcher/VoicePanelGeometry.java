package com.gt30pro.launcher;

/** Symmetric visible screen margins when possible; keep a usable textbox on narrow layouts. */
final class VoicePanelGeometry {
    private VoicePanelGeometry() {}
    static int left(int screenWidth,int buttonLeft,int buttonWidth,float buttonInset,float textInset,int textRight,int minimumWidth) {
        int symmetricLeft=Math.round(screenWidth-(buttonLeft+buttonWidth)+buttonInset-textInset);
        return Math.max(0,Math.min(symmetricLeft,Math.max(0,textRight-Math.max(0,minimumWidth))));
    }
}
