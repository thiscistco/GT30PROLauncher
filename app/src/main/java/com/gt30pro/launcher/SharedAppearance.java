package com.gt30pro.launcher;

import android.content.Context;

/** One visual scale for buttons, icons and type on rebuilt shared surfaces,
 * plus the shared grid dimensions for the Super App modules and the App Drawer. */
final class SharedAppearance {
    static final String PREFS="shared_appearance", BUTTON="button_size", ICON="icon_size", FONT="font_size";
    static final String GRID_COLUMNS="grid_columns", GRID_ROWS="grid_rows";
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
    /** Column count of both grids, clamped to 5-8; 6 by default. */
    static int gridColumns(Context context) {
        return GridGeometry.clampColumns(gridValue(context,GRID_COLUMNS,GridGeometry.COLUMNS_DEFAULT));
    }
    /** Row count of both grids, clamped to 7-12; 9 by default. */
    static int gridRows(Context context) {
        return GridGeometry.clampRows(gridValue(context,GRID_ROWS,GridGeometry.ROWS_DEFAULT));
    }
    private static int gridValue(Context context,String key,int fallback) {
        android.content.SharedPreferences prefs=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE);
        try { return prefs.getInt(key,fallback); }
        catch(ClassCastException e) { return fallback; }
    }
    static void setGridColumns(Context context,int value) {
        context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putInt(GRID_COLUMNS,GridGeometry.clampColumns(value)).apply();
    }
    static void setGridRows(Context context,int value) {
        context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putInt(GRID_ROWS,GridGeometry.clampRows(value)).apply();
    }
}
