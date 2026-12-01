package com.gt30pro.launcher;

import android.app.Activity;
import android.content.Intent;
import android.animation.ValueAnimator;

/** Paired slide/fade only for Super App and drawer navigation. */
final class PageTransition {
    static final String FROM_SUPER="drawer_from_super";
    static void openDrawer(Activity activity) {
        activity.startActivity(new Intent(activity,AppDrawerActivity.class).putExtra(FROM_SUPER,true));
        animate(activity,R.anim.drawer_enter,R.anim.super_exit);
    }
    static void openSuper(Activity activity) {
        activity.startActivity(new Intent(activity,SuperAppActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
    }
    static void back(Activity activity) { animate(activity,R.anim.super_enter,R.anim.drawer_exit); }
    private static void animate(Activity activity,int enter,int exit) {
        if(ValueAnimator.areAnimatorsEnabled()) activity.overridePendingTransition(enter,exit);
        else activity.overridePendingTransition(0,0);
    }
    private PageTransition() { }
}
