package com.gt30pro.launcher;

import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.ImageButton;
import android.widget.TextView;

import java.util.List;

/** Laci aplikasi: daftar semua aplikasi terpasang + pencarian. */
public class AppDrawerActivity extends PageSwipeActivity {

    private AppGridAdapter adapter;
    private AppUi ui;
    private List<AppInfo> apps;
    private boolean frequent;
    private android.widget.ImageButton sortButton;
    private int generation;
    private android.webkit.WebView sharedDrawer;
    private String iconSize, fontSize;
    private boolean rendererGone,resumed;
    private static final String SHARED_DRAWER_URL="https://super.gt30.local/super-app.html";
    private InstalledDrawerSurface installedDrawer;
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
        sharedDrawer.loadUrl(SHARED_DRAWER_URL+switchHash(false));
    }
    /** The previous drawer is kept for later rebuilding; no app data is removed. */
    private void createPreviousList() {
        setContentView(R.layout.activity_app_drawer);

        ui = new AppUi(this); ui.window(this);
        ImageView wallpaper = findViewById(R.id.wallpaper);
        wallpaper.setVisibility(View.GONE);

        View root = findViewById(R.id.root);
        android.widget.LinearLayout content = findViewById(R.id.content);
        root.setBackgroundColor(ui.canvas);
        AppUi.pageInsets(root,content,24);

        Typeface font = AppUi.nunito(this);
        content.removeView(findViewById(R.id.back)); content.removeView(findViewById(R.id.drawer_title));
        android.widget.LinearLayout header=ui.header(this, font, "Semua Aplikasi"); header.setTag("page_switch_header");
        header.removeViewAt(1);
        android.widget.ImageButton drawerIcon=ui.icon(this,R.drawable.ic_dock_grid,"Kembali ke daftar aplikasi");
        drawerIcon.setOnClickListener(v->{ EditText search=findViewById(R.id.search); search.setText(""); ((GridView)findViewById(R.id.grid)).smoothScrollToPosition(0); });
        header.addView(drawerIcon,new android.widget.LinearLayout.LayoutParams(dp(48),dp(48)));
        EditText searchBox = findViewById(R.id.search); content.removeView(searchBox); searchBox.setTypeface(font);
        searchBox.setSingleLine(true); searchBox.setHint("Cari..."); searchBox.setContentDescription("Cari aplikasi");
        searchBox.setTextColor(ui.ink); searchBox.setHintTextColor(ui.muted); ui.soft(searchBox,ui.card,true); searchBox.setPaddingRelative(dp(14),0,dp(14),0); searchBox.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
        android.graphics.drawable.Drawable searchIcon=getDrawable(R.drawable.ic_notes_search).mutate(); searchIcon.setTint(ui.muted); searchIcon.setBounds(0,0,dp(18),dp(18));
        searchBox.setCompoundDrawablesRelative(searchIcon,null,null,null); searchBox.setCompoundDrawablePadding(dp(4));
        header.addView(searchBox,new android.widget.LinearLayout.LayoutParams(0,dp(48),1));
        frequent=getPreferences(MODE_PRIVATE).getBoolean("frequent",false);
        sortButton=ui.icon(this,R.drawable.ic_sort_alpha,"Urutkan aplikasi"); updateSortButton();
        sortButton.setOnClickListener(v->toggleSort());
        sortButton.setOnLongClickListener(v->{ confirmResetUsage(); return true; });
        header.addView(sortButton,new android.widget.LinearLayout.LayoutParams(dp(48),dp(48))); content.addView(header,0);
        TextView favoriteHint=new TextView(this); favoriteHint.setText("Tekan lama aplikasi untuk menambah atau menghapus favorit."); favoriteHint.setTextColor(ui.muted); favoriteHint.setTextSize(12); favoriteHint.setPadding(0,dp(4),0,dp(4)); content.addView(favoriteHint,1);
        addDock();

        GridView grid = findViewById(R.id.grid);
        grid.setClipToPadding(false); grid.setPadding(grid.getPaddingLeft(),grid.getPaddingTop(),grid.getPaddingRight(),dp(90));
        adapter = new AppGridAdapter(this);
        adapter.setTextColor(ui.ink); adapter.setFavoriteColor(ui.red);
        grid.setAdapter(adapter);
        grid.setOnItemClickListener((parent, view, position, id) -> {
            AppInfo info = adapter.getItem(position);
            if (InstalledApps.launch(this,info.component)) overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            else android.widget.Toast.makeText(this,"Aplikasi tidak tersedia.",android.widget.Toast.LENGTH_SHORT).show();
        });

        grid.setOnItemLongClickListener((parent,view,position,id)->{
            AppInfo app=adapter.getItem(position); java.util.Set<String> favorites=favorites(); boolean marked=favorites.contains(app.packageName);
            ui.dialog(this).setTitle(app.label).setItems(new String[]{marked?"Hapus dari favorit":"Tambahkan ke favorit"},(d,w)->{
                if(marked) favorites.remove(app.packageName); else favorites.add(app.packageName);
                if(getSharedPreferences("launcher_favorites",MODE_PRIVATE).edit().putStringSet("apps",favorites).commit()) applySort();
                else android.widget.Toast.makeText(this,"Favorit tidak dapat disimpan.",android.widget.Toast.LENGTH_LONG).show();
            }).setNegativeButton("Batal",null).show(); return true;
        });

        EditText search = findViewById(R.id.search);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.setQuery(s);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        loadApps();
    }

    private String switchHash(boolean animate) {
        return "#"+(ui.dark?"dark":"light")+"-"+(drawerMode?"drawer":"super")+(animate && android.animation.ValueAnimator.areAnimatorsEnabled()?"":"-idle");
    }
    void setPage(boolean drawer,boolean animate) {
        if(drawerMode==drawer)return; drawerMode=drawer;
        if(installedDrawer!=null)installedDrawer.setVisible(drawerMode);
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
        if(apps!=null) applySort();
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

    @Override protected void onPause() { resumed=false; if(installedDrawer!=null)installedDrawer.onPause(); if(sharedDrawer!=null) sharedDrawer.onPause(); super.onPause(); }
    @Override protected void onDestroy() { if(installedDrawer!=null){installedDrawer.destroy();installedDrawer=null;}
        if(sharedDrawer!=null) { sharedDrawer.stopLoading(); android.view.ViewParent parent=sharedDrawer.getParent();
            if(parent instanceof android.view.ViewGroup) ((android.view.ViewGroup)parent).removeView(sharedDrawer);
            sharedDrawer.destroy(); sharedDrawer=null; }
        super.onDestroy();
    }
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
    private void addDock() {
        android.widget.FrameLayout root=findViewById(android.R.id.content);
        android.widget.HorizontalScrollView dock=new android.widget.HorizontalScrollView(this); dock.setTag("drawer_voice_dock");
        dock.setHorizontalScrollBarEnabled(false); dock.setFillViewport(false); dock.setClipToPadding(false);
        android.widget.LinearLayout row=new android.widget.LinearLayout(this); row.setGravity(android.view.Gravity.CENTER_VERTICAL); row.setPadding(dp(4),0,dp(4),0); row.setClipChildren(false);
        dock.addView(row,new android.widget.FrameLayout.LayoutParams(-2,dp(64)));
        android.widget.LinearLayout pageSwitch=new android.widget.LinearLayout(this);
        pageSwitch.setOrientation(android.widget.LinearLayout.HORIZONTAL); pageSwitch.setPadding(dp(4),dp(4),dp(4),dp(4));
        pageSwitch.setClipChildren(false); ui.soft(pageSwitch,ui.canvas,true,14f);
        TextView superButton=switchButton("Super App",false,v->openSuper());
        TextView drawer=switchButton("App Drawer",true,v->{ EditText search=findViewById(R.id.search); search.setText(""); ((GridView)findViewById(R.id.grid)).smoothScrollToPosition(0); });
        pageSwitch.addView(superButton,new android.widget.LinearLayout.LayoutParams(0,dp(40),1));
        pageSwitch.addView(drawer,new android.widget.LinearLayout.LayoutParams(0,dp(40),1));
        row.addView(pageSwitch,new android.widget.LinearLayout.LayoutParams(dp(224),dp(48)));
        ImageButton settings=dockButton(R.drawable.ic_dock_settings,"Pengaturan perangkat",v->{ try { startActivity(new android.content.Intent(android.provider.Settings.ACTION_SETTINGS)); } catch(android.content.ActivityNotFoundException | SecurityException e) { android.widget.Toast.makeText(this,"Pengaturan perangkat tidak tersedia.",android.widget.Toast.LENGTH_SHORT).show(); } });
        android.widget.LinearLayout.LayoutParams settingsParams=new android.widget.LinearLayout.LayoutParams(dp(48),dp(48)); settingsParams.leftMargin=dp(8); row.addView(settings,settingsParams);
        root.addView(dock,new android.widget.FrameLayout.LayoutParams(1,dp(64))); dock.setElevation(3*getResources().getDisplayMetrics().density);
        Runnable position=()->{
            View fab=root.findViewWithTag("voice_fab"); if(fab==null || fab.getWidth()==0 || root.getWidth()==0) return;
            int[] rp=new int[2],fp=new int[2]; root.getLocationOnScreen(rp); fab.getLocationOnScreen(fp);
            int inset=dp(4), visible=VoiceController.floatingTranscriptVisibleLeft(root,fab);
            int left=Math.max(0,visible-inset),right=Math.max(left,fp[0]-rp[0]-dp(8));
            int top=Math.max(0,fp[1]-rp[1]+(fab.getHeight()-dp(64))/2);
            android.widget.FrameLayout.LayoutParams lp=(android.widget.FrameLayout.LayoutParams)dock.getLayoutParams();
            int width=Math.max(1,right-left);
            if(lp.width!=width || lp.leftMargin!=left || lp.topMargin!=top) { lp.width=width; lp.leftMargin=left; lp.topMargin=top; dock.setLayoutParams(lp); }
        };
        root.getViewTreeObserver().addOnGlobalLayoutListener(position::run); root.post(position);
    }
    private TextView switchButton(String label,boolean selected,View.OnClickListener listener) {
        TextView button=new TextView(this); button.setText(label); button.setTextSize(12); button.setTextColor(ui.ink);
        button.setTypeface(AppUi.nunito(this),Typeface.BOLD);
        button.setGravity(android.view.Gravity.CENTER); button.setSingleLine(true); button.setOnClickListener(listener);
        button.setContentDescription(label+(selected?", halaman aktif":"")); button.setSelected(selected);
        if(selected) button.setBackground(new ClockSurfaceDrawable(getResources().getDisplayMetrics().density,ui.canvas,ui.dark,false,false,10f,null,true,false));
        return button;
    }

    private android.widget.ImageButton dockButton(int icon,String label,View.OnClickListener listener) {
        android.widget.ImageButton b=new android.widget.ImageButton(this); b.setImageResource(icon); b.setColorFilter(ui.ink); b.setScaleType(ImageView.ScaleType.FIT_XY);
        b.setPadding(dp(12),dp(12),dp(12),dp(12)); b.setContentDescription(label); b.setTooltipText(label); b.setOnClickListener(listener); ui.soft(b,ui.control,false); return b;
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    private java.util.Set<String> favorites() { return new java.util.HashSet<>(getSharedPreferences("launcher_favorites",MODE_PRIVATE).getStringSet("apps",java.util.Collections.emptySet())); }
    private void updateSortButton() {
        sortButton.setImageResource(frequent?R.drawable.ic_sort_favorite:R.drawable.ic_sort_alpha);
        String label=frequent?"Urutan favorit berdasarkan frekuensi; ketuk untuk abjad":"Urutan abjad; ketuk untuk favorit berdasarkan frekuensi";
        sortButton.setContentDescription(label+". Tekan lama untuk reset hitungan"); sortButton.setTooltipText(label);
    }
    private void toggleSort() {
        frequent=!frequent;
        getPreferences(MODE_PRIVATE).edit().putBoolean("frequent",frequent).apply();
        updateSortButton(); applySort();
    }
    private void confirmResetUsage() {
        ui.dialog(this).setTitle("Reset hitungan?").setMessage("Hanya hitungan pembukaan dari launcher ini yang dihapus.")
            .setNegativeButton("Batal",null).setPositiveButton("Reset",(d,w)->{getSharedPreferences("launcher_app_usage",MODE_PRIVATE).edit().clear().apply(); applySort();}).show();
    }
    @Override protected void switchPageBySwipe() { setPage(!drawerMode,true); }
    @Override protected void onPageBodySwipe(boolean left){
        if(!drawerMode){if(left)setPage(true,true);return;}
        if(left){if(installedDrawer!=null)installedDrawer.movePage(1);}
        else if(installedDrawer==null || !installedDrawer.movePage(-1))setPage(false,true);
    }
    private void applySort() {
        if(apps==null || adapter==null) return;
        android.content.SharedPreferences usage=getSharedPreferences("launcher_app_usage",MODE_PRIVATE);
        java.util.Set<String> marked=favorites();
        java.util.ArrayList<AppInfo> sorted=new java.util.ArrayList<>(apps);
        java.util.Collections.sort(sorted,(a,b)->AppSort.compare(a.label,a.component,usage.getLong(a.packageName,0),b.label,b.component,usage.getLong(b.packageName,0),frequent));
        adapter.setFavorites(marked); adapter.setApps(sorted);
    }
    private void loadApps() {
        final int token=++generation;
        new Thread(() -> {
            List<AppInfo> found; try { found=InstalledApps.load(getApplicationContext()); } catch(RuntimeException e) { found=null; }
            final List<AppInfo> loaded=found;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed() || token!=generation) return;
                if(loaded==null) { android.widget.Toast.makeText(this,"Daftar aplikasi tidak dapat dibaca.",android.widget.Toast.LENGTH_LONG).show(); return; }
                apps=loaded; applySort();
            });
        },"drawer-catalog").start();
    }
}
