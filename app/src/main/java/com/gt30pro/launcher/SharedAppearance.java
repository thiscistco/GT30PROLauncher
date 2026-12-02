package com.gt30pro.launcher;

import android.content.Context;

/** Independent visual scales for the rebuilt Super App / App Drawer surfaces. */
final class SharedAppearance {
    static final String PREFS="shared_appearance", ICON="icon_size", FONT="font_size";
    private SharedAppearance() { }
    static String choice(Context context,String key) {
        String value=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).getString(key,"medium");
        return "small".equals(value) || "large".equals(value) ? value : "medium";
    }
    static float scale(String choice) {
        return "small".equals(choice) ? .8f : "large".equals(choice) ? 1.2f : 1f;
    }
    static float iconScale(Context context) { return scale(choice(context,ICON)); }
    static float fontScale(Context context) { return scale(choice(context,FONT)); }
}
