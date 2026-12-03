package com.gt30pro.launcher;

import android.content.Context;
import android.content.SharedPreferences;

/** A normalized edge location survives page changes, rotation and resizing. */
final class VoicePositionStore {
    private static final String PREFS="voice_position", EDGE="edge", FRACTION="fraction";
    private VoicePositionStore() { }
    static VoiceEdgePosition read(Context context) {
        SharedPreferences prefs=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE);
        try {
            String value=prefs.getString(EDGE,null);
            if(value==null)return null;
            return new VoiceEdgePosition(VoiceEdgePosition.Edge.valueOf(value),prefs.getFloat(FRACTION,1f));
        }
        catch (IllegalArgumentException | ClassCastException ignored) { return null; }
    }
    static void write(Context context,VoiceEdgePosition position) {
        context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putString(EDGE,position.edge.name()).putFloat(FRACTION,position.fraction).apply();
    }
}
