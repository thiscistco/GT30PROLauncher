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
    private final android.widget.Button hiddenFolder;
    private final View frame;
    private final DrawerAppearanceStore appearance;
    private String pendingIcon;
    static final int PICK_ICON=7341;
    private final AppGridAdapter adapter;
    private final AppUi ui;
    private boolean visible,resumed,registered,disposed;
    private int generation;
    private final BroadcastReceiver packages=new BroadcastReceiver(){
        @Override public void onReceive(Context context,Intent intent){if(visible && resumed)refresh();}
    };
    InstalledDrawerSurface(Activity activity){
        this.activity=activity;ui=new AppUi(activity,true);appearance=new DrawerAppearanceStore(activity);content=activity.findViewById(android.R.id.content);
        layer=new FrameLayout(activity);layer.setTag("installed_drawer_surface");layer.setClipChildren(false);layer.setVisibility(View.GONE);
        content.addView(layer,new FrameLayout.LayoutParams(-1,-1));
        search=new EditText(activity);search.setSingleLine(true);search.setHint("Cari...");search.setContentDescription("Cari aplikasi perangkat");
        search.setTextColor(ui.ink);search.setHintTextColor(ui.muted);
        search.setInputType(android.text.InputType.TYPE_CLASS_TEXT);search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        search.setTypeface(Typeface.create(Typeface.createFromAsset(activity.getAssets(),"fonts/Nunito.ttf"),Typeface.BOLD));
        // The shared WebView draws the search field and its rounded icon for both
        // pages. This transparent native input supplies real Android filtering,
        // keyboard and accessibility without drawing a different second surface.
        android.graphics.drawable.GradientDrawable focus=new android.graphics.drawable.GradientDrawable();
        focus.setColor(android.graphics.Color.TRANSPARENT);focus.setCornerRadius(dp(3.75f*SharedSearchGeometry.CSS_MM));focus.setStroke(dp(2),ui.ink);
        android.graphics.drawable.StateListDrawable focusState=new android.graphics.drawable.StateListDrawable();
        focusState.addState(new int[]{android.R.attr.state_focused},focus);
        focusState.addState(new int[]{},new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        search.setBackgroundTintList(null);search.setBackground(focusState);search.setIncludeFontPadding(false);
        search.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
        layer.addView(search,new FrameLayout.LayoutParams(1,1));
        frame=new View(activity){@Override protected void onDraw(android.graphics.Canvas canvas){super.onDraw(canvas);float d=getResources().getDisplayMetrics().density;if(getWidth()<=6*d || getHeight()<=6*d)return;android.graphics.RectF r=new android.graphics.RectF(3*d,3*d,getWidth()-3*d,getHeight()-3*d);VoiceToggleDrawable.drawTrack(canvas,r,d,ui.dark,null,ui.dark?0xFF22262B:0xFFD3D7DF,14*d);}};
        frame.setLayerType(View.LAYER_TYPE_SOFTWARE,null);frame.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);layer.addView(frame,new FrameLayout.LayoutParams(1,1));
        hiddenFolder=new android.widget.Button(activity);hiddenFolder.setText("Folder tersembunyi");hiddenFolder.setAllCaps(false);hiddenFolder.setTextSize(12);hiddenFolder.setTextColor(ui.ink);hiddenFolder.setTypeface(Typeface.createFromAsset(activity.getAssets(),"fonts/Nunito.ttf"));ui.soft(hiddenFolder,ui.control,false);hiddenFolder.setOnClickListener(v->showHidden());layer.addView(hiddenFolder,new FrameLayout.LayoutParams(1,1));
        grid=new GridView(activity){
            @Override public void onInitializeAccessibilityNodeInfo(android.view.accessibility.AccessibilityNodeInfo info){super.onInitializeAccessibilityNodeInfo(info);info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);info.setScrollable(adapter.pageCount()>1);}
            @Override public boolean performAccessibilityAction(int action,android.os.Bundle args){if(action==android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)return movePage(1);if(action==android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)return movePage(-1);return super.performAccessibilityAction(action,args);}
        };grid.setTag("installed_drawer_grid");grid.setNumColumns(1);grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        float scale=SharedAppearance.iconScale(activity);
        grid.setColumnWidth(Math.max(dp(48),dp((10f*SharedSearchGeometry.CSS_MM+8)*scale)));grid.setHorizontalSpacing(dp(6*scale));grid.setVerticalSpacing(dp(8*scale));grid.setClipToPadding(false);grid.setSelector(android.R.color.transparent);
        adapter=new AppGridAdapter(activity,true);adapter.setTextColor(ui.ink);adapter.setFavoriteColor(ui.red);grid.setAdapter(adapter);
        layer.addView(grid,new FrameLayout.LayoutParams(1,1));
        empty=new TextView(activity);empty.setTextColor(ui.muted);empty.setTextSize(14*SharedAppearance.fontScale(activity));empty.setGravity(Gravity.CENTER);
        empty.setTypeface(Typeface.create(Typeface.createFromAsset(activity.getAssets(),"fonts/Nunito.ttf"),Typeface.NORMAL));
        empty.setText("Memuat aplikasi perangkat…");empty.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        layer.addView(empty,new FrameLayout.LayoutParams(1,1));grid.setEmptyView(empty);
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int count,int after){} public void onTextChanged(CharSequence s,int st,int before,int count){adapter.setQuery(s);grid.setSelection(0);updateEmpty();position();}public void afterTextChanged(Editable e){}});
        grid.setOnItemClickListener((parent,v,position,id)->{AppInfo app=adapter.getItem(position);if(!InstalledApps.launch(activity,app.component)){Toast.makeText(activity,"Aplikasi tidak tersedia.",Toast.LENGTH_SHORT).show();refresh();}});
        grid.setOnItemLongClickListener((parent,v,position,id)->{showActions(adapter.getItem(position));return true;});
        layer.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,orr,ob)->position());
        layer.post(this::position);
    }
    private int dp(float v){return Math.round(v*activity.getResources().getDisplayMetrics().density);}
    private Set<String> favorites(){return new HashSet<>(activity.getSharedPreferences("launcher_favorites",Context.MODE_PRIVATE).getStringSet("apps",Collections.emptySet()));}
    private void position(){
        int w=layer.getWidth(),h=layer.getHeight();if(w<=0 || h<=0)return;
        float scale=SharedAppearance.iconScale(activity),density=activity.getResources().getDisplayMetrics().density;
        SharedSearchGeometry geometry=new SharedSearchGeometry(w,density,scale);
        search.setTextSize(geometry.textSizeSp);
        search.setPaddingRelative(geometry.paddingStart,0,geometry.paddingEnd,0);
        FrameLayout.LayoutParams sp=(FrameLayout.LayoutParams)search.getLayoutParams();
        if(sp.width!=geometry.width || sp.height!=geometry.height || sp.leftMargin!=geometry.left || sp.topMargin!=geometry.top){sp.width=geometry.width;sp.height=geometry.height;sp.leftMargin=geometry.left;sp.topMargin=geometry.top;search.setLayoutParams(sp);}
        int searchWidth=geometry.width,margin=geometry.left,frameTop=geometry.gridTop,frameHeight=Math.max(1,h-frameTop-dp(100));
        int inset=dp(8),folderHeight=dp(48),gridTop=frameTop+inset+folderHeight,gridHeight=Math.max(1,frameHeight-folderHeight-2*inset),gridWidth=Math.max(1,searchWidth-2*inset);
        int column=Math.max(dp(48),dp((10f*SharedSearchGeometry.CSS_MM+8)*scale));
        int columns=DrawerGridGeometry.columns(gridWidth,column,dp(6*scale));
        if(grid.getNumColumns()!=columns)grid.setNumColumns(columns);
        int rowHeight=dp((10f*SharedSearchGeometry.CSS_MM+16)*scale+6);
        TextView sample=new TextView(activity);sample.setTypeface(Typeface.createFromAsset(activity.getAssets(),"fonts/Nunito.ttf"));sample.setTextSize(11*scale);
        android.graphics.Paint.FontMetricsInt fm=sample.getPaint().getFontMetricsInt();rowHeight+=fm.bottom-fm.top;
        int rows=DrawerGridGeometry.rows(gridHeight,rowHeight,dp(8*scale));adapter.setPageSize(columns*rows);
        place(frame,margin,frameTop,searchWidth,frameHeight);place(hiddenFolder,margin+inset,frameTop+inset,gridWidth,folderHeight);
        place(grid,margin+inset,gridTop,gridWidth,gridHeight);place(empty,margin+inset,gridTop,gridWidth,gridHeight);
    }
    private void place(View view,int left,int top,int width,int height){FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)view.getLayoutParams();if(p.width!=width||p.height!=height||p.leftMargin!=left||p.topMargin!=top){p.width=width;p.height=height;p.leftMargin=left;p.topMargin=top;view.setLayoutParams(p);}}
    boolean movePage(int direction){
        if(!visible || !adapter.movePage(direction))return false;
        grid.setSelection(0);grid.announceForAccessibility("Halaman "+(adapter.pageIndex()+1)+" dari "+adapter.pageCount());return true;
    }
    private void showActions(AppInfo app){
        Set<String> fav=favorites();boolean marked=fav.contains(app.packageName);
        String[] actions={"Ganti ikon dari gambar","Kembalikan ikon asli","Ganti nama",marked?"Hapus dari favorit":"Tambahkan ke favorit","Sembunyikan ke folder tersembunyi","Uninstall aplikasi"};
        ui.dialog(activity).setTitle(app.label).setItems(actions,(dialog,which)->{
            switch(which){
                case 0:chooseIcon(app.component);break;
                case 1:if(!appearance.resetIcon(app.component))toast("Ikon tidak dapat dikembalikan.");refresh();break;
                case 2:rename(app);break;
                case 3:if(marked)fav.remove(app.packageName);else fav.add(app.packageName);
                    if(activity.getSharedPreferences("launcher_favorites",Context.MODE_PRIVATE).edit().putStringSet("apps",fav).commit())adapter.setFavorites(fav);else toast("Favorit tidak dapat disimpan.");break;
                case 4:if(appearance.hide(app.component,true))refresh();else toast("Aplikasi tidak dapat disembunyikan.");break;
                case 5:uninstall(app);break;
            }
        }).setNegativeButton("Batal",null).show();
    }
    private void toast(String message){Toast.makeText(activity,message,Toast.LENGTH_LONG).show();}
    private void rename(AppInfo app){
        EditText input=new EditText(activity);input.setSingleLine(true);input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(60)});input.setText(app.label);input.setSelection(input.length());input.setHint("Kosongkan untuk nama asli");
        ui.dialog(activity).setTitle("Ganti nama aplikasi").setView(input).setPositiveButton("Simpan",(d,w)->{if(!appearance.rename(app.component,input.getText().toString()))toast("Nama tidak dapat disimpan.");refresh();}).setNegativeButton("Batal",null).show();
    }
    private void uninstall(AppInfo app){
        ui.dialog(activity).setTitle("Uninstall "+app.label+"?").setMessage("Android akan meminta konfirmasi. Aplikasi sistem atau yang dikelola perangkat mungkin tidak dapat dihapus.").setPositiveButton("Lanjutkan",(d,w)->{
            try{activity.startActivity(new Intent(Intent.ACTION_DELETE,android.net.Uri.fromParts("package",app.packageName,null)));}catch(android.content.ActivityNotFoundException|SecurityException e){toast("Uninstall tidak tersedia.");}
        }).setNegativeButton("Batal",null).show();
    }
    private void showHidden(){
        final int token=generation;
        new Thread(()->{List<AppInfo> apps;try{apps=appearance.display(InstalledApps.load(activity.getApplicationContext()),true);}catch(RuntimeException e){apps=null;}final List<AppInfo> result=apps;activity.runOnUiThread(()->{
            if(disposed || !resumed || !visible || activity.isFinishing() || activity.isDestroyed() || token!=generation)return;
            if(result==null){toast("Folder tersembunyi tidak dapat dibaca.");return;}
            if(result.isEmpty()){ui.dialog(activity).setTitle("Folder tersembunyi").setMessage("Belum ada aplikasi tersembunyi. Folder ini bukan pengaman atau kata sandi.").setPositiveButton("Tutup",null).show();return;}
            String[] names=new String[result.size()];for(int i=0;i<result.size();i++)names[i]=result.get(i).label;
            ui.dialog(activity).setTitle("Folder tersembunyi · tidak dikunci").setItems(names,(d,index)->{AppInfo app=result.get(index);ui.dialog(activity).setTitle(app.label).setItems(new String[]{"Buka aplikasi","Tampilkan kembali di App Drawer"},(dd,choice)->{if(choice==0){if(!InstalledApps.launch(activity,app.component))toast("Aplikasi tidak tersedia.");}else {if(!appearance.hide(app.component,false))toast("Aplikasi tidak dapat dipulihkan.");refresh();}}).setNegativeButton("Batal",null).show();}).setNegativeButton("Tutup",null).show();
        });},"drawer-hidden").start();
    }
    private void chooseIcon(String component){
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
        try{pendingIcon=component;activity.startActivityForResult(intent,PICK_ICON);}catch(android.content.ActivityNotFoundException|SecurityException e){pendingIcon=null;toast("Pemilih gambar tidak tersedia.");}
    }
    void saveState(android.os.Bundle state){if(pendingIcon!=null)state.putString("drawer_pending_icon",pendingIcon);}
    void restoreState(android.os.Bundle state){if(state!=null)pendingIcon=state.getString("drawer_pending_icon");}
    boolean activityResult(int request,int result,Intent data){
        if(request!=PICK_ICON)return false;String key=pendingIcon;pendingIcon=null;if(result!=Activity.RESULT_OK || key==null || data==null || data.getData()==null)return true;
        android.net.Uri uri=data.getData();long revision=appearance.beginIconChange(key);new Thread(()->{boolean ok=appearance.importIcon(key,uri,revision);activity.runOnUiThread(()->{if(disposed || activity.isFinishing() || activity.isDestroyed())return;if(!ok)toast("Gambar tidak dapat digunakan (maksimal 8 MB).");if(resumed&&visible)refresh();});},"drawer-icon-import").start();return true;
    }
    void setVisible(boolean show){
        if(visible==show)return;visible=show;layer.setVisibility(show?View.VISIBLE:View.GONE);
        if(!show){generation++;adapter.setPage(0);if(search.hasFocus()){InputMethodManager imm=(InputMethodManager)activity.getSystemService(Context.INPUT_METHOD_SERVICE);if(imm!=null)imm.hideSoftInputFromWindow(search.getWindowToken(),0);search.clearFocus();}}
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
        new Thread(()->{List<AppInfo> loaded;try{loaded=appearance.display(InstalledApps.load(activity.getApplicationContext()),false);}catch(RuntimeException e){loaded=null;}
            final List<AppInfo> result=loaded;activity.runOnUiThread(()->{
                if(disposed || !resumed || !visible || activity.isFinishing() || activity.isDestroyed() || token!=generation)return;
                if(result==null){adapter.setApps(Collections.emptyList());empty.setText("Daftar aplikasi tidak dapat dibaca.");return;}
                adapter.setFavorites(favorites());adapter.setApps(result);updateEmpty();position();
            });
        },"installed-drawer-catalog").start();
    }
}
