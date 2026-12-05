package com.gt30pro.launcher;

import android.view.ViewGroup;
import android.webkit.WebView;

/** Verifies the renderer-exit path removes and destroys the affected view. */
public final class WebViewRecoveryTest {
    private static void ok(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args){
        final int[] callbacks={0};
        WebViewRecovery.OnGone countGone=new WebViewRecovery.OnGone(){@Override public void run(){callbacks[0]++;}};
        WebView current=new WebView();ViewGroup parent=new ViewGroup();current.setParent(parent);
        boolean handled=WebViewRecovery.handle(current,current,countGone);
        ok(handled,"renderer exit is handled");
        ok(parent.removed==current && current.getParent()==null,"affected WebView is removed from its parent");
        ok(current.destroys==1,"affected WebView is destroyed");
        ok(callbacks[0]==1,"current renderer loss requests Activity recovery exactly once");

        WebView stale=new WebView(),active=new WebView();ViewGroup staleParent=new ViewGroup();stale.setParent(staleParent);callbacks[0]=0;
        ok(WebViewRecovery.handle(stale,active,countGone),"stale renderer exit is also handled");
        ok(staleParent.removed==stale && stale.destroys==1,"stale WebView is cleaned up");
        ok(callbacks[0]==0,"stale callback cannot recreate the current page");
        ok(WebViewRecovery.handle(null,active,null),"null renderer callback is safe");
        System.out.println("WebView renderer loss is handled, detached, destroyed and recovered once");
    }
}