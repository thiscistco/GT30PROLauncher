package com.gt30pro.launcher;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Typeface;
import android.os.Build;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Native current-profile app catalog over the shared, script-free drawer shell. */
final class InstalledDrawerSurface {
    private final Activity activity;
    private final FrameLayout content,layer;
    private final EditText search;
    private final GridView grid;
    private final TextView empty;
    private final AppGridAdapter adapter;
    private final AppUi ui;
    private boolean visible,resumed,registered,disposed;
    private int generation;
    private final BroadcastReceiver packages=new BroadcastReceiver(){
        @Override public void onReceive(Context context,Intent intent){if(visible && resumed)refresh();}
    };
    InstalledDrawerSurface(Activity activity){
        this.activity=activity;ui=new AppUi(activity,true);content=activity.findViewById(android.R.id.content);
        layer=new FrameLayout(activity);layer.setTag("installed_drawer_surface");layer.setClipChildren(false);layer.setVisibility(View.GONE);
        content.addView(layer,new FrameLayout.LayoutParams(-1,-1));
        search=new EditText(activity);search.setSingleLine(true);search.setHint("Cari...");search.setContentDescription("Cari aplikasi perangkat");
        search.setTextColor(ui.ink);search.setHintTextColor(ui.muted);search.setTextSize(18*SharedAppearance.scale(SharedAppearance.choice(activity,SharedAppearance.FONT)));
        search.setTypeface(Typeface.create(Typeface.createFromAsset(activity.getAssets(),"fonts/Nunito.ttf"),Typeface.BOLD));
        search.setInputType(android.text.InputType.TYPE_CLASS_TEXT);search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        android.graphics.drawable.Drawable icon=activity.getDrawable(R.drawable.ic_notes_search).mutate();icon.setTint(ui.muted);icon.setBounds(0,0,dp(22),dp(22));
        search.setCompoundDrawablesRelative(icon,null,null,null);search.setCompoundDrawablePadding(dp(11));
        ui.soft(search,ui.canvas,true);search.setPaddingRelative(dp(23),0,dp(23),0);search.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
        layer.addView(search,new FrameLayout.LayoutParams(1,1));
        grid=new GridView(activity);grid.setTag("installed_drawer_grid");grid.setNumColumns(4);grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setHorizontalSpacing(dp(6));grid.setVerticalSpacing(dp(8));grid.setClipToPadding(false);grid.setSelector(android.R.color.transparent);
        adapter=new AppGridAdapter(activity);adapter.setTextColor(ui.ink);adapter.setFavoriteColor(ui.red);grid.setAdapter(adapter);
        layer.addView(grid,new FrameLayout.LayoutParams(1,1));
        empty=new TextView(activity);empty.setTextColor(ui.muted);empty.setTextSize(14);empty.setGravity(Gravity.CENTER);
        empty.setText("Memuat aplikasi perangkat…");empty.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        layer.addView(empty,new FrameLayout.LayoutParams(1,1));grid.setEmptyView(empty);
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int count,int after){} public void onTextChanged(CharSequence s,int st,int before,int count){adapter.setQuery(s);updateEmpty();}public void afterTextChanged(Editable e){}});
        grid.setOnItemClickListener((parent,v,position,id)->{AppInfo app=adapter.getItem(position);if(!InstalledApps.launch(activity,app.component)){Toast.makeText(activity,"Aplikasi tidak tersedia.",Toast.LENGTH_SHORT).show();refresh();}});
        grid.setOnItemLongClickListener((parent,v,position,id)->{AppInfo app=adapter.getItem(position);Set<String> favorites=favorites();boolean marked=favorites.contains(app.packageName);
            ui.dialog(activity).setTitle(app.label).setItems(new String[]{marked?"Hapus dari favorit":"Tambahkan ke favorit"},(dialog,which)->{
                if(marked)favorites.remove(app.packageName);else favorites.add(app.packageName);
                if(activity.getSharedPreferences("launcher_favorites",Context.MODE_PRIVATE).edit().putStringSet("apps",favorites).commit())adapter.setFavorites(favorites);
                else Toast.makeText(activity,"Favorit tidak dapat disimpan.",Toast.LENGTH_LONG).show();
            }).setNegativeButton("Batal",null).show();return true;});
        layer.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,orr,ob)->position());
        layer.post(this::position);
    }
    private int dp(float v){return Math.round(v*activity.getResources().getDisplayMetrics().density);}
    private Set<String> favorites(){return new HashSet<>(activity.getSharedPreferences("launcher_favorites",Context.MODE_PRIVATE).getStringSet("apps",Collections.emptySet()));}
    private void position(){
        int w=layer.getWidth(),h=layer.getHeight();if(w<=0 || h<=0)return;
        float scale=SharedAppearance.scale(SharedAppearance.choice(activity,SharedAppearance.ICON));
        int base=dp(15f*96f/25.4f),height=Math.max(1,Math.round(base*scale));
        int top=Math.max(0,Math.round(w*9.3f/70.66972f)+(base-height)/2),margin=dp(20);
        FrameLayout.LayoutParams sp=(FrameLayout.LayoutParams)search.getLayoutParams();
        int searchWidth=Math.max(1,w-2*margin);
        if(sp.width!=searchWidth || sp.height!=height || sp.leftMargin!=margin || sp.topMargin!=top){sp.width=searchWidth;sp.height=height;sp.leftMargin=margin;sp.topMargin=top;search.setLayoutParams(sp);}
        int gridTop=Math.max(top+height+dp(12),Math.round(w*9.3f/70.66972f)+base+dp(16));
        int gridHeight=Math.max(1,h-gridTop-dp(100));
        for(View v:new View[]{grid,empty}){FrameLayout.LayoutParams gp=(FrameLayout.LayoutParams)v.getLayoutParams();
            if(gp.width!=searchWidth || gp.height!=gridHeight || gp.leftMargin!=margin || gp.topMargin!=gridTop){gp.width=searchWidth;gp.height=gridHeight;gp.leftMargin=margin;gp.topMargin=gridTop;v.setLayoutParams(gp);}}
    }
    void setVisible(boolean show){
        if(visible==show)return;visible=show;layer.setVisibility(show?View.VISIBLE:View.GONE);
        if(!show){generation++;if(search.hasFocus()){InputMethodManager imm=(InputMethodManager)activity.getSystemService(Context.INPUT_METHOD_SERVICE);if(imm!=null)imm.hideSoftInputFromWindow(search.getWindowToken(),0);search.clearFocus();}}
        else {position();if(resumed)refresh();}
    }
    void onResume(){if(disposed)return;resumed=true;
        if(!registered){IntentFilter f=new IntentFilter();f.addAction(Intent.ACTION_PACKAGE_ADDED);f.addAction(Intent.ACTION_PACKAGE_REMOVED);f.addAction(Intent.ACTION_PACKAGE_REPLACED);f.addAction(Intent.ACTION_PACKAGE_CHANGED);f.addDataScheme("package");
            try {if(Build.VERSION.SDK_INT>=33)activity.registerReceiver(packages,f,Context.RECEIVER_EXPORTED);else activity.registerReceiver(packages,f);registered=true;}
            catch(RuntimeException ignored){registered=false;} // Resume refresh still works if broadcasts are restricted.
        }
        if(visible)refresh();
    }
    void onPause(){resumed=false;generation++;if(registered){try{activity.unregisterReceiver(packages);}catch(IllegalArgumentException ignored){}registered=false;}}
    void destroy(){onPause();disposed=true;content.removeView(layer);}
    private void updateEmpty(){empty.setText(search.getText().length()>0?"Tidak ada aplikasi yang cocok.":"Tidak ada aplikasi yang dapat dibuka pada profil ini.");}
    private void refresh(){
        if(!visible || !resumed || disposed)return;
        int token=++generation;empty.setText("Memuat aplikasi perangkat…");
        new Thread(()->{List<AppInfo> loaded;try{loaded=InstalledApps.load(activity.getApplicationContext());}catch(RuntimeException e){loaded=null;}
            final List<AppInfo> result=loaded;activity.runOnUiThread(()->{
                if(disposed || !resumed || !visible || activity.isFinishing() || activity.isDestroyed() || token!=generation)return;
                if(result==null){adapter.setApps(Collections.emptyList());empty.setText("Daftar aplikasi tidak dapat dibaca.");return;}
                adapter.setFavorites(favorites());adapter.setApps(result);updateEmpty();
            });
        },"installed-drawer-catalog").start();
    }
}
