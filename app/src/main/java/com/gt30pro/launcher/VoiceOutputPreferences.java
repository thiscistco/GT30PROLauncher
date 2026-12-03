package com.gt30pro.launcher;
import android.content.Context;
/** User-controlled output speech; does not control microphone input. */
final class VoiceOutputPreferences {
    private static final String PREFS="voice_output",ENABLED="enabled";
    static boolean enabled(Context c){return c.getSharedPreferences(PREFS,Context.MODE_PRIVATE).getBoolean(ENABLED,true);}
    static void set(Context c,boolean value){c.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putBoolean(ENABLED,value).apply();}
    private VoiceOutputPreferences(){}
}
