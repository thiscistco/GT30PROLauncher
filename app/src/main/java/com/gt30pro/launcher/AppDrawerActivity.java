package com.gt30pro.launcher;

import android.os.Bundle;

/** Laci aplikasi: daftar aplikasi terpasang pada profil ini + pencarian. */
public class AppDrawerActivity extends PageSwipeActivity {

    private AppUi ui;
    private android.webkit.WebView sharedDrawer;
    private String iconSize, fontSize;
    private boolean rendererGone,resumed;
    private static final String SHARED_DRAWER_URL="https://super.gt30.local/super-app.html";
    private InstalledDrawerSurface installedDrawer;
    private ModuleGridSurface moduleGrid;
    private SuperSearchSurface searchSurface;
    private boolean drawerMode=true;
    @Override protected boolean supportsVoice() { return true; }

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ui=new AppUi(this); ui.window(this);
        iconSize=SharedAppearance.choice(this,SharedAppearance.ICON); fontSize=SharedAppearance.choice(this,SharedAppearance.FONT);
        sharedDrawer=new android.webkit.WebView(this); sharedDrawer.setTag("shared_page_surface"); sharedDrawer.setBackgroundColor(ui.canvas);
        android.webkit.WebSettings settings=sharedDrawer.getSettings();
        settings.setJavaScriptEnabled(false); settings.setDomStorageEnabled(false); settings.setCacheMode(android.webkit.WebSettings.LOAD_NO_CACHE);
        settings.setAllowFileAccess(false); settings.setAllowContentAccess(false);
        settings.setAllowFileAccessFromFileURLs(false); settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setGeolocationEnabled(false); settings.setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        sharedDrawer.setWebViewClient(new SharedDrawerClient()); setContentView(sharedDrawer);
        drawerMode=savedInstanceState==null || savedInstanceState.getBoolean("shared_drawer_mode",true);
        installedDrawer=new InstalledDrawerSurface(this);installedDrawer.restoreState(savedInstanceState);installedDrawer.setVisible(drawerMode);
        moduleGrid=new ModuleGridSurface(this, this::cancelPendingSwipe);moduleGrid.setVisible(!drawerMode);
        searchSurface=new SuperSearchSurface(this, this::openCurrentSettings);searchSurface.setVisible(!drawerMode);
        sharedDrawer.loadUrl(SHARED_DRAWER_URL+switchHash(false));
    }

    private String switchHash(boolean animate) {
        return "#"+(ui.dark?"dark":"light")+"-"+(drawerMode?"drawer":"super")+(animate && android.animation.ValueAnimator.areAnimatorsEnabled()?"":"-idle");
    }
    void setPage(boolean drawer,boolean animate) {
        if(drawerMode==drawer)return; drawerMode=drawer;
        if(installedDrawer!=null)installedDrawer.setVisible(drawerMode);
        if(moduleGrid!=null)moduleGrid.setVisible(!drawerMode);
        if(searchSurface!=null)searchSurface.setVisible(!drawerMode);
        if(sharedDrawer!=null) sharedDrawer.loadUrl(SHARED_DRAWER_URL+switchHash(animate));
    }
    @Override protected boolean isDrawerPage() { return drawerMode; }
    @Override protected void onSaveInstanceState(Bundle state) { state.putBoolean("shared_drawer_mode",drawerMode); if(installedDrawer!=null)installedDrawer.saveState(state); super.onSaveInstanceState(state); }
    @Override protected void onActivityResult(int request,int result,android.content.Intent data){super.onActivityResult(request,result,data);if(installedDrawer!=null)installedDrawer.activityResult(request,result,data);}
    @Override public void onBackPressed() { if(!drawerMode) setPage(true,true); else super.onBackPressed(); }
    @Override protected void onResume() {
        super.onResume(); resumed=true;
        if(rendererGone) { recoverSharedDrawer(); return; }
        AppUi current = new AppUi(this);
        if (ui != null && (ui.dark != current.dark || !ui.choice.equals(current.choice) || !iconSize.equals(SharedAppearance.choice(this,SharedAppearance.ICON)) || !fontSize.equals(SharedAppearance.choice(this,SharedAppearance.FONT)))) { recreate(); return; }
        if(sharedDrawer!=null) sharedDrawer.onResume();
        if(sharedDrawer==null) return;
        if(installedDrawer!=null)installedDrawer.onResume();
        if(moduleGrid!=null)moduleGrid.onResume();
        if(searchSurface!=null)searchSurface.onResume();
    }
    private void recoverSharedDrawer() {
        if(!rendererGone || isFinishing() || isDestroyed()) return;
        rendererGone=false; recreate();
    }
    private boolean handleSharedDrawerGone(android.webkit.WebView view) {
        return WebViewRecovery.handle(view,sharedDrawer,()->{
            sharedDrawer=null; rendererGone=true;
            if(resumed) recoverSharedDrawer();
        });
    }

    @Override protected void onPause() { resumed=false; if(installedDrawer!=null)installedDrawer.onPause(); if(searchSurface!=null)searchSurface.onPause(); if(sharedDrawer!=null) sharedDrawer.onPause(); super.onPause(); }
    @Override protected void onDestroy() { if(installedDrawer!=null){installedDrawer.destroy();installedDrawer=null;}
        if(moduleGrid!=null){moduleGrid.destroy();moduleGrid=null;}
        if(searchSurface!=null){searchSurface.destroy();searchSurface=null;}
        if(sharedDrawer!=null) { sharedDrawer.stopLoading(); android.view.ViewParent parent=sharedDrawer.getParent();
            if(parent instanceof android.view.ViewGroup) ((android.view.ViewGroup)parent).removeView(sharedDrawer); sharedDrawer.destroy(); sharedDrawer=null; } super.onDestroy(); }
    private void openCurrentSettings() {
        if (!drawerMode) { startActivity(new android.content.Intent(this,LauncherSettingsActivity.class)); return; }
        try { startActivity(new android.content.Intent(android.provider.Settings.ACTION_SETTINGS)); }
        catch (android.content.ActivityNotFoundException | SecurityException e) { android.widget.Toast.makeText(this,"Pengaturan perangkat tidak tersedia.",android.widget.Toast.LENGTH_SHORT).show(); }
    }
    private final class SharedDrawerClient extends android.webkit.WebViewClient {
        @Override public boolean onRenderProcessGone(android.webkit.WebView view,android.webkit.RenderProcessGoneDetail detail) {
            return handleSharedDrawerGone(view);
        }
        private boolean handleNavigation(String url,boolean mainFrame) {
            android.net.Uri uri=android.net.Uri.parse(url);
            if(mainFrame && "https".equals(uri.getScheme()) && "super.gt30.local".equals(uri.getHost()) && uri.getPort()==-1 && uri.getQuery()==null && uri.getFragment()==null) {
                if("/open-super".equals(uri.getPath())) setPage(false,true);
                else if("/open-drawer".equals(uri.getPath())) setPage(true,true);
                else if("/open-settings".equals(uri.getPath())) openCurrentSettings();
            }
            return true;
        }
        @Override public boolean shouldOverrideUrlLoading(android.webkit.WebView view,android.webkit.WebResourceRequest request) { return handleNavigation(request.getUrl().toString(),request.isForMainFrame()); }
        @Override public boolean shouldOverrideUrlLoading(android.webkit.WebView view,String url) { return handleNavigation(url,true); }
        @Override public android.webkit.WebResourceResponse shouldInterceptRequest(android.webkit.WebView view,android.webkit.WebResourceRequest request) {
            android.net.Uri uri=request.getUrl(); String path=uri.getPath();
            if("https".equals(uri.getScheme()) && "super.gt30.local".equals(uri.getHost()) && uri.getPort()==-1 && path!=null &&
               ("/super-app.html".equals(path) || "/super-app.css".equals(path) || "/theme-tokens.css".equals(path) || "/assets/fonts/Nunito.ttf".equals(path))) {
                try { return new android.webkit.WebResourceResponse(path.endsWith(".html")?"text/html":path.endsWith(".ttf")?"font/ttf":"text/css","UTF-8",SharedDockStyles.open(AppDrawerActivity.this,path)); }
                catch(java.io.IOException ignored) { }
            }
            return new android.webkit.WebResourceResponse("text/plain","UTF-8",403,"Forbidden",java.util.Collections.emptyMap(),new java.io.ByteArrayInputStream(new byte[0]));
        }
    }
    @Override public void finish() {
        super.finish(); PageTransition.back(this);
    }
    void openSuper() { setPage(false,true); }
    @Override protected void switchPageBySwipe() { setPage(!drawerMode,true); }
    @Override protected void onPageBodySwipe(boolean left){
        if(!drawerMode){if(left)setPage(true,true);return;}
        if(left){if(installedDrawer!=null)installedDrawer.movePage(1);}
        else if(installedDrawer==null || !installedDrawer.movePage(-1))setPage(false,true);
    }
}
