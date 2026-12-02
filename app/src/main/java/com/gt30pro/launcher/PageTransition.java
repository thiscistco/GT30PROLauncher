package com.gt30pro.launcher;

import android.app.Activity;
import android.content.Intent;

/** Instant page changes; the shared switch animates independently. */
final class PageTransition {
    static final String FROM_SUPER="drawer_from_super";
    static final String FROM_DRAWER="super_from_drawer";
    static void openDrawer(Activity activity) {
        if(activity instanceof SuperAppActivity) ((SuperAppActivity)activity).prepareForDrawer();
        activity.startActivity(new Intent(activity,AppDrawerActivity.class).putExtra(FROM_SUPER,true));
        activity.overridePendingTransition(0,0);
    }
    static void openSuper(Activity activity) {
        activity.startActivity(new Intent(activity,SuperAppActivity.class).putExtra(FROM_DRAWER,true).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
        activity.overridePendingTransition(0,0);
    }
    static void back(Activity activity) { activity.overridePendingTransition(0,0); }
    private PageTransition() { }
}
