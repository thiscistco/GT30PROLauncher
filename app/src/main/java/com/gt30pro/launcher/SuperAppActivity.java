package com.gt30pro.launcher;

import android.content.Intent;
import android.os.Bundle;

/** Pusat aplikasi bawaan dalam grid. */
public class SuperAppActivity extends PageSwipeActivity {
    private AppUi ui;
    private ModuleGridSurface moduleGrid;
    private SuperSearchSurface searchSurface;
    private boolean rendererGone,resumed;
    private InstalledDrawerSurface installedDrawer;
    private boolean drawerMode;
    private String iconSize, fontSize;
    private android.webkit.WebView sharedSuper;
    private static final String SHARED_SUPER_URL="https://super.gt30.local/super-app.html";
    @Override protected boolean supportsVoice() { return true; }
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ui=new AppUi(this,true); ui.window(this);
        iconSize=SharedAppearance.choice(this,SharedAppearance.ICON); fontSize=SharedAppearance.choice(this,SharedAppearance.FONT);
        sharedSuper=new android.webkit.WebView(this);
        sharedSuper.setTag("shared_page_surface");
        sharedSuper.setBackgroundColor(ui.canvas);
        android.webkit.WebSettings settings=sharedSuper.getSettings();
        settings.setJavaScriptEnabled(false); settings.setDomStorageEnabled(false); settings.setCacheMode(android.webkit.WebSettings.LOAD_NO_CACHE);
        settings.setAllowFileAccess(false); settings.setAllowContentAccess(false);
        settings.setAllowFileAccessFromFileURLs(false); settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setGeolocationEnabled(false); settings.setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        sharedSuper.setWebViewClient(new SharedSuperClient());
        setContentView(sharedSuper);
        drawerMode=savedInstanceState!=null && savedInstanceState.getBoolean("shared_drawer_mode",false);
        installedDrawer=new InstalledDrawerSurface(this);installedDrawer.restoreState(savedInstanceState);installedDrawer.setVisible(drawerMode);
        searchSurface=new SuperSearchSurface(this, this::openCurrentSettings);searchSurface.setVisible(!drawerMode);
        moduleGrid=new ModuleGridSurface(this, this::cancelPendingSwipe);moduleGrid.setVisible(!drawerMode);
        sharedSuper.loadUrl(SHARED_SUPER_URL+switchHash(false));
    }

    private String switchHash(boolean animate) {
        return "#"+(ui.dark?"dark":"light")+"-"+(drawerMode?"drawer":"super")+(animate && android.animation.ValueAnimator.areAnimatorsEnabled()?"":"-idle");
    }
    void setPage(boolean drawer,boolean animate) {
        if(drawerMode==drawer)return; drawerMode=drawer;
        if(installedDrawer!=null)installedDrawer.setVisible(drawerMode);
        if(searchSurface!=null)searchSurface.setVisible(!drawerMode);
        if(moduleGrid!=null)moduleGrid.setVisible(!drawerMode);
        if(sharedSuper!=null) sharedSuper.loadUrl(SHARED_SUPER_URL+switchHash(animate));
    }
    @Override protected boolean isDrawerPage() { return drawerMode; }
    @Override protected void onSaveInstanceState(Bundle state) { state.putBoolean("shared_drawer_mode",drawerMode); if(installedDrawer!=null)installedDrawer.saveState(state); super.onSaveInstanceState(state); }
    @Override protected void onActivityResult(int request,int result,android.content.Intent data){super.onActivityResult(request,result,data);if(installedDrawer!=null)installedDrawer.activityResult(request,result,data);}
    @Override public void onBackPressed() { if(drawerMode) setPage(false,true); else super.onBackPressed(); }
    @Override protected void onResume() {
        super.onResume(); resumed=true;
        if(rendererGone) { recoverSharedSuper(); return; }
        AppUi current = new AppUi(this);
        if (ui != null && (ui.dark != current.dark || !ui.choice.equals(current.choice) || !iconSize.equals(SharedAppearance.choice(this,SharedAppearance.ICON)) || !fontSize.equals(SharedAppearance.choice(this,SharedAppearance.FONT)))) { recreate(); return; }
        if(sharedSuper!=null) sharedSuper.onResume();
        if(sharedSuper==null) return;
        if(installedDrawer!=null)installedDrawer.onResume();
        if(searchSurface!=null)searchSurface.onResume();
        if(moduleGrid!=null)moduleGrid.onResume();
    }
    private void recoverSharedSuper() {
        if(!rendererGone || isFinishing() || isDestroyed()) return;
        rendererGone=false; recreate();
    }
    private boolean handleSharedSuperGone(android.webkit.WebView view) {
        return WebViewRecovery.handle(view,sharedSuper,()->{
            sharedSuper=null; rendererGone=true;
            if(resumed) recoverSharedSuper();
        });
    }
    @Override public void finish() { super.finish(); PageTransition.back(this); }
    @Override protected void onPause() { resumed=false; if(installedDrawer!=null)installedDrawer.onPause(); if(searchSurface!=null)searchSurface.onPause(); if(sharedSuper!=null) sharedSuper.onPause(); super.onPause(); }
    @Override protected void onDestroy() { if(installedDrawer!=null){installedDrawer.destroy();installedDrawer=null;} if(searchSurface!=null){searchSurface.destroy();searchSurface=null;} if(moduleGrid!=null){moduleGrid.destroy();moduleGrid=null;} if(sharedSuper!=null) { sharedSuper.stopLoading(); android.view.ViewParent parent=sharedSuper.getParent(); if(parent instanceof android.view.ViewGroup) ((android.view.ViewGroup)parent).removeView(sharedSuper); sharedSuper.destroy(); sharedSuper=null; } super.onDestroy(); }
    private void openCurrentSettings() {
        if (!drawerMode) { startActivity(new android.content.Intent(this,LauncherSettingsActivity.class)); return; }
        try { startActivity(new android.content.Intent(android.provider.Settings.ACTION_SETTINGS)); }
        catch (android.content.ActivityNotFoundException | SecurityException e) { android.widget.Toast.makeText(this,"Pengaturan perangkat tidak tersedia.",android.widget.Toast.LENGTH_SHORT).show(); }
    }
    private final class SharedSuperClient extends android.webkit.WebViewClient {
        @Override public boolean onRenderProcessGone(android.webkit.WebView view,android.webkit.RenderProcessGoneDetail detail) {
            return handleSharedSuperGone(view);
        }
        private boolean handleNavigation(String url, boolean mainFrame) {
            android.net.Uri uri=android.net.Uri.parse(url);
            if(mainFrame && "https".equals(uri.getScheme()) && "super.gt30.local".equals(uri.getHost()) && uri.getPort()==-1 && uri.getQuery()==null && uri.getFragment()==null) {
                if("/open-drawer".equals(uri.getPath())) setPage(true,true);
                else if("/open-super".equals(uri.getPath())) setPage(false,true);
                else if("/open-settings".equals(uri.getPath())) openCurrentSettings();
            }
            return true; // All other navigation remains blocked.
        }
        @Override public boolean shouldOverrideUrlLoading(android.webkit.WebView view,android.webkit.WebResourceRequest request) { return handleNavigation(request.getUrl().toString(),request.isForMainFrame()); }
        @Override public boolean shouldOverrideUrlLoading(android.webkit.WebView view,String url) { return handleNavigation(url,true); }
        @Override public android.webkit.WebResourceResponse shouldInterceptRequest(android.webkit.WebView view,android.webkit.WebResourceRequest request) {
            android.net.Uri uri=request.getUrl(); String path=uri.getPath();
            if("https".equals(uri.getScheme()) && "super.gt30.local".equals(uri.getHost()) && uri.getPort()==-1 && path!=null &&
               ("/super-app.html".equals(path) || "/super-app.css".equals(path) || "/theme-tokens.css".equals(path) || "/assets/fonts/Nunito.ttf".equals(path))) {
                try { return new android.webkit.WebResourceResponse(path.endsWith(".html")?"text/html":path.endsWith(".ttf")?"font/ttf":"text/css","UTF-8",SharedDockStyles.open(SuperAppActivity.this,path)); }
                catch(java.io.IOException ignored) { }
            }
            return new android.webkit.WebResourceResponse("text/plain","UTF-8",403,"Forbidden",java.util.Collections.emptyMap(),new java.io.ByteArrayInputStream(new byte[0]));
        }
    }
    @Override protected void switchPageBySwipe() { setPage(!drawerMode,true); }
    @Override protected void onPageBodySwipe(boolean left){
        if(!drawerMode){if(left)setPage(true,true);return;}
        if(left){if(installedDrawer!=null)installedDrawer.movePage(1);}
        else if(installedDrawer==null || !installedDrawer.movePage(-1))setPage(false,true);
    }
}
