package com.gt30pro.launcher;

import android.view.ViewParent;
import android.view.ViewGroup;
import android.webkit.WebView;

/** A renderer-backed WebView cannot be reused after its render process exits.
 * Remove the affected view and let the Activity recreate its page instead of
 * allowing WebView's default unhandled-renderer path to stop the app. */
final class WebViewRecovery {
    interface OnGone { void run(); }
    private WebViewRecovery() {}
    static boolean handle(WebView gone,WebView current,OnGone onGone) {
        if(gone==null) return true;
        ViewParent parent=gone.getParent();
        if(parent instanceof ViewGroup) ((ViewGroup)parent).removeView(gone);
        gone.destroy();
        if(gone==current && onGone!=null) onGone.run();
        return true;
    }
}