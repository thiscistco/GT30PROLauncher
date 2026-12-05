package com.gt30pro.launcher;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.GridLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

/** Pusat aplikasi bawaan dalam grid. */
public class SuperAppActivity extends PageSwipeActivity {
    private WeatherController weather;
    private AppUi ui;
    private WeatherView weatherView;
    private GridLayout moduleGrid;
    private final java.util.WeakHashMap<View,android.graphics.drawable.Drawable> moduleBackgrounds=new java.util.WeakHashMap<>();
    private final java.util.WeakHashMap<View,String> moduleSizes=new java.util.WeakHashMap<>();
    private android.widget.EditText superSearch;
    private android.widget.LinearLayout suggestions;
    private ImageButton settingsButton;
    private boolean frequentSort;
    private ImageButton sortButton;
    private android.widget.HorizontalScrollView dock;
    private java.util.List<AppInfo> installedApps;
    private int loadGeneration;
    private android.webkit.WebView sharedSuper;
    private String iconSize, fontSize;
    private boolean rendererGone,resumed;
    private InstalledDrawerSurface installedDrawer;
    private boolean drawerMode;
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
        sharedSuper.loadUrl(SHARED_SUPER_URL+switchHash(false));
    }
    /** Retained while the list is rebuilt; not called and no existing data is reset. */
    private void createPreviousList() {
        setContentView(R.layout.activity_super_app);
        ui = new AppUi(this,true); ui.window(this);

        View root = findViewById(R.id.root);
        root.setBackgroundColor(ui.canvas);
        android.widget.LinearLayout content = findViewById(R.id.content);
        AppUi.pageInsets(root,content,24);

        Typeface font = AppUi.nunito(this);
        content.removeView(findViewById(R.id.back)); content.removeView(findViewById(R.id.super_title));
        android.widget.LinearLayout header=ui.header(this, font, "Super App"); header.setTag("page_switch_header");
        header.removeViewAt(1);
        ImageButton star=ui.icon(this,R.drawable.ic_notes_star,"Kembali ke daftar Super App");
        star.setOnClickListener(v -> resetSuperGrid()); header.addView(star,new android.widget.LinearLayout.LayoutParams(dp(48),dp(48)));
        superSearch=new android.widget.EditText(this); superSearch.setSingleLine(true); superSearch.setTextSize(14); superSearch.setTypeface(font); superSearch.setHint("Cari..."); superSearch.setContentDescription("Cari di Super App");
        android.graphics.drawable.Drawable searchIcon=getDrawable(R.drawable.ic_notes_search).mutate(); searchIcon.setTint(ui.muted); searchIcon.setBounds(0,0,dp(18),dp(18));
        superSearch.setCompoundDrawablesRelative(searchIcon,null,null,null); superSearch.setCompoundDrawablePadding(dp(4));
        superSearch.setTextColor(ui.ink); superSearch.setHintTextColor(ui.muted); ui.soft(superSearch,ui.card,true); superSearch.setPaddingRelative(dp(14),0,dp(14),0); superSearch.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
        header.addView(superSearch,new android.widget.LinearLayout.LayoutParams(0,dp(48),1));
        frequentSort=getSharedPreferences("super_app",MODE_PRIVATE).getBoolean("frequent_sort",false);
        sortButton=ui.icon(this,R.drawable.ic_sort_alpha,"Urutkan aplikasi");
        updateSortButton(); sortButton.setOnClickListener(v -> toggleSort()); header.addView(sortButton,new android.widget.LinearLayout.LayoutParams(dp(48),dp(48))); content.addView(header,0);
        suggestions=new android.widget.LinearLayout(this); suggestions.setOrientation(android.widget.LinearLayout.VERTICAL); suggestions.setVisibility(View.GONE); content.addView(suggestions,1);
        superSearch.addTextChangedListener(new android.text.TextWatcher(){ public void beforeTextChanged(CharSequence s,int st,int c,int a){} public void onTextChanged(CharSequence s,int st,int before,int count){renderSuggestions();} public void afterTextChanged(android.text.Editable e){} });

        GridLayout container = findViewById(R.id.modules_container); moduleGrid=container;
        addModule(container, R.drawable.ic_module_clock, "Jam Dunia", ClockActivity.class);
        addModule(container, R.drawable.ic_module_calendar, "Kalender", CalendarActivity.class);
        weatherView = new WeatherView(this, false);
        weatherView.setIconColor(ui.ink); weatherView.setClickable(true); ui.soft(weatherView,ui.control,false);
        GridLayout.LayoutParams weatherParams = new GridLayout.LayoutParams();
        weatherParams.width = 1; weatherParams.height = dp(76);
        container.addView(weatherView, weatherParams);
        weather = new WeatherController(this, weatherView);
        weatherView.setOpensDetails(true);
        weatherView.setContentDescription("Cuaca");
        weatherView.setOnClickListener(v -> openModule(WeatherActivity.class));
        addModule(container, R.drawable.ic_module_timetable, "Jadwal Mengajar", TimeTableActivity.class);
        addModule(container, R.drawable.ic_module_notes, "Catatan", NotesActivity.class);
        addModule(container, R.drawable.ic_module_farm, "Game", FarmEditorActivity.class);
        String[] ids={"clock","calendar","weather","timetable","notes","farm"};
        for (int i=0;i<ids.length;i++) container.getChildAt(i).setTag(ids[i]);
        sortModules(container);
        container.addOnLayoutChangeListener((v, l, t, r, b, oldL, oldT, oldR, oldB) -> {
            if (r - l != oldR - oldL) sizeGridCells(container);
        });
        container.post(() -> sizeGridCells(container));
        container.setClickable(true); container.setContentDescription("Area kosong Super App. Tekan lama untuk mengelola pintasan.");
        container.setOnLongClickListener(v->{showShortcutMenu(); return true;});
        View spacer=new View(this); spacer.setMinimumHeight(dp(110)); spacer.setContentDescription("Area kosong Super App. Tekan lama untuk mengelola pintasan."); spacer.setFocusable(true); spacer.setClickable(true);
        spacer.setOnLongClickListener(v->{showShortcutMenu(); return true;});
        content.addView(spacer,new android.widget.LinearLayout.LayoutParams(-1,dp(110),1));
        addDock();
    }

    private String switchHash(boolean animate) {
        return "#"+(ui.dark?"dark":"light")+"-"+(drawerMode?"drawer":"super")+(animate && android.animation.ValueAnimator.areAnimatorsEnabled()?"":"-idle");
    }
    void setPage(boolean drawer,boolean animate) {
        if(drawerMode==drawer)return; drawerMode=drawer;
        if(installedDrawer!=null)installedDrawer.setVisible(drawerMode);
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
    @Override protected void onPause() { resumed=false; if(installedDrawer!=null)installedDrawer.onPause(); if(sharedSuper!=null) sharedSuper.onPause(); if (weather != null) weather.pause(); super.onPause(); }
    @Override protected void onDestroy() { if(installedDrawer!=null){installedDrawer.destroy();installedDrawer=null;} if(sharedSuper!=null) { sharedSuper.stopLoading(); android.view.ViewParent parent=sharedSuper.getParent(); if(parent instanceof android.view.ViewGroup) ((android.view.ViewGroup)parent).removeView(sharedSuper); sharedSuper.destroy(); sharedSuper=null; } super.onDestroy(); }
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
    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (weather != null) weather.permissionResult(requestCode);
    }

    private void addModule(GridLayout grid, int icon, String name, Class<?> activity) {
        ImageButton button = new ImageButton(this);
        button.setImageResource(icon);
        button.setColorFilter(ui.ink);
        button.setScaleType(ImageView.ScaleType.FIT_XY);
        button.setPadding(dp(13), dp(13), dp(13), dp(13));
        ui.soft(button,ui.control,false);
        button.setContentDescription(name);
        button.setOnClickListener(v -> openModule(activity));
        GridLayout.LayoutParams params = new GridLayout.LayoutParams();
        params.width = 1;
        params.height = dp(76);
        grid.addView(button, params);
    }

    private void sizeGridCells(GridLayout grid) {
        int width = grid.getWidth();
        if (width <= 0) return;
        android.util.DisplayMetrics metrics=getResources().getDisplayMetrics();
        float density=metrics.density;
        int target=SharedSearchGeometry.appButtonPixels(metrics,SharedAppearance.iconScale(this));
        SuperGridGeometry geometry=new SuperGridGeometry(width,target,density);
        if(grid.getTranslationX()!=0f) grid.setTranslationX(0f);
        for(int i=0;i<grid.getChildCount();i++) {
            View child=grid.getChildAt(i); int column=i%SuperGridGeometry.COLUMNS;
            int cellWidth=geometry.width[column], cellHeight=geometry.rowHeight, plateWidth=geometry.plate;
            int offset=geometry.left[column]-geometry.start[column];
            GridLayout.LayoutParams params=(GridLayout.LayoutParams)child.getLayoutParams();
            if(params.width!=cellWidth || params.height!=cellHeight) { params.width=cellWidth; params.height=cellHeight; child.setLayoutParams(params); }
            android.graphics.drawable.Drawable base=moduleBackgrounds.get(child);
            if(base==null) { base=child.getBackground(); if(base!=null) moduleBackgrounds.put(child,base); }
            String signature=cellWidth+":"+cellHeight+":"+plateWidth+":"+offset;
            if(base!=null && !signature.equals(moduleSizes.get(child))) {
                child.setBackground(new android.graphics.drawable.InsetDrawable(base,offset,0,cellWidth-offset-plateWidth,cellHeight-plateWidth));
                moduleSizes.put(child,signature);
            }
            int pad=Math.max(0,Math.round(plateWidth*.25f));
            child.setPadding(offset+pad,pad,cellWidth-offset-plateWidth+pad,cellHeight-plateWidth+pad);
        }
    }

    private void addDock() {
        android.widget.FrameLayout root=findViewById(android.R.id.content);
        dock=new android.widget.HorizontalScrollView(this); dock.setTag("super_voice_dock");
        dock.setHorizontalScrollBarEnabled(false); dock.setFillViewport(false); dock.setClipToPadding(false);
        android.widget.LinearLayout row=new android.widget.LinearLayout(this); row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(dp(4),0,dp(4),0); row.setClipChildren(false); dock.addView(row,new android.widget.FrameLayout.LayoutParams(-2,dp(64)));
        ImageButton superButton=dockButton(R.drawable.ic_dock_star,"Super App",v->resetSuperGrid());
        superButton.setSelected(true); row.addView(superButton,new android.widget.LinearLayout.LayoutParams(dp(48),dp(48)));
        ImageButton drawer=dockButton(R.drawable.ic_dock_grid,"Semua aplikasi di perangkat",v->PageTransition.openDrawer(this));
        android.widget.LinearLayout.LayoutParams drawerParams=new android.widget.LinearLayout.LayoutParams(dp(48),dp(48)); drawerParams.leftMargin=dp(8); row.addView(drawer,drawerParams);
        ImageButton settings=dockButton(R.drawable.ic_dock_settings,"Setelan Super App",v->startActivity(new Intent(this,LauncherSettingsActivity.class))); settingsButton=settings;
        android.widget.LinearLayout.LayoutParams settingsParams=new android.widget.LinearLayout.LayoutParams(dp(48),dp(48)); settingsParams.leftMargin=dp(8); row.addView(settings,settingsParams);
        root.addView(dock,new android.widget.FrameLayout.LayoutParams(1,dp(64))); dock.setElevation(3*getResources().getDisplayMetrics().density);
        Runnable position=()->{
            View fab=root.findViewWithTag("voice_fab"); if(fab==null || fab.getWidth()==0 || root.getWidth()==0) return;
            int[] rp=new int[2],fp=new int[2]; root.getLocationOnScreen(rp); fab.getLocationOnScreen(fp);
            int inset=dp(4), visible=VoiceController.floatingTranscriptVisibleLeft(root,fab);
            int left=Math.max(0,visible-inset), right=Math.max(left,fp[0]-rp[0]-dp(8));
            int top=Math.max(0,fp[1]-rp[1]+(fab.getHeight()-dp(64))/2);
            android.widget.FrameLayout.LayoutParams lp=(android.widget.FrameLayout.LayoutParams)dock.getLayoutParams();
            int width=Math.max(1,right-left);
            if(lp.width!=width || lp.leftMargin!=left || lp.topMargin!=top) { lp.width=width; lp.leftMargin=left; lp.topMargin=top; dock.setLayoutParams(lp); }
        };
        root.getViewTreeObserver().addOnGlobalLayoutListener(position::run); root.post(position);
    }
    private ImageButton dockButton(int icon,String label,View.OnClickListener listener) {
        ImageButton b=new ImageButton(this); b.setImageResource(icon); b.setColorFilter(ui.ink); b.setScaleType(ImageView.ScaleType.FIT_XY);
        b.setPadding(dp(12),dp(12),dp(12),dp(12)); b.setContentDescription(label); b.setTooltipText(label); b.setOnClickListener(listener); ui.soft(b,ui.control,false); return b;
    }

    private java.util.Set<String> selectedApps() {
        java.util.Set<String> raw=getSharedPreferences("super_app",MODE_PRIVATE).getStringSet("selected_apps",java.util.Collections.emptySet());
        java.util.Set<String> selected=new java.util.TreeSet<>();
        for(String key:raw) if(key!=null && key.indexOf(',')<0 && android.content.ComponentName.unflattenFromString(key)!=null) selected.add(key);
        return selected;
    }
    private void refreshApps() {
        final int generation=++loadGeneration; final android.content.Context context=getApplicationContext();
        new Thread(() -> {
            java.util.List<AppInfo> found;
            try { found=InstalledApps.load(context); } catch(RuntimeException e) { found=null; }
            final java.util.List<AppInfo> result=found;
            runOnUiThread(() -> {
                if(isFinishing() || isDestroyed() || generation!=loadGeneration) return;
                if(result==null) { android.widget.Toast.makeText(this,"Daftar aplikasi tidak dapat dibaca.",android.widget.Toast.LENGTH_SHORT).show(); return; }
                installedApps=result; rebuildShortcuts();
            });
        },"super-app-catalog").start();
    }
    private void rebuildShortcuts() {
        if(moduleGrid==null || installedApps==null) return;
        java.util.Map<String,AppInfo> lookup=new java.util.HashMap<>(); for(AppInfo app:installedApps) lookup.put(app.component,app);
        for(int i=moduleGrid.getChildCount()-1;i>=0;i--) { Object tag=moduleGrid.getChildAt(i).getTag(); if(tag instanceof String && ((String)tag).startsWith("app:")) moduleGrid.removeViewAt(i); }
        for(String key:selectedApps()) {
            AppInfo app=lookup.get(key); ImageButton button=new ImageButton(this); button.setScaleType(ImageView.ScaleType.FIT_XY);
            ui.soft(button,ui.control,false); button.setImageTintList(null); button.clearColorFilter(); button.setImageDrawable(app==null?getPackageManager().getDefaultActivityIcon():app.icon);
            String name=shortcutName(key,app);
            button.setContentDescription(name); button.setTooltipText(name); button.setTag("app:"+key);
            button.setOnClickListener(v -> { if(!InstalledApps.launch(this,key)) android.widget.Toast.makeText(this,"Aplikasi tidak tersedia. Kelola pintasan untuk menghapusnya.",android.widget.Toast.LENGTH_LONG).show(); });
            GridLayout.LayoutParams p=new GridLayout.LayoutParams(); p.width=1; p.height=dp(76); moduleGrid.addView(button,p);
        }
        sortModules(moduleGrid); moduleGrid.post(() -> sizeGridCells(moduleGrid)); renderSuggestions();
    }
    private void renderSuggestions() {
        if(suggestions==null || superSearch==null || moduleGrid==null) return;
        suggestions.removeAllViews(); String query=superSearch.getText().toString().trim().toLowerCase(java.util.Locale.ROOT);
        if(query.isEmpty()) { suggestions.setVisibility(View.GONE); return; }
        suggestions.setVisibility(View.VISIBLE); int count=0;
        if("setelan".contains(query) && settingsButton!=null) { suggestion("Setelan",settingsButton); count++; }
        for(int i=0;i<moduleGrid.getChildCount();i++) {
            View child=moduleGrid.getChildAt(i); CharSequence description=child.getContentDescription();
            if(description!=null && description.toString().toLowerCase(java.util.Locale.ROOT).contains(query)) { suggestion(description.toString(),child); count++; }
        }
        if(count==0) { TextView empty=new TextView(this); empty.setText("Tidak ada hasil di Super App"); empty.setTextColor(ui.muted); empty.setPadding(dp(12),dp(8),dp(12),dp(8)); suggestions.addView(empty); }
    }
    private void suggestion(String label,View target) {
        TextView result=new TextView(this); result.setText(label); result.setTextColor(ui.ink); result.setTextSize(14);
        result.setPadding(dp(12),dp(10),dp(12),dp(10)); ui.soft(result,ui.card,false); result.setContentDescription("Buka "+label);
        result.setOnClickListener(v->{ superSearch.setText(""); ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(superSearch.getWindowToken(),0); target.performClick(); }); suggestions.addView(result);
    }
    private void showAppPicker() {
        if(installedApps==null) { android.widget.Toast.makeText(this,"Memuat daftar aplikasi…",android.widget.Toast.LENGTH_SHORT).show(); refreshApps(); return; }
        final java.util.List<AppInfo> catalog=new java.util.ArrayList<>(installedApps);
        final java.util.Set<String> chosen=new java.util.HashSet<>(selectedApps()), selectedAppsBefore=new java.util.HashSet<>(chosen), available=new java.util.HashSet<>();
        for(AppInfo app:catalog) available.add(app.component);
        final java.util.ArrayList<String> missing=new java.util.ArrayList<>(); for(String key:chosen) if(!available.contains(key)) missing.add(key); java.util.Collections.sort(missing);
        android.widget.LinearLayout box=new android.widget.LinearLayout(this); box.setOrientation(android.widget.LinearLayout.VERTICAL); box.setPadding(dp(16),0,dp(16),0);
        android.widget.EditText filter=new android.widget.EditText(this); filter.setSingleLine(true); filter.setHint("Cari aplikasi"); filter.setTextColor(ui.ink); filter.setHintTextColor(ui.muted); filter.setContentDescription("Cari aplikasi"); ui.soft(filter,ui.card,true); filter.setPadding(dp(12),dp(8),dp(12),dp(8)); box.addView(filter);
        android.widget.ScrollView scroll=new android.widget.ScrollView(this); android.widget.LinearLayout list=new android.widget.LinearLayout(this); list.setOrientation(android.widget.LinearLayout.VERTICAL); scroll.addView(list); box.addView(scroll,new android.widget.LinearLayout.LayoutParams(-1,dp(320)));
        Runnable render=() -> {
            list.removeAllViews(); String q=filter.getText().toString().trim().toLowerCase(java.util.Locale.ROOT);
            for(AppInfo app:catalog) if(app.label.toLowerCase(java.util.Locale.ROOT).contains(q) || app.packageName.toLowerCase(java.util.Locale.ROOT).contains(q)) addPickerItem(list,app.label,app.component,app.icon,chosen);
            for(String key:missing) if(key.toLowerCase(java.util.Locale.ROOT).contains(q)) addPickerItem(list,"Tidak tersedia: "+key,key,getPackageManager().getDefaultActivityIcon(),chosen);
            if(list.getChildCount()==0) { TextView empty=new TextView(this); empty.setText("Tidak ada aplikasi."); empty.setTextColor(ui.muted); list.addView(empty); }
        };
        filter.addTextChangedListener(new android.text.TextWatcher() { public void beforeTextChanged(CharSequence s,int start,int count,int after) {} public void onTextChanged(CharSequence s,int start,int before,int count) { render.run(); } public void afterTextChanged(android.text.Editable e) {} });
        render.run();
        ui.dialog(this).setTitle("Pilih aplikasi").setMessage("Centang aplikasi yang ingin ditampilkan. Menghapus centang hanya menghapus pintasan.").setView(box).setNegativeButton("Batal",null).setPositiveButton("Simpan",(d,w)->{
            boolean ok=getSharedPreferences("super_app",MODE_PRIVATE).edit().putStringSet("selected_apps",new java.util.HashSet<>(chosen)).commit();
            if(ok) { android.content.SharedPreferences.Editor aliases=getSharedPreferences("super_app_aliases",MODE_PRIVATE).edit(); for(String old:selectedAppsBefore) if(!chosen.contains(old)) aliases.remove(old); aliases.apply(); rebuildShortcuts(); } else android.widget.Toast.makeText(this,"Pilihan aplikasi gagal disimpan.",android.widget.Toast.LENGTH_LONG).show();
        }).show();
    }
    private void addPickerItem(android.widget.LinearLayout list,String label,String key,android.graphics.drawable.Drawable icon,java.util.Set<String> chosen) {
        android.widget.LinearLayout row=new android.widget.LinearLayout(this); row.setGravity(android.view.Gravity.CENTER_VERTICAL); row.setMinimumHeight(dp(52));
        ImageView image=new ImageView(this); image.setImageDrawable(icon); image.setScaleType(ImageView.ScaleType.FIT_XY); image.setContentDescription(null); ui.soft(image,ui.control,false); image.setPadding(dp(7),dp(7),dp(7),dp(7)); row.addView(image,new android.widget.LinearLayout.LayoutParams(dp(40),dp(40)));
        android.widget.CheckBox check=new android.widget.CheckBox(this); check.setText(label); check.setTextColor(ui.ink); check.setChecked(chosen.contains(key)); check.setPadding(dp(8),0,0,0); check.setOnCheckedChangeListener((v,on)->{if(on) chosen.add(key); else chosen.remove(key);});
        row.addView(check,new android.widget.LinearLayout.LayoutParams(0,-2,1)); list.addView(row);
    }
    private void openModule(Class<?> activity) {
        try { startActivity(new Intent(this,activity)); }
        catch(android.content.ActivityNotFoundException | SecurityException e) { android.widget.Toast.makeText(this,"Aplikasi tidak tersedia.",android.widget.Toast.LENGTH_SHORT).show(); return; }
    }
    private String shortcutName(String key,AppInfo app) {
        String fallback=app==null?"Aplikasi tidak tersedia: "+key:app.label;
        String alias=getSharedPreferences("super_app_aliases",MODE_PRIVATE).getString(key,"");
        return alias==null || alias.trim().isEmpty()?fallback:alias.trim();
    }
    private AppInfo findApp(String key) { if(installedApps!=null) for(AppInfo app:installedApps) if(app.component.equals(key)) return app; return null; }
    private void updateSortButton() {
        sortButton.setImageResource(frequentSort?R.drawable.ic_sort_favorite:R.drawable.ic_sort_alpha);
        String label=frequentSort?"Urutan favorit berdasarkan frekuensi; ketuk untuk abjad":"Urutan abjad; ketuk untuk favorit berdasarkan frekuensi";
        sortButton.setContentDescription(label); sortButton.setTooltipText(label);
    }
    private void toggleSort() {
        frequentSort=!frequentSort; getSharedPreferences("super_app",MODE_PRIVATE).edit().putBoolean("frequent_sort",frequentSort).apply();
        updateSortButton(); sortModules(moduleGrid); moduleGrid.post(() -> sizeGridCells(moduleGrid)); renderSuggestions();
    }
    @Override protected void switchPageBySwipe() { setPage(!drawerMode,true); }
    @Override protected void onPageBodySwipe(boolean left){
        if(!drawerMode){if(left)setPage(true,true);return;}
        if(left){if(installedDrawer!=null)installedDrawer.movePage(1);}
        else if(installedDrawer==null || !installedDrawer.movePage(-1))setPage(false,true);
    }
    private void showShortcutMenu() {
        ui.dialog(this).setTitle("Kelola pintasan Super App")
            .setItems(new String[]{"Tambah aplikasi", "Edit nama pintasan", "Hapus pintasan"},(dialog,which)->{
                if(which==0) showAppPicker(); else showShortcutList(which==1);
            }).setNegativeButton("Batal",null).show();
    }
    private void showShortcutList(boolean edit) {
        java.util.ArrayList<String> keys=new java.util.ArrayList<>(selectedApps());
        java.text.Collator collator=java.text.Collator.getInstance(new java.util.Locale("id","ID"));
        java.util.Collections.sort(keys,(a,b)->{int c=collator.compare(shortcutName(a,findApp(a)),shortcutName(b,findApp(b)));return c!=0?c:a.compareTo(b);});
        if(keys.isEmpty()) { android.widget.Toast.makeText(this,"Belum ada pintasan aplikasi yang dipilih.",android.widget.Toast.LENGTH_SHORT).show(); return; }
        String[] names=new String[keys.size()]; for(int i=0;i<keys.size();i++) names[i]=shortcutName(keys.get(i),findApp(keys.get(i)));
        ui.dialog(this).setTitle(edit?"Edit nama pintasan":"Hapus pintasan")
            .setItems(names,(d,index)->{String key=keys.get(index); if(edit) editShortcut(key); else confirmRemoveShortcut(key);})
            .setNegativeButton("Batal",null).show();
    }
    private void editShortcut(String key) {
        android.widget.EditText input=new android.widget.EditText(this); input.setSingleLine(true); input.setTextColor(ui.ink); input.setHintTextColor(ui.muted); input.setHint("Nama asli aplikasi");
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(80)});
        String alias=getSharedPreferences("super_app_aliases",MODE_PRIVATE).getString(key,""); input.setText(alias); input.setSelection(input.length()); ui.soft(input,ui.card,true); input.setPadding(dp(12),dp(8),dp(12),dp(8));
        ui.dialog(this).setTitle("Edit nama pintasan").setMessage("Kosongkan untuk memakai nama asli aplikasi.").setView(input).setNegativeButton("Batal",null).setPositiveButton("Simpan",(d,w)->{
            if(!selectedApps().contains(key)) return;
            String name=input.getText().toString().trim(); android.content.SharedPreferences.Editor e=getSharedPreferences("super_app_aliases",MODE_PRIVATE).edit();
            if(name.isEmpty()) e.remove(key); else e.putString(key,name);
            if(e.commit()) rebuildShortcuts(); else android.widget.Toast.makeText(this,"Nama pintasan gagal disimpan.",android.widget.Toast.LENGTH_LONG).show();
        }).show();
    }
    private void confirmRemoveShortcut(String key) {
        ui.dialog(this).setTitle("Hapus pintasan?").setMessage("Aplikasi dan datanya tidak akan dihapus.").setNegativeButton("Batal",null).setPositiveButton("Hapus",(d,w)->{
            java.util.Set<String> selected=selectedApps(); selected.remove(key);
            if(getSharedPreferences("super_app",MODE_PRIVATE).edit().putStringSet("selected_apps",selected).commit()) {getSharedPreferences("super_app_aliases",MODE_PRIVATE).edit().remove(key).apply(); rebuildShortcuts();}
            else android.widget.Toast.makeText(this,"Pintasan gagal dihapus.",android.widget.Toast.LENGTH_LONG).show();
        }).show();
    }
    private long moduleCount(View view,android.content.SharedPreferences usage) {
        String id=String.valueOf(view.getTag());
        if(id.startsWith("app:")) {android.content.ComponentName c=android.content.ComponentName.unflattenFromString(id.substring(4)); return c==null?0:Math.max(0,usage.getLong(c.getPackageName(),0));}
        return Math.max(0,usage.getLong("module:"+id,0));
    }
    private void resetSuperGrid() {
        superSearch.setText("");
        ((android.widget.ScrollView)findViewById(R.id.root).findViewById(R.id.content).getParent()).smoothScrollTo(0,0);
    }
    /** Sort each row left to right, with alphabetical tie-breaking in frequency mode. */
    private void sortModules(GridLayout grid) {
        java.util.ArrayList<View> items=new java.util.ArrayList<>();
        for(int i=0;i<grid.getChildCount();i++) items.add(grid.getChildAt(i));
        final java.text.Collator collator=java.text.Collator.getInstance(new java.util.Locale("id","ID"));
        collator.setStrength(java.text.Collator.PRIMARY);
        android.content.SharedPreferences usage=getSharedPreferences("launcher_app_usage",MODE_PRIVATE);
        java.util.Collections.sort(items,(a,b)->{
            String x="weather".equals(a.getTag()) ? "Cuaca" : String.valueOf(a.getContentDescription());
            String y="weather".equals(b.getTag()) ? "Cuaca" : String.valueOf(b.getContentDescription());
            return SuperAppOrder.compare(collator,frequentSort,x,String.valueOf(a.getTag()),moduleCount(a,usage),y,String.valueOf(b.getTag()),moduleCount(b,usage));
        });
        grid.removeAllViews(); for(View item:items) grid.addView(item);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
