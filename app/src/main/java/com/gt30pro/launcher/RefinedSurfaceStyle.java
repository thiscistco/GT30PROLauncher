package com.gt30pro.launcher;

/** Android equivalents of the preview's neutral neumorphic surface colors. */
final class RefinedSurfaceStyle {
    static final int LIGHT_CONTROL=0xFFE9EAEC, DARK_CONTROL=0xFF30353C;
    static final int LIGHT_GRADIENT_START=0xFFF2F3F5, LIGHT_GRADIENT_END=0xFFE1E3E6;
    static final int DARK_GRADIENT_START=0xFF3B4048, DARK_GRADIENT_END=0xFF2A2E34;
    static final int LIGHT_RAISED_LIGHT=0xFFFFFFFF, LIGHT_RAISED_SHADOW=0x88555F6F;
    static final int DARK_RAISED_LIGHT=0x80697584, DARK_RAISED_SHADOW=0xCC000000;
    static final int LIGHT_INSET_SHADOW=0x885B6472, LIGHT_INSET_LIGHT=0xDDFFFFFF;
    static final int DARK_INSET_SHADOW=0xBB000000, DARK_INSET_LIGHT=0x66697584;
    private RefinedSurfaceStyle() {}
    static int[] neutralGradient(int color, boolean dark) {
        if(color!=(dark ? DARK_CONTROL : LIGHT_CONTROL)) return null;
        return dark ? new int[]{DARK_GRADIENT_START,DARK_GRADIENT_END}
                    : new int[]{LIGHT_GRADIENT_START,LIGHT_GRADIENT_END};
    }
    static int raisedLight(boolean dark) { return dark ? DARK_RAISED_LIGHT : LIGHT_RAISED_LIGHT; }
    static int raisedShadow(boolean dark) { return dark ? DARK_RAISED_SHADOW : LIGHT_RAISED_SHADOW; }
    static int insetLight(boolean dark) { return dark ? DARK_INSET_LIGHT : LIGHT_INSET_LIGHT; }
    static int insetShadow(boolean dark) { return dark ? DARK_INSET_SHADOW : LIGHT_INSET_SHADOW; }
}
