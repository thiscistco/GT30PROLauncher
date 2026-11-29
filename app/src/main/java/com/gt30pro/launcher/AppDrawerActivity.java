package com.gt30pro.launcher;

import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.List;

/** Laci aplikasi: daftar semua aplikasi terpasang + pencarian. */
public class AppDrawerActivity extends SwipeBackActivity {

    private AppGridAdapter adapter;
    private AppUi ui;
    private List<AppInfo> apps;
    private boolean frequent, favoriteFirst;
    private android.widget.ImageButton favoriteSort;
    private int generation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_app_drawer);

        ui = new AppUi(this); ui.window(this);
        ImageView wallpaper = findViewById(R.id.wallpaper);
        wallpaper.setVisibility(View.GONE);

        View root = findViewById(R.id.root);
        android.widget.LinearLayout content = findViewById(R.id.content);
        root.setBackgroundColor(ui.canvas);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            content.setPadding(dp(20), dp(16) + insets.getSystemWindowInsetTop(),
                    dp(20), dp(24) + insets.getSystemWindowInsetBottom());
            return insets;
        });

        Typeface doto = Typeface.createFromAsset(getAssets(), "fonts/Doto.ttf");
        content.removeView(findViewById(R.id.back)); content.removeView(findViewById(R.id.drawer_title));
        android.widget.LinearLayout header=ui.header(this, doto, "Semua Aplikasi");
        android.widget.ImageButton sort=new android.widget.ImageButton(this); sort.setImageResource(R.drawable.ic_notes_list); sort.setColorFilter(ui.ink); sort.setScaleType(ImageView.ScaleType.FIT_CENTER);
        sort.setPadding(dp(12),dp(12),dp(12),dp(12)); sort.setBackgroundColor(android.graphics.Color.TRANSPARENT); sort.setContentDescription("Urutkan aplikasi"); sort.setTooltipText("Urutkan aplikasi");
        sort.setOnClickListener(v->showSort());
        favoriteFirst=getPreferences(MODE_PRIVATE).getBoolean("favorite_first",false);
        favoriteSort=new android.widget.ImageButton(this); favoriteSort.setImageResource(R.drawable.ic_notes_heart); favoriteSort.setScaleType(ImageView.ScaleType.FIT_CENTER);
        favoriteSort.setPadding(dp(12),dp(12),dp(12),dp(12)); favoriteSort.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        favoriteSort.setOnClickListener(v->{favoriteFirst=!favoriteFirst; getPreferences(MODE_PRIVATE).edit().putBoolean("favorite_first",favoriteFirst).apply(); updateFavoriteIcon(); applySort();});
        updateFavoriteIcon(); header.addView(favoriteSort,2,new android.widget.LinearLayout.LayoutParams(dp(48),dp(48)));
        header.addView(sort,3,new android.widget.LinearLayout.LayoutParams(dp(48),dp(48))); content.addView(header,0);
        frequent=getPreferences(MODE_PRIVATE).getBoolean("frequent",false);
        TextView favoriteHint=new TextView(this); favoriteHint.setText("Tekan lama aplikasi untuk menambah atau menghapus favorit."); favoriteHint.setTextColor(ui.muted); favoriteHint.setTextSize(12); favoriteHint.setPadding(0,dp(4),0,dp(4)); content.addView(favoriteHint,1);
        EditText searchBox = findViewById(R.id.search); searchBox.setTypeface(doto);
        searchBox.setTextColor(ui.ink); searchBox.setHintTextColor(ui.muted); searchBox.setBackground(ui.surface(this, ui.card));

        GridView grid = findViewById(R.id.grid);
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

    @Override protected void onResume() { super.onResume(); AppUi current = new AppUi(this); if (ui != null && (ui.dark != current.dark || !ui.choice.equals(current.choice))) { recreate(); return; } if(apps!=null) applySort(); }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    private java.util.Set<String> favorites() { return new java.util.HashSet<>(getSharedPreferences("launcher_favorites",MODE_PRIVATE).getStringSet("apps",java.util.Collections.emptySet())); }
    private void updateFavoriteIcon() {
        favoriteSort.setColorFilter(favoriteFirst?ui.red:ui.muted); favoriteSort.setSelected(favoriteFirst);
        String label="Urutkan favorit dahulu: "+(favoriteFirst?"aktif":"nonaktif"); favoriteSort.setContentDescription(label); favoriteSort.setTooltipText(label);
    }
    private void showSort() {
        ui.dialog(this).setTitle("Urutkan aplikasi").setSingleChoiceItems(new String[]{"Abjad", "Sering dibuka lewat launcher ini"},frequent?1:0,(dialog,which)->{
            frequent=which==1; favoriteFirst=false; getPreferences(MODE_PRIVATE).edit().putBoolean("frequent",frequent).putBoolean("favorite_first",false).apply(); updateFavoriteIcon(); dialog.dismiss(); applySort();
        }).setNeutralButton("Reset hitungan",(dialog,which)->ui.dialog(this).setTitle("Reset hitungan?")
            .setMessage("Hanya hitungan pembukaan dari launcher ini yang dihapus.").setNegativeButton("Batal",null)
            .setPositiveButton("Reset",(d,w)->{getSharedPreferences("launcher_app_usage",MODE_PRIVATE).edit().clear().apply(); applySort();}).show())
          .setNegativeButton("Batal",null).show();
    }
    private void applySort() {
        if(apps==null || adapter==null) return;
        android.content.SharedPreferences usage=getSharedPreferences("launcher_app_usage",MODE_PRIVATE);
        java.util.Set<String> marked=favorites();
        java.util.ArrayList<AppInfo> sorted=new java.util.ArrayList<>(apps);
        java.util.Collections.sort(sorted,(a,b)->favoriteFirst?AppSort.compareFavorites(a.label,a.component,marked.contains(a.packageName),b.label,b.component,marked.contains(b.packageName)):AppSort.compare(a.label,a.component,usage.getLong(a.packageName,0),b.label,b.component,usage.getLong(b.packageName,0),frequent));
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
