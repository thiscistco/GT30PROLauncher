package com.gt30pro.launcher;

/** Android equivalents of the preview's neutral neumorphic surface colors. */
final class RefinedSurfaceStyle {
    private RefinedSurfaceStyle() {}
    static int[] neutralGradient(int color, boolean dark) {
        if(color!=(dark ? SharedThemeTokens.DARK_CARD : SharedThemeTokens.LIGHT_CARD)) return null;
        return dark ? new int[]{SharedThemeTokens.DARK_GRADIENT_START,SharedThemeTokens.DARK_GRADIENT_END}
                    : new int[]{SharedThemeTokens.LIGHT_GRADIENT_START,SharedThemeTokens.LIGHT_GRADIENT_END};
    }
    static int raisedLight(boolean dark) { return dark ? SharedThemeTokens.DARK_RAISED_LIGHT : SharedThemeTokens.LIGHT_RAISED_LIGHT; }
    static int raisedShadow(boolean dark) { return dark ? SharedThemeTokens.DARK_RAISED_SHADOW : SharedThemeTokens.LIGHT_RAISED_SHADOW; }
    static int insetLight(boolean dark) { return dark ? SharedThemeTokens.DARK_INSET_LIGHT : SharedThemeTokens.LIGHT_INSET_LIGHT; }
    static int insetShadow(boolean dark) { return dark ? SharedThemeTokens.DARK_INSET_SHADOW : SharedThemeTokens.LIGHT_INSET_SHADOW; }
}
