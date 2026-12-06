package com.gt30pro.launcher;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Typeface;
import android.util.DisplayMetrics;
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
    private final DrawerAppearanceStore appearance;
    private String pendingIcon;
    static final int PICK_ICON=7341;
    private final AppGridAdapter adapter;
    private final AppUi ui;
    private final SearchSuggestions suggestions;
    private java.util.List<AppInfo> displayed = java.util.Collections.emptyList();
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
        search.setTypeface(AppUi.nunito(activity,Typeface.BOLD));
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
        grid=new GridView(activity){
            @Override public void onInitializeAccessibilityNodeInfo(android.view.accessibility.AccessibilityNodeInfo info){super.onInitializeAccessibilityNodeInfo(info);info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);info.setScrollable(adapter.pageCount()>1);}
            @Override public boolean performAccessibilityAction(int action,android.os.Bundle args){if(action==android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)return movePage(1);if(action==android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)return movePage(-1);return super.performAccessibilityAction(action,args);}
        };grid.setTag("installed_drawer_grid");grid.setNumColumns(1);grid.setStretchMode(GridView.NO_STRETCH);
        grid.setClipToPadding(false);grid.setSelector(android.R.color.transparent);
        adapter=new AppGridAdapter(activity,true);adapter.setTextColor(ui.ink);adapter.setFavoriteColor(ui.red);
        android.graphics.drawable.Drawable folderIcon=activity.getDrawable(R.drawable.ic_hidden_folder).mutate();folderIcon.setTint(ui.ink);
        adapter.setHiddenFolder(folderIcon);grid.setAdapter(adapter);
        layer.addView(grid,new FrameLayout.LayoutParams(1,1));
        empty=new TextView(activity);empty.setTextColor(ui.muted);empty.setTextSize(14*SharedAppearance.fontScale(activity));empty.setGravity(Gravity.CENTER);
        empty.setTypeface(AppUi.nunito(activity,Typeface.NORMAL));
        empty.setText("Memuat aplikasi perangkat…");empty.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        layer.addView(empty,new FrameLayout.LayoutParams(1,1));grid.setEmptyView(empty);
        suggestions=new SearchSuggestions(activity, this::openDeviceSettings);
        suggestions.setOnPicked(this::resetQuery);
        layer.addView(suggestions.asView(),new FrameLayout.LayoutParams(1,-2));
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int count,int after){} public void onTextChanged(CharSequence s,int st,int before,int count){adapter.setQuery(s);grid.setSelection(0);updateEmpty();suggestions.update(s);position();}public void afterTextChanged(Editable e){}});
        grid.setOnItemClickListener((parent,v,position,id)->{AppInfo app=adapter.getItem(position);if(adapter.isHiddenFolder(app)){showHidden();return;}if(!InstalledApps.launch(activity,app.component)){Toast.makeText(activity,"Aplikasi tidak tersedia.",Toast.LENGTH_SHORT).show();refresh();}});
        grid.setOnItemLongClickListener((parent,v,position,id)->{AppInfo app=adapter.getItem(position);if(adapter.isHiddenFolder(app)){showHidden();return true;}showActions(app);return true;});
        layer.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,orr,ob)->position());
        layer.post(this::position);
    }
    private int dp(float v){return Math.round(v*activity.getResources().getDisplayMetrics().density);}
    private void openDeviceSettings(){
        try { activity.startActivity(new android.content.Intent(android.provider.Settings.ACTION_SETTINGS)); }
        catch (android.content.ActivityNotFoundException | SecurityException e) { toast("Pengaturan perangkat tidak tersedia."); }
    }
    private void resetQuery(){
        search.setText("");
        suggestions.hide();
        if(search.hasFocus())search.clearFocus();
        android.view.inputmethod.InputMethodManager imm=(android.view.inputmethod.InputMethodManager)activity.getSystemService(Context.INPUT_METHOD_SERVICE);
        if(imm!=null)imm.hideSoftInputFromWindow(search.getWindowToken(),0);
    }
    private Set<String> favorites(){return new HashSet<>(activity.getSharedPreferences("launcher_favorites",Context.MODE_PRIVATE).getStringSet("apps",Collections.emptySet()));}
    private void position(){
        int w=layer.getWidth(),h=layer.getHeight();if(w<=0 || h<=0)return;
        float scale=SharedAppearance.iconScale(activity);
        DisplayMetrics metrics=activity.getResources().getDisplayMetrics();
        SharedSearchGeometry geometry=new SharedSearchGeometry(w,metrics,scale);
        search.setTextSize(geometry.textSizeSp);
        search.setPaddingRelative(geometry.paddingStart,0,geometry.paddingEnd,0);
        FrameLayout.LayoutParams sp=(FrameLayout.LayoutParams)search.getLayoutParams();
        if(sp.width!=geometry.width || sp.height!=geometry.height || sp.leftMargin!=geometry.left || sp.topMargin!=geometry.top){sp.width=geometry.width;sp.height=geometry.height;sp.leftMargin=geometry.left;sp.topMargin=geometry.top;search.setLayoutParams(sp);}
        place(suggestions.asView(),geometry.left,geometry.top+geometry.height+dp(4),geometry.width,-2);
        GridGeometry.Bounds bounds=GridGeometry.area(activity,w,h);
        // The hidden folder is the final grid item, so the paged grid uses the
        // full content area without a separate button row.
        int columns=SharedAppearance.gridColumns(activity),rows=SharedAppearance.gridRows(activity);
        GridGeometry.Placement placement=GridGeometry.place(bounds.width,bounds.height,columns,rows,metrics);
        if(grid.getNumColumns()!=placement.columns)grid.setNumColumns(placement.columns);
        if(grid.getColumnWidth()!=placement.plate)grid.setColumnWidth(placement.plate);
        if(grid.getHorizontalSpacing()!=placement.gap)grid.setHorizontalSpacing(placement.gap);
        if(grid.getVerticalSpacing()!=placement.gap)grid.setVerticalSpacing(placement.gap);
        // Shadows of edge plates stay inside the reserved shadow pad, so the
        // last column is never clipped by the list viewport.
        grid.setPadding(placement.pad,placement.pad,placement.pad,placement.pad);
        adapter.setPlateSize(placement.plate);
        adapter.setPageSize(placement.cellCount());
        int left=bounds.left+placement.left,top=bounds.top+placement.top;
        place(grid,left,top,placement.width,placement.height);place(empty,bounds.left,bounds.top,bounds.width,bounds.height);
    }
    private void place(View view,int left,int top,int width,int height){FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)view.getLayoutParams();if(p.width!=width||p.height!=height||p.leftMargin!=left||p.topMargin!=top){p.width=width;p.height=height;p.leftMargin=left;p.topMargin=top;view.setLayoutParams(p);}}
    boolean movePage(int direction){
        if(!visible)return false;
        // Left from the final drawer page continues to Super App instead of
        // wrapping back to the first page.
        if(direction>0 && adapter.pageIndex()>=adapter.pageCount()-1){
            if(activity instanceof AppDrawerActivity){((AppDrawerActivity)activity).openSuper();}
            else if(activity instanceof SuperAppActivity){((SuperAppActivity)activity).setPage(false,true);}
            else return false;
            grid.announceForAccessibility("Super App");
            return true;
        }
        if(!adapter.movePage(direction))return false;
        grid.setSelection(0);grid.announceForAccessibility("Halaman "+(adapter.pageIndex()+1)+" dari "+adapter.pageCount());return true;
    }
    private void showActions(AppInfo app){
        final Set<String> fav=favorites();final boolean marked=fav.contains(app.packageName);
        String[] actions={"Ganti ikon","Ikon asli","Ganti nama",marked?"Hapus favorit":"Tambah favorit","Sembunyikan","Uninstall"};
        int[] icons={R.drawable.ic_dialog_edit,R.drawable.ic_dialog_restore,R.drawable.ic_dialog_edit,
                marked?R.drawable.ic_dialog_delete:R.drawable.ic_dialog_add,R.drawable.ic_dialog_show,R.drawable.ic_dialog_delete};
        final android.app.Dialog dialog=new android.app.Dialog(activity);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        android.widget.LinearLayout panel=new android.widget.LinearLayout(activity);
        panel.setOrientation(android.widget.LinearLayout.VERTICAL);
        panel.setTag("app_actions_dialog");
        panel.setClipChildren(false);panel.setClipToPadding(false);
        int padding=dp(10);panel.setPadding(padding,padding,padding,padding);
        android.graphics.drawable.GradientDrawable background=new android.graphics.drawable.GradientDrawable();
        background.setColor(ui.card);background.setCornerRadius(dp(16));
        panel.setBackground(background);

        android.widget.LinearLayout heading=new android.widget.LinearLayout(activity);
        heading.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.setClipChildren(false);heading.setClipToPadding(false);
        TextView name=new TextView(activity);
        name.setText(app.label);name.setTextColor(ui.ink);name.setTextSize(16);
        name.setTypeface(AppUi.nunito(activity,Typeface.BOLD));name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);name.setGravity(Gravity.CENTER_VERTICAL);
        heading.addView(name,new android.widget.LinearLayout.LayoutParams(0,dp(44),1));

        android.widget.ImageButton close=new android.widget.ImageButton(activity);
        close.setImageResource(R.drawable.ic_dialog_cancel);close.setColorFilter(ui.ink);
        close.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        close.setPadding(dp(8),dp(8),dp(8),dp(8));close.setMinimumWidth(0);close.setMinimumHeight(0);
        close.setContentDescription("Tutup");close.setTooltipText("Tutup");
        // The same settings-strength treatment keeps the icon-only close
        // control visible and its upper-left light source consistent.
        ui.soft(close,ui.control,false);
        close.setOnClickListener(v->dialog.dismiss());
        heading.addView(close,new android.widget.LinearLayout.LayoutParams(dp(40),dp(40)));
        android.widget.LinearLayout.LayoutParams headingParams=new android.widget.LinearLayout.LayoutParams(-1,-2);
        headingParams.bottomMargin=dp(5);panel.addView(heading,headingParams);

        for(int i=0;i<actions.length;i++){
            final int which=i;
            TextView action=new TextView(activity);
            action.setText(actions[i]);action.setTextColor(ui.ink);action.setTextSize(13);
            action.setTypeface(AppUi.nunito(activity,Typeface.BOLD));
            action.setGravity(Gravity.CENTER_VERTICAL);action.setSingleLine(true);
            action.setEllipsize(android.text.TextUtils.TruncateAt.END);
            action.setPadding(dp(11),0,dp(11),0);
            android.graphics.drawable.Drawable icon=activity.getDrawable(icons[i]).mutate();
            icon.setTint(ui.ink);int iconSize=dp(18);icon.setBounds(0,0,iconSize,iconSize);
            action.setCompoundDrawablesRelative(icon,null,null,null);action.setCompoundDrawablePadding(dp(9));
            action.setOnClickListener(v->{dialog.dismiss();performAction(which,app,fav,marked);});
            ui.soft(action,ui.control,false,12f);
            android.widget.LinearLayout.LayoutParams params=new android.widget.LinearLayout.LayoutParams(-1,dp(42));
            params.topMargin=dp(3);panel.addView(action,params);
        }
        dialog.setContentView(panel);
        dialog.setCanceledOnTouchOutside(true);
        android.view.Window window=dialog.getWindow();
        if(window!=null){
            window.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
            window.setDimAmount(.45f);
        }
        if(activity instanceof BottomSwipeActivity)VoiceController.watchDialog((BottomSwipeActivity)activity,dialog);
        dialog.show();
        if(window!=null){
            int available=Math.max(1,activity.getResources().getDisplayMetrics().widthPixels-2*dp(24));
            window.setLayout(Math.min(dp(312),available),android.view.WindowManager.LayoutParams.WRAP_CONTENT);
        }
    }
    private void performAction(int which,AppInfo app,Set<String> fav,boolean marked){
        switch(which){
            case 0:chooseIcon(app.component);break;
            case 1:if(!appearance.resetIcon(app.component))toast("Ikon tidak dapat dikembalikan.");refresh();break;
            case 2:rename(app);break;
            case 3:if(marked)fav.remove(app.packageName);else fav.add(app.packageName);
                if(activity.getSharedPreferences("launcher_favorites",Context.MODE_PRIVATE).edit().putStringSet("apps",fav).commit())adapter.setFavorites(fav);else toast("Favorit tidak dapat disimpan.");break;
            case 4:if(appearance.hide(app.component,true))refresh();else toast("Aplikasi tidak dapat disembunyikan.");break;
            case 5:uninstall(app);break;
        }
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
        if(!show){generation++;suggestions.hide();adapter.setPage(0);if(search.hasFocus()){InputMethodManager imm=(InputMethodManager)activity.getSystemService(Context.INPUT_METHOD_SERVICE);if(imm!=null)imm.hideSoftInputFromWindow(search.getWindowToken(),0);search.clearFocus();}}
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
    void destroy(){onPause();disposed=true;suggestions.destroy();content.removeView(layer);}
    private void updateEmpty(){empty.setText(search.getText().length()>0?"Tidak ada aplikasi yang cocok.":"Tidak ada aplikasi yang dapat dibuka pada profil ini.");}
    private void refresh(){
        if(!visible || !resumed || disposed)return;
        int token=++generation;empty.setText("Memuat aplikasi perangkat…");
        new Thread(()->{List<AppInfo> loaded;try{loaded=appearance.display(InstalledApps.load(activity.getApplicationContext()),false);}catch(RuntimeException e){loaded=null;}
            final List<AppInfo> result=loaded;activity.runOnUiThread(()->{
                if(disposed || !resumed || !visible || activity.isFinishing() || activity.isDestroyed() || token!=generation)return;
                if(result==null){displayed=Collections.emptyList();suggestions.setApps(displayed);suggestions.update(search.getText());adapter.setApps(Collections.emptyList());empty.setText("Daftar aplikasi tidak dapat dibaca.");return;}
                displayed=result;suggestions.setApps(result);
                adapter.setFavorites(favorites());adapter.setApps(result);updateEmpty();suggestions.update(search.getText());position();
            });
        },"installed-drawer-catalog").start();
    }
}
