package com.gt30pro.launcher;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Suggestion panel for the shared search box on both launcher pages.
 * Matching rows, in order: built-in Super App modules, the Setelan shortcut,
 * then installed applications; at most {@link #MAX_ROWS} rows are shown.
 * The owning surface supplies the displayed installed-app list and the
 * Setelan action; module data comes from {@link SuperModules}.
 */
final class SearchSuggestions {
    static final int MAX_ROWS = 6;
    static final String SETTINGS_LABEL = "Setelan";
    private final Activity activity;
    private final AppUi ui;
    private final LinearLayout panel;
    private final Runnable settingsAction;
    private Runnable onPicked = () -> { };
    private List<AppInfo> apps = Collections.emptyList();

    SearchSuggestions(Activity activity, Runnable openSettings) {
        this.activity=activity;
        this.settingsAction=openSettings != null ? openSettings : () -> { };
        ui=new AppUi(activity,true);
        panel=new LinearLayout(activity);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setTag("search_suggestions");
        panel.setVisibility(View.GONE);
        panel.setClipToPadding(false);
        int padding=dp(4);
        panel.setPadding(padding,padding,padding,padding);
        android.graphics.drawable.GradientDrawable card=new android.graphics.drawable.GradientDrawable();
        card.setColor(ui.card);
        card.setCornerRadius(dp(4f*SharedSearchGeometry.CSS_MM));
        card.setStroke(Math.max(1,dp(1)),ui.border);
        panel.setBackground(card);
        panel.setElevation(dp(6));
    }

    /** Panel root; the owning surface positions it below its search field. */
    View asView() { return panel; }

    /** Invoked after any suggestion is activated (e.g. to clear the field). */
    void setOnPicked(Runnable listener) { onPicked = listener != null ? listener : () -> { }; }

    /** Displayed (renamed, deduplicated) catalog used for matching and launch. */
    void setApps(List<AppInfo> displayed) { apps = displayed != null ? displayed : Collections.emptyList(); }

    boolean isShowing() { return panel.getVisibility() == View.VISIBLE; }

    /** Rebuild rows for the current query; hides the panel for blank queries. */
    void update(CharSequence query) {
        panel.removeAllViews();
        String text=SearchQuery.clean(query == null ? null : query.toString());
        if(text.isEmpty()) { panel.setVisibility(View.GONE); return; }
        List<Row> rows=new ArrayList<>();
        java.util.Set<String> used=new java.util.HashSet<>();
        for(SuperModules.Module module : SuperModules.ALL) {
            if(rows.size() >= MAX_ROWS) break;
            if(SearchQuery.matches(module.label,text)) {
                final SuperModules.Module target=module;
                used.add(module.label.toLowerCase(java.util.Locale.ROOT));
                rows.add(Row.icon(activity,ui,module.icon,module.label,pick(() -> { if(!SuperModules.open(activity,target)) toast("Aplikasi tidak tersedia."); })));
            }
        }
        if(rows.size() < MAX_ROWS && SearchQuery.matches(SETTINGS_LABEL,text)) {
            used.add(SETTINGS_LABEL.toLowerCase(java.util.Locale.ROOT));
            rows.add(Row.icon(activity,ui,R.drawable.ic_dock_settings,SETTINGS_LABEL,pick(settingsAction)));
        }
        for(AppInfo app : apps) {
            if(rows.size() >= MAX_ROWS) break;
            if(SearchQuery.matches(app.label,text)) {
                final AppInfo target=app;
                // Skip an app whose label is already offered by a module/Setelan row.
                if(used.contains(app.label.toLowerCase(java.util.Locale.ROOT))) continue;
                rows.add(Row.drawable(activity,ui,target.icon,target.label,pick(() -> { if(!InstalledApps.launch(activity,target.component)) toast("Aplikasi tidak tersedia."); })));
            }
        }
        if(rows.isEmpty()) {
            TextView empty=new TextView(activity);
            empty.setText("Tidak ada hasil.");
            empty.setTextColor(ui.muted);
            empty.setTextSize(13*SharedAppearance.fontScale(activity));
            empty.setGravity(Gravity.CENTER_VERTICAL);
            empty.setTypeface(AppUi.nunito(activity,Typeface.BOLD));
            empty.setPadding(dp(11),0,dp(11),0);
            android.widget.LinearLayout.LayoutParams params=new android.widget.LinearLayout.LayoutParams(-1,dp(44));
            empty.setLayoutParams(params);
            panel.addView(empty);
        } else {
            for(Row row : rows) panel.addView(row.view);
        }
        panel.setVisibility(View.VISIBLE);
    }

    /** Clear the rows and hide the panel (keyboard/overlay reset paths). */
    void hide() { panel.removeAllViews(); panel.setVisibility(View.GONE); }

    /** Detach from the window; call from the owning surface's destroy(). */
    void destroy() { hide(); if(panel.getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup)panel.getParent()).removeView(panel); }

    private Runnable pick(Runnable action) { return () -> { if(action != null) action.run(); onPicked.run(); }; }
    private void toast(String message) { Toast.makeText(activity,message,Toast.LENGTH_SHORT).show(); }
    private int dp(float value) { return Math.round(value*activity.getResources().getDisplayMetrics().density); }

    /** One suggestion row: glyph, label, and its launch action. */
    private static final class Row {
        final View view;
        private Row(View view) { this.view=view; }
        static Row icon(Context context,AppUi ui,int iconRes,String label,Runnable action) {
            android.graphics.drawable.Drawable icon=context.getDrawable(iconRes);
            if(icon != null) icon=icon.mutate();
            if(icon != null) icon.setTint(ui.ink);
            return build(context,ui,icon,label,action);
        }
        static Row drawable(Context context,AppUi ui,android.graphics.drawable.Drawable icon,String label,Runnable action) {
            return build(context,ui,icon,label,action);
        }
        private static Row build(Context context,AppUi ui,android.graphics.drawable.Drawable icon,String label,Runnable action) {
            LinearLayout row=new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setTag("search_suggestion_row");
            int padding=dp(context,11);
            row.setPadding(dp(context,11),0,dp(context,11),0);
            row.setClickable(true);
            row.setFocusable(true);
            row.setContentDescription(label);
            ImageView glyph=new ImageView(context);
            int edge=dp(context,26);
            android.widget.LinearLayout.LayoutParams glyphParams=new android.widget.LinearLayout.LayoutParams(edge,edge);
            glyph.setLayoutParams(glyphParams);
            glyph.setScaleType(ImageView.ScaleType.FIT_CENTER);
            glyph.setAdjustViewBounds(false);
            if(icon != null) glyph.setImageDrawable(icon);
            row.addView(glyph);
            TextView text=new TextView(context);
            text.setText(label);
            text.setTextColor(ui.ink);
            text.setTextSize(13*SharedAppearance.fontScale(context));
            text.setSingleLine(true);
            text.setEllipsize(android.text.TextUtils.TruncateAt.END);
            text.setTypeface(AppUi.nunito(context,Typeface.BOLD));
            text.setGravity(Gravity.CENTER_VERTICAL);
            android.widget.LinearLayout.LayoutParams textParams=new android.widget.LinearLayout.LayoutParams(0,-1,1);
            textParams.leftMargin=dp(context,11);
            text.setLayoutParams(textParams);
            row.addView(text);
            row.setOnClickListener(v -> { if(action != null) action.run(); });
            row.setOnKeyListener((v,keyCode,event) -> {
                if(keyCode == android.view.KeyEvent.KEYCODE_ENTER || keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER) {
                    if(event.getAction() == android.view.KeyEvent.ACTION_UP) { if(action != null) action.run(); return true; }
                }
                return false;
            });
            android.widget.LinearLayout.LayoutParams params=new android.widget.LinearLayout.LayoutParams(-1,dp(context,46));
            params.topMargin=dp(context,2);
            row.setLayoutParams(params);
            row.setAccessibilityDelegate(null);
            ui.soft(row,ui.control,false,10f);
            return new Row(row);
        }
        private static int dp(Context context,float value) { return Math.round(value*context.getResources().getDisplayMetrics().density); }
    }
}
