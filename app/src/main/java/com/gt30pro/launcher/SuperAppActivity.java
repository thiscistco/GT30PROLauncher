package com.gt30pro.launcher;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.view.MotionEvent;
import android.view.DragEvent;
import android.content.ClipData;
import android.os.SystemClock;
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
    private java.util.List<AppInfo> installedApps;
    private int loadGeneration;
    private long firstHomeSwipe;
    private boolean secondCandidate, secondIntercepting;
    private float secondX, secondY;
    private boolean doubleSwipeWindow() {
        long age=SystemClock.elapsedRealtime()-firstHomeSwipe;
        return firstHomeSwipe>0 && age>=0 && age<=2000;
    }
    @Override protected boolean supportsBottomSwipe() { return !doubleSwipeWindow(); }
    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        int action=event.getActionMasked();
        if (action==MotionEvent.ACTION_DOWN) {
            secondCandidate=doubleSwipeWindow(); secondIntercepting=false;
            secondX=event.getX(); secondY=event.getY();
            boolean handled=super.dispatchTouchEvent(event);
            return secondCandidate || handled;
        }
        if(action==MotionEvent.ACTION_POINTER_DOWN) secondCandidate=false;
        float density=getResources().getDisplayMetrics().density;
        if(action==MotionEvent.ACTION_MOVE && secondCandidate && !secondIntercepting &&
                HomeGesture.vertical(event.getX()-secondX,event.getY()-secondY,12f*density) && event.getY()<secondY) {
            MotionEvent cancel=MotionEvent.obtain(event); cancel.setAction(MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(cancel); cancel.recycle(); secondIntercepting=true;
        }
        if(secondIntercepting) {
            if(action==MotionEvent.ACTION_UP) {
                int gesture=HomeGesture.action(secondX,secondY,event.getX(),event.getY(),getWindow().getDecorView().getWidth(),getWindow().getDecorView().getHeight(),density);
                boolean open=secondCandidate && doubleSwipeWindow() && gesture==HomeGesture.SUPER;
                secondCandidate=false; secondIntercepting=false;
                if(open) { firstHomeSwipe=0; startActivity(new Intent(this,AppDrawerActivity.class)); }
            } else if(action==MotionEvent.ACTION_CANCEL) { secondCandidate=false; secondIntercepting=false; }
            return true;
        }
        boolean handled=super.dispatchTouchEvent(event);
        if(action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_CANCEL) secondCandidate=false;
        return handled;
    }

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        firstHomeSwipe=getIntent().getLongExtra("home_swipe_time",0);
        setContentView(R.layout.activity_super_app);
        ui = new AppUi(this); ui.window(this);

        View root = findViewById(R.id.root);
        root.setBackgroundColor(ui.canvas);
        android.widget.LinearLayout content = findViewById(R.id.content);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            content.setPadding(dp(20), dp(16) + insets.getSystemWindowInsetTop(),
                    dp(20), dp(24) + insets.getSystemWindowInsetBottom());
            return insets;
        });

        Typeface doto = Typeface.createFromAsset(getAssets(), "fonts/Doto.ttf");
        content.removeView(findViewById(R.id.back)); content.removeView(findViewById(R.id.super_title));
        android.widget.LinearLayout header=ui.header(this, doto, "Super App");
        ImageButton manage=new ImageButton(this); manage.setImageResource(R.drawable.ic_calendar_add); manage.setColorFilter(ui.ink); manage.setScaleType(ImageView.ScaleType.FIT_CENTER);
        manage.setPadding(dp(12),dp(12),dp(12),dp(12)); manage.setBackgroundColor(Color.TRANSPARENT); manage.setContentDescription("Tambah atau hapus aplikasi"); manage.setTooltipText("Tambah atau hapus aplikasi");
        manage.setOnClickListener(v -> showAppPicker()); header.addView(manage,2,new android.widget.LinearLayout.LayoutParams(dp(48),dp(48))); content.addView(header,0);

        GridLayout container = findViewById(R.id.modules_container); moduleGrid=container;
        addModule(container, R.drawable.ic_module_clock, "Jam", ClockActivity.class);
        addModule(container, R.drawable.ic_module_calendar, "Kalender", CalendarActivity.class);
        weatherView = new WeatherView(this, false);
        weatherView.setIconColor(ui.ink);
        GridLayout.LayoutParams weatherParams = new GridLayout.LayoutParams();
        weatherParams.width = 1; weatherParams.height = dp(76);
        container.addView(weatherView, weatherParams);
        weather = new WeatherController(this, weatherView);
        weatherView.setOpensDetails(true);
        weatherView.setContentDescription("Buka Cuaca");
        weatherView.setOnClickListener(v -> startActivity(new Intent(this, WeatherActivity.class)));
        addModule(container, R.drawable.ic_module_timetable, "Jadwal Mengajar", TimeTableActivity.class);
        addModule(container, R.drawable.ic_module_settings, "Setelan", LauncherSettingsActivity.class);
        addModule(container, R.drawable.ic_module_notes, "Catatan", NotesActivity.class);
        String[] ids={"clock","calendar","weather","timetable","settings","notes"};
        for (int i=0;i<ids.length;i++) container.getChildAt(i).setTag(ids[i]);
        setupReordering(container);
        container.addOnLayoutChangeListener((v, l, t, r, b, oldL, oldT, oldR, oldB) -> {
            if (r - l != oldR - oldL) sizeGridCells(container);
        });
        container.post(() -> sizeGridCells(container));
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
        button.setScaleType(ImageView.ScaleType.FIT_CENTER);
        button.setPadding(dp(13), dp(13), dp(13), dp(13));
        button.setBackgroundColor(Color.TRANSPARENT);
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
        int cellWidth = Math.max(1, width / 4);
        for (int i = 0; i < grid.getChildCount(); i++) {
            View child = grid.getChildAt(i);
            GridLayout.LayoutParams params = (GridLayout.LayoutParams) child.getLayoutParams();
            if (params.width != cellWidth || params.height != cellWidth) {
                params.width = cellWidth; params.height = cellWidth;
                child.setLayoutParams(params);
            }
            if (child instanceof ImageButton) {
                int pad=Math.max(0,(cellWidth-dp(50))/2);
                child.setPadding(pad,pad,pad,pad);
            }
        }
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
            AppInfo app=lookup.get(key); ImageButton button=new ImageButton(this); button.setScaleType(ImageView.ScaleType.FIT_CENTER);
            button.setBackgroundColor(Color.TRANSPARENT); button.setImageTintList(null); button.clearColorFilter(); button.setImageDrawable(app==null?getPackageManager().getDefaultActivityIcon():app.icon);
            String name=app==null?"Aplikasi tidak tersedia: "+key:app.label;
            button.setContentDescription(name); button.setTooltipText(name); button.setTag("app:"+key);
            button.setOnClickListener(v -> { if(!InstalledApps.launch(this,key)) android.widget.Toast.makeText(this,"Aplikasi tidak tersedia. Kelola pintasan untuk menghapusnya.",android.widget.Toast.LENGTH_LONG).show(); });
            GridLayout.LayoutParams p=new GridLayout.LayoutParams(); p.width=1; p.height=dp(76); moduleGrid.addView(button,p);
        }
        setupReordering(moduleGrid); moduleGrid.post(() -> sizeGridCells(moduleGrid));
    }
    private void showAppPicker() {
        if(installedApps==null) { android.widget.Toast.makeText(this,"Memuat daftar aplikasi…",android.widget.Toast.LENGTH_SHORT).show(); refreshApps(); return; }
        final java.util.List<AppInfo> catalog=new java.util.ArrayList<>(installedApps);
        final java.util.Set<String> chosen=new java.util.HashSet<>(selectedApps()), available=new java.util.HashSet<>();
        for(AppInfo app:catalog) available.add(app.component);
        final java.util.ArrayList<String> missing=new java.util.ArrayList<>(); for(String key:chosen) if(!available.contains(key)) missing.add(key); java.util.Collections.sort(missing);
        android.widget.LinearLayout box=new android.widget.LinearLayout(this); box.setOrientation(android.widget.LinearLayout.VERTICAL); box.setPadding(dp(16),0,dp(16),0);
        android.widget.EditText filter=new android.widget.EditText(this); filter.setSingleLine(true); filter.setHint("Cari aplikasi"); filter.setTextColor(ui.ink); filter.setHintTextColor(ui.muted); filter.setContentDescription("Cari aplikasi"); box.addView(filter);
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
        ImageView image=new ImageView(this); image.setImageDrawable(icon); image.setScaleType(ImageView.ScaleType.FIT_CENTER); image.setContentDescription(null); row.addView(image,new android.widget.LinearLayout.LayoutParams(dp(40),dp(40)));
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
