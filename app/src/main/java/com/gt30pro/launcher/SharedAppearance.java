package com.gt30pro.launcher;

import android.content.Context;

/** One visual scale for buttons, icons and type on rebuilt shared surfaces. */
final class SharedAppearance {
    static final String PREFS="shared_appearance", BUTTON="button_size", ICON="icon_size", FONT="font_size";
    private SharedAppearance() { }
    static String choice(Context context,String key) {
        android.content.SharedPreferences prefs=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE);
        // Prefer the former icon choice on upgrade if no unified size exists yet.
        String value=prefs.getString(BUTTON,null);
        if(value==null) value=prefs.getString(ICON,"medium");
        return "small".equals(value) || "large".equals(value) ? value : "medium";
    }
    static float scale(String choice) {
        return "small".equals(choice) ? .8f : "large".equals(choice) ? 1.1f : 1f;
    }
    static float iconScale(Context context) { return scale(choice(context,ICON)); }
    static float fontScale(Context context) { return scale(choice(context,FONT)); }
}
