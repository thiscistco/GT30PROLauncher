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
    private final Typeface doto;
    private final AppUi ui;
    private final List<AppInfo> all = new ArrayList<>();
    private List<AppInfo> shown = new ArrayList<>();
    private String query = "";
    private java.util.Set<String> favorites = new java.util.HashSet<>();
    public void setFavorites(java.util.Set<String> value) { favorites=new java.util.HashSet<>(value); notifyDataSetChanged(); }
    private int textColor = 0xFFFFFFFF, favoriteColor = 0xFFFFFFFF;
    public void setFavoriteColor(int color) { favoriteColor=color; notifyDataSetChanged(); }
    public void setTextColor(int color) { textColor = color; notifyDataSetChanged(); }

    public AppGridAdapter(Context context) {
        inflater = LayoutInflater.from(context);
        ui = new AppUi(context);
        doto = Typeface.createFromAsset(context.getAssets(), "fonts/Doto.ttf");
    }

    public void setApps(List<AppInfo> apps) {
        all.clear();
        all.addAll(apps);
        applyQuery();
    }
    public void setQuery(CharSequence value) { query=value==null?"":value.toString().toLowerCase(Locale.ROOT); applyQuery(); }
    private void applyQuery() {
        List<AppInfo> filtered=new ArrayList<>();
        for(AppInfo app:all) if(app.label.toLowerCase(Locale.ROOT).contains(query)) filtered.add(app);
        shown=filtered; notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return shown.size();
    }

    @Override
    public AppInfo getItem(int position) {
        return shown.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View view = convertView != null ? convertView : inflater.inflate(R.layout.item_app, parent, false);
        AppInfo info = shown.get(position);
        View plate=view.findViewById(R.id.icon_plate); plate.setDuplicateParentStateEnabled(true); ui.soft(plate,ui.control,false);
        ((ImageView) view.findViewById(R.id.icon)).setImageDrawable(info.icon);
        TextView label = view.findViewById(R.id.label);
        label.setTypeface(doto);
        label.setTextColor(textColor);
        boolean marked=favorites.contains(info.packageName);
        label.setText(info.label); ImageView badge=view.findViewById(R.id.favorite_badge); badge.setVisibility(marked?View.VISIBLE:View.GONE); badge.setColorFilter(favoriteColor);
        view.setContentDescription(info.label+(marked?", favorit":"")+". Tekan lama untuk mengubah favorit");
        return view;
    }

}
