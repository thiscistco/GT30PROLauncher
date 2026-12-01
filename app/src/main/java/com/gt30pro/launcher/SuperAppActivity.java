package com.gt30pro.launcher;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.view.DragEvent;
import android.content.ClipData;
import android.widget.GridLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

/** Pusat aplikasi bawaan dalam grid. */
public class SuperAppActivity extends SwipeBackActivity {
    private WeatherController weather;
    private AppUi ui;
    private WeatherView weatherView;
    private GridLayout moduleGrid;
    private final java.util.WeakHashMap<View,android.graphics.drawable.Drawable> moduleBackgrounds=new java.util.WeakHashMap<>();
    private final java.util.WeakHashMap<View,Integer> moduleSizes=new java.util.WeakHashMap<>();
    private android.widget.EditText superSearch;
    private android.widget.LinearLayout suggestions;
    private ImageButton settingsButton;
    private android.widget.HorizontalScrollView dock;
    private java.util.List<AppInfo> installedApps;
    private int loadGeneration;
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_super_app);
        ui = new AppUi(this); ui.window(this);

        View root = findViewById(R.id.root);
        root.setBackgroundColor(ui.canvas);
        android.widget.LinearLayout content = findViewById(R.id.content);
        AppUi.pageInsets(root,content,24);

        Typeface doto = Typeface.createFromAsset(getAssets(), "fonts/Doto.ttf");
        content.removeView(findViewById(R.id.back)); content.removeView(findViewById(R.id.super_title));
        android.widget.LinearLayout header=ui.header(this, doto, "Super App");
        header.removeViewAt(1);
        ImageView star=new ImageView(this); star.setImageResource(R.drawable.ic_notes_star); star.setColorFilter(ui.accent); star.setScaleType(ImageView.ScaleType.FIT_CENTER);
        star.setPadding(dp(4),dp(8),dp(4),dp(8)); star.setContentDescription("Super App"); header.addView(star,new android.widget.LinearLayout.LayoutParams(dp(36),dp(48)));
        superSearch=new android.widget.EditText(this); superSearch.setSingleLine(true); superSearch.setTextSize(14); superSearch.setTypeface(doto); superSearch.setHint("Cari..."); superSearch.setContentDescription("Cari di Super App");
        android.graphics.drawable.Drawable searchIcon=getDrawable(R.drawable.ic_notes_search).mutate(); searchIcon.setTint(ui.muted); searchIcon.setBounds(0,0,dp(18),dp(18));
        superSearch.setCompoundDrawablesRelative(searchIcon,null,null,null); superSearch.setCompoundDrawablePadding(dp(4));
        superSearch.setTextColor(ui.ink); superSearch.setHintTextColor(ui.muted); ui.soft(superSearch,ui.card,true); superSearch.setPadding(dp(8),0,dp(8),0);
        header.addView(superSearch,new android.widget.LinearLayout.LayoutParams(0,dp(48),1));
        ImageButton manage=new ImageButton(this); manage.setImageResource(R.drawable.ic_calendar_add); manage.setColorFilter(ui.ink); manage.setScaleType(ImageView.ScaleType.FIT_CENTER);
        manage.setPadding(dp(12),dp(12),dp(12),dp(12)); ui.soft(manage,ui.control,false); manage.setContentDescription("Tambah atau hapus aplikasi"); manage.setTooltipText("Tambah atau hapus aplikasi");
        manage.setOnClickListener(v -> showAppPicker()); header.addView(manage,3,new android.widget.LinearLayout.LayoutParams(dp(48),dp(48)));
        ImageButton settings=new ImageButton(this); settingsButton=settings; settings.setImageResource(R.drawable.ic_module_settings); settings.setColorFilter(ui.ink); settings.setScaleType(ImageView.ScaleType.FIT_CENTER);
        settings.setPadding(dp(12),dp(12),dp(12),dp(12)); ui.soft(settings,ui.control,false); settings.setContentDescription("Setelan"); settings.setTooltipText("Setelan");
        settings.setOnClickListener(v -> startActivity(new Intent(this,LauncherSettingsActivity.class))); header.addView(settings,4,new android.widget.LinearLayout.LayoutParams(dp(48),dp(48))); content.addView(header,0);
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
        weatherView.setContentDescription("Buka Cuaca");
        weatherView.setOnClickListener(v -> startActivity(new Intent(this, WeatherActivity.class)));
        addModule(container, R.drawable.ic_module_timetable, "Jadwal Mengajar", TimeTableActivity.class);
        addModule(container, R.drawable.ic_module_notes, "Catatan", NotesActivity.class);
        addModule(container, R.drawable.ic_module_farm, "Editor Kebun", FarmEditorActivity.class);
        String[] ids={"clock","calendar","weather","timetable","notes","farm"};
        for (int i=0;i<ids.length;i++) container.getChildAt(i).setTag(ids[i]);
        setupReordering(container);
        container.addOnLayoutChangeListener((v, l, t, r, b, oldL, oldT, oldR, oldB) -> {
            if (r - l != oldR - oldL) sizeGridCells(container);
        });
        container.post(() -> sizeGridCells(container));
        View spacer=new View(this); content.addView(spacer,new android.widget.LinearLayout.LayoutParams(1,dp(110)));
        addDock();
    }

    @Override protected void onResume() { super.onResume(); AppUi current = new AppUi(this); if (ui != null && (ui.dark != current.dark || !ui.choice.equals(current.choice))) { recreate(); return; } if (weather != null) weather.resume(); refreshApps(); }
    @Override protected void onPause() { if (weather != null) weather.pause(); super.onPause(); }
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
        button.setOnClickListener(v -> startActivity(new Intent(this, activity)));
        GridLayout.LayoutParams params = new GridLayout.LayoutParams();
        params.width = 1;
        params.height = dp(76);
        grid.addView(button, params);
    }

    private void sizeGridCells(GridLayout grid) {
        int width = grid.getWidth();
        if (width <= 0) return;
        int cellWidth = Math.max(1, width / grid.getColumnCount());
        // Align visible raised plates (not just their shadow-bearing touch bounds)
        // with the 48dp back plate, including unusually narrow windows.
        float density=getResources().getDisplayMetrics().density;
        float backInset=ClockShadowGeometry.inset(density,dp(48),dp(48));
        int plateWidth=Math.min(cellWidth,dp(48));
        float cellInset=ClockShadowGeometry.inset(density,plateWidth,plateWidth);
        float offset=backInset-cellInset;
        if(Math.abs(grid.getTranslationX()-offset)>.01f) grid.setTranslationX(offset);
        for (int i = 0; i < grid.getChildCount(); i++) {
            View child = grid.getChildAt(i);
            GridLayout.LayoutParams params = (GridLayout.LayoutParams) child.getLayoutParams();
            if (params.width != cellWidth || params.height != cellWidth) {
                params.width = cellWidth; params.height = cellWidth;
                child.setLayoutParams(params);
            }
            // Keep the whole grid cell as the hit target, but draw the visible
            // plate at the same 48dp size as the header back button.
            android.graphics.drawable.Drawable base=moduleBackgrounds.get(child);
            if(base==null) { base=child.getBackground(); if(base!=null) moduleBackgrounds.put(child,base); }
            Integer previous=moduleSizes.get(child);
            if(base!=null && (previous==null || previous!=cellWidth)) {
                int extra=cellWidth-plateWidth;
                child.setBackground(new android.graphics.drawable.InsetDrawable(base,0,0,extra,extra));
                moduleSizes.put(child,cellWidth);
            }
            int pad=Math.max(0,Math.round(plateWidth*.25f)), extra=cellWidth-plateWidth;
            child.setPadding(pad,pad,pad+extra,pad+extra);
        }
    }

    private void addDock() {
        android.widget.FrameLayout root=findViewById(android.R.id.content);
        dock=new android.widget.HorizontalScrollView(this); dock.setTag("super_voice_dock");
        dock.setHorizontalScrollBarEnabled(false); dock.setFillViewport(false); dock.setClipToPadding(false);
        android.widget.LinearLayout row=new android.widget.LinearLayout(this); row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(dp(4),0,dp(4),0); ui.soft(row,ui.control,false); dock.addView(row,new android.widget.FrameLayout.LayoutParams(-2,dp(64)));
        ImageButton superButton=dockButton(R.drawable.ic_notes_star,"Super App",v->{ superSearch.setText(""); ((android.widget.ScrollView)findViewById(R.id.root).findViewById(R.id.content).getParent()).smoothScrollTo(0,0); });
        superButton.setSelected(true); row.addView(superButton,new android.widget.LinearLayout.LayoutParams(dp(56),dp(56)));
        ImageButton drawer=dockButton(R.drawable.ic_notes_grid,"Semua aplikasi di perangkat",v->startActivity(new Intent(this,AppDrawerActivity.class)));
        android.widget.LinearLayout.LayoutParams drawerParams=new android.widget.LinearLayout.LayoutParams(dp(56),dp(56)); drawerParams.leftMargin=dp(3); row.addView(drawer,drawerParams);
        ImageButton settings=dockButton(R.drawable.ic_module_settings,"Pengaturan perangkat",v->{ try { startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS)); } catch(android.content.ActivityNotFoundException | SecurityException e) { android.widget.Toast.makeText(this,"Pengaturan perangkat tidak tersedia.",android.widget.Toast.LENGTH_SHORT).show(); } });
        android.widget.LinearLayout.LayoutParams settingsParams=new android.widget.LinearLayout.LayoutParams(dp(56),dp(56)); settingsParams.leftMargin=dp(3); row.addView(settings,settingsParams);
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
        b.setPadding(dp(14),dp(14),dp(14),dp(14)); b.setContentDescription(label); b.setTooltipText(label); b.setOnClickListener(listener); ui.soft(b,ui.control,false); return b;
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
            String name=app==null?"Aplikasi tidak tersedia: "+key:app.label;
            button.setContentDescription(name); button.setTooltipText(name); button.setTag("app:"+key);
            button.setOnClickListener(v -> { if(!InstalledApps.launch(this,key)) android.widget.Toast.makeText(this,"Aplikasi tidak tersedia. Kelola pintasan untuk menghapusnya.",android.widget.Toast.LENGTH_LONG).show(); });
            GridLayout.LayoutParams p=new GridLayout.LayoutParams(); p.width=1; p.height=dp(76); moduleGrid.addView(button,p);
        }
        setupReordering(moduleGrid); moduleGrid.post(() -> sizeGridCells(moduleGrid)); renderSuggestions();
    }
    private void renderSuggestions() {
        if(suggestions==null || superSearch==null || moduleGrid==null) return;
        suggestions.removeAllViews(); String query=superSearch.getText().toString().trim().toLowerCase(java.util.Locale.ROOT);
        if(query.isEmpty()) { suggestions.setVisibility(View.GONE); return; }
        suggestions.setVisibility(View.VISIBLE); int count=0;
        if("setelan".contains(query)) { suggestion("Setelan",settingsButton); count++; }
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
        final java.util.Set<String> chosen=new java.util.HashSet<>(selectedApps()), available=new java.util.HashSet<>();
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
            if(ok) rebuildShortcuts(); else android.widget.Toast.makeText(this,"Pilihan aplikasi gagal disimpan.",android.widget.Toast.LENGTH_LONG).show();
        }).show();
    }
    private void addPickerItem(android.widget.LinearLayout list,String label,String key,android.graphics.drawable.Drawable icon,java.util.Set<String> chosen) {
        android.widget.LinearLayout row=new android.widget.LinearLayout(this); row.setGravity(android.view.Gravity.CENTER_VERTICAL); row.setMinimumHeight(dp(52));
        ImageView image=new ImageView(this); image.setImageDrawable(icon); image.setScaleType(ImageView.ScaleType.FIT_XY); image.setContentDescription(null); ui.soft(image,ui.control,false); image.setPadding(dp(7),dp(7),dp(7),dp(7)); row.addView(image,new android.widget.LinearLayout.LayoutParams(dp(40),dp(40)));
        android.widget.CheckBox check=new android.widget.CheckBox(this); check.setText(label); check.setTextColor(ui.ink); check.setChecked(chosen.contains(key)); check.setPadding(dp(8),0,0,0); check.setOnCheckedChangeListener((v,on)->{if(on) chosen.add(key); else chosen.remove(key);});
        row.addView(check,new android.widget.LinearLayout.LayoutParams(0,-2,1)); list.addView(row);
    }
    private void setupReordering(GridLayout grid) {
        java.util.ArrayList<String> shortcuts=new java.util.ArrayList<>();
        for(int i=0;i<grid.getChildCount();i++) { String id=(String)grid.getChildAt(i).getTag(); if(id!=null && id.startsWith("app:")) shortcuts.add(id); }
        java.util.ArrayList<String> order=ModuleOrder.parse(getSharedPreferences("super_app",MODE_PRIVATE).getString("order",""),shortcuts);
        for(int target=0;target<order.size();target++) {
            for(int i=target;i<grid.getChildCount();i++) if(order.get(target).equals(grid.getChildAt(i).getTag())) {
                View item=grid.getChildAt(i); grid.removeViewAt(i); grid.addView(item,target); break;
            }
        }
        for(int i=0;i<grid.getChildCount();i++) {
            final View child=grid.getChildAt(i);
            child.setOnLongClickListener(v -> v.startDragAndDrop(ClipData.newPlainText("module", ""),new View.DragShadowBuilder(v),v,0));
            child.setOnDragListener((v,event) -> {
                if (event.getAction()==DragEvent.ACTION_DRAG_STARTED) return event.getLocalState() instanceof View && ((View)event.getLocalState()).getParent()==grid;
                if (event.getAction()==DragEvent.ACTION_DROP) return moveModule(grid,(View)event.getLocalState(),grid.indexOfChild(v));
                return true;
            });
        }
    }
    private boolean moveModule(GridLayout grid,View source,int target) {
        int from=grid.indexOfChild(source);
        if(from<0 || target<0 || target>=grid.getChildCount()) return false;
        if(from!=target) { grid.removeViewAt(from); grid.addView(source,target); }
        StringBuilder value=new StringBuilder();
        for(int i=0;i<grid.getChildCount();i++) { if(i>0)value.append(','); value.append(grid.getChildAt(i).getTag()); }
        getSharedPreferences("super_app",MODE_PRIVATE).edit().putString("order",value.toString()).apply();
        sizeGridCells(grid); return true;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
