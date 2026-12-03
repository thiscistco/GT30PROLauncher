package com.gt30pro.launcher;

import android.content.Context;
import android.content.SharedPreferences;

/** Settings only affect button-initiated review. Never starts recording. */
final class VoiceTriggerPreferences {
    static final String PREFS="voice_triggers", ENABLED="enabled", COMMAND="command", TYPING="typing", CHAT="chat";
    static SharedPreferences get(Context c) { return c.getSharedPreferences(PREFS,Context.MODE_PRIVATE); }
    static VoiceTriggerSession session(Context c) {
        SharedPreferences p=get(c);
        try { return new VoiceTriggerSession(p.getString(COMMAND,"yo"),p.getString(TYPING,"ketik"),p.getString(CHAT,"robot"),30000); }
        catch(IllegalArgumentException bad) { return new VoiceTriggerSession("yo","ketik","robot",30000); }
    }
    private VoiceTriggerPreferences() { }
}
