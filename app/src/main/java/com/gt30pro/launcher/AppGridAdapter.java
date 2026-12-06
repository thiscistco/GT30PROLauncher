package com.gt30pro.launcher;

import android.content.Context;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Adapter grid untuk laci aplikasi, mendukung filter pencarian. */
public class AppGridAdapter extends BaseAdapter {

    private final LayoutInflater inflater;
    private final Typeface font;
    private final boolean shared;
    private final float scale;
    private final float density;
    private final android.util.DisplayMetrics displayMetrics;
    private final AppUi ui;
    private final List<AppInfo> all = new ArrayList<>();
    private List<AppInfo> shown = new ArrayList<>();
    private AppInfo hiddenFolder;
    private String query = "";
    private int plateSize=0;
    private int page, pageSize=Integer.MAX_VALUE;
    int pageCount(){return Math.max(1,(int)(((long)shown.size()+pageSize-1)/pageSize));}
    int pageIndex(){return page;}
    int totalCount(){return shown.size();}
    void setPageSize(int size){size=Math.max(1,size);if(size==pageSize)return;int first=page*pageSize;pageSize=size;page=Math.min(first/pageSize,pageCount()-1);notifyDataSetChanged();}
    boolean setPage(int value){int next=Math.max(0,Math.min(value,pageCount()-1));if(next==page)return false;page=next;notifyDataSetChanged();return true;}
    boolean movePage(int direction){return setPage(direction>0?page+1:page-1);}
    private java.util.Set<String> favorites = new java.util.HashSet<>();
    public void setFavorites(java.util.Set<String> value) { favorites=new java.util.HashSet<>(value); notifyDataSetChanged(); }
    /** Plate edge in pixels; fitted by the hosting grid so both axes keep an exact 5 mm gap. */
    void setPlateSize(int pixels) { if(pixels<=0 || pixels==plateSize) return; plateSize=pixels; notifyDataSetChanged(); }
    /** Add the special folder tile at the end of the shared app grid. */
    void setHiddenFolder(android.graphics.drawable.Drawable icon) {
        AppInfo folder=new AppInfo();
        folder.label="Folder tersembunyi";
        folder.packageName="";
        folder.icon=icon;
        hiddenFolder=folder;
        applyQuery();
    }
    boolean isHiddenFolder(AppInfo app) { return hiddenFolder!=null && app==hiddenFolder; }
    private int textColor = 0xFFFFFFFF, favoriteColor = 0xFFFFFFFF;
    public void setFavoriteColor(int color) { favoriteColor=color; notifyDataSetChanged(); }
    public void setTextColor(int color) { textColor = color; notifyDataSetChanged(); }

    public AppGridAdapter(Context context) { this(context,false); }
    AppGridAdapter(Context context,boolean shared) {
        inflater = LayoutInflater.from(context);
        ui = new AppUi(context);
        this.shared=shared;scale=shared?SharedAppearance.iconScale(context):1f;
        displayMetrics=context.getResources().getDisplayMetrics();
        density=displayMetrics.density;
        font = AppUi.nunito(context);
    }
    private int dp(float value){return Math.round(value*density);}

    public void setApps(List<AppInfo> apps) {
        all.clear();
        all.addAll(apps);
        applyQuery();
    }
    public void setQuery(CharSequence value) { page=0;query=value==null?"":value.toString().toLowerCase(Locale.ROOT); applyQuery(); }
    private void applyQuery() {
        List<AppInfo> filtered=new ArrayList<>();
        for(AppInfo app:all) if(app.label.toLowerCase(Locale.ROOT).contains(query)) filtered.add(app);
        // The folder is a grid item, not an installed app: keep it last and
        // only show it when no search is active or its own name matches.
        if(hiddenFolder!=null && (query.isEmpty() || hiddenFolder.label.toLowerCase(Locale.ROOT).contains(query))) filtered.add(hiddenFolder);
        shown=filtered;page=Math.min(page,pageCount()-1); notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return Math.min(pageSize,Math.max(0,shown.size()-page*pageSize));
    }

    @Override
    public AppInfo getItem(int position) {
        return shown.get(page*pageSize+position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View view = convertView != null ? convertView : inflater.inflate(R.layout.item_app, parent, false);
        // Render the same page-relative item used for click and long-click.
        AppInfo info = getItem(position);
        View plate=view.findViewById(R.id.icon_plate); plate.setDuplicateParentStateEnabled(true);
        // The host fits the plate to the shared grid (5 mm gap both axes);
        // the glyph keeps the approved 75% proportion; shadows live in the reserved pad.
        if(shared)ui.appIconPlate(plate);else ui.soft(plate,ui.control,false);
        ImageView icon=view.findViewById(R.id.icon);icon.setImageDrawable(info.icon);
        // Third-party app icons keep their original images; only the
        // launcher-made hidden-folder glyph is tinted to the theme ink.
        if(shared){ if(isHiddenFolder(info))icon.setColorFilter(ui.ink,android.graphics.PorterDuff.Mode.SRC_IN); else icon.clearColorFilter(); }
        else icon.clearColorFilter();
        if(shared){
            int edge=plateSize>0?plateSize:Math.max(1,Math.round(12.5f*density));
            // Glyph keeps the approved 75% proportion; button size scales the glyph only.
            float glyph=Math.min(.92f, .75f*scale);
            int padding=Math.round((1f-glyph)/2f*edge);
            ViewGroup.LayoutParams plateParams=plate.getLayoutParams();plateParams.width=edge;plateParams.height=edge;plate.setLayoutParams(plateParams);
            ViewGroup.LayoutParams iconParams=icon.getLayoutParams();iconParams.width=edge;iconParams.height=edge;icon.setLayoutParams(iconParams);icon.setPadding(padding,padding,padding,padding);
            View badge=view.findViewById(R.id.favorite_badge);ViewGroup.LayoutParams badgeParams=badge.getLayoutParams();badgeParams.width=dp(16*scale);badgeParams.height=dp(16*scale);badge.setLayoutParams(badgeParams);
            view.setPadding(0,0,0,0);
        }
        TextView label = view.findViewById(R.id.label);
        label.setTypeface(font);if(shared)label.setTextSize(11*scale);
        label.setTextColor(textColor);
        boolean folder=isHiddenFolder(info),marked=!folder && favorites.contains(info.packageName);
        label.setText(info.label); label.setVisibility(shared?View.GONE:View.VISIBLE);
        ImageView badge=view.findViewById(R.id.favorite_badge); if(shared)badge.setImageResource(R.drawable.ic_shared_favorite); badge.setVisibility(marked?View.VISIBLE:View.GONE); badge.setColorFilter(favoriteColor);
        view.setContentDescription(folder?"Folder tersembunyi. Ketuk untuk membuka":info.label+(marked?", favorit":"")+". Tekan lama untuk mengelola aplikasi");
        return view;
    }

}
