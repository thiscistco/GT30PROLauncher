package com.gt30pro.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.BroadcastReceiver;
import android.graphics.Typeface;
import android.os.Build;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;
import java.util.Collections;
import java.util.List;

/**
 * Native search overlay for the shared shell's Super App page. The shell draws
 * the search field; this transparent input supplies the real keyboard,
 * accessibility and cross-page search behavior without a second visible
 * surface. Suggestion rows cover Super App modules, Setelan and the installed
 * applications listed by the App Drawer; tapping a row launches it.
 */
final class SuperSearchSurface {
    private final Activity activity;
    private final AppUi ui;
    private final DrawerAppearanceStore appearance;
    private final FrameLayout content, layer;
    private final EditText search;
    private final SearchSuggestions suggestions;
    private boolean visible, resumed, registered, disposed;
    private int generation;
    private final BroadcastReceiver packages = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) { if (visible && resumed) refresh(); }
    };

    SuperSearchSurface(Activity activity, Runnable openSettings) {
        this.activity = activity;
        ui = new AppUi(activity, true);
        appearance = new DrawerAppearanceStore(activity);
        content = activity.findViewById(android.R.id.content);
        layer = new FrameLayout(activity);
        layer.setTag("search_surface");
        layer.setClipChildren(false);
        layer.setVisibility(View.GONE);
        content.addView(layer, new FrameLayout.LayoutParams(-1, -1));

        search = new EditText(activity);
        search.setSingleLine(true);
        search.setHint("Cari...");
        search.setContentDescription("Cari aplikasi dan modul");
        search.setTextColor(ui.ink);
        search.setHintTextColor(ui.muted);
        search.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        search.setTypeface(AppUi.nunito(activity, Typeface.BOLD));
        // Transparent native input over the shell-drawn search field (same
        // pattern as the drawer): the shell stays the only visible surface.
        android.graphics.drawable.GradientDrawable focus = new android.graphics.drawable.GradientDrawable();
        focus.setColor(android.graphics.Color.TRANSPARENT);
        focus.setCornerRadius(dp(3.75f * SharedSearchGeometry.CSS_MM));
        focus.setStroke(dp(2), ui.ink);
        android.graphics.drawable.StateListDrawable focusState = new android.graphics.drawable.StateListDrawable();
        focusState.addState(new int[]{android.R.attr.state_focused}, focus);
        focusState.addState(new int[]{}, new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        search.setBackgroundTintList(null);
        search.setBackground(focusState);
        search.setIncludeFontPadding(false);
        search.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        layer.addView(search, new FrameLayout.LayoutParams(1, 1));

        suggestions = new SearchSuggestions(activity, openSettings);
        suggestions.setOnPicked(this::resetQuery);
        layer.addView(suggestions.asView(), new FrameLayout.LayoutParams(1, -2));

        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int count, int after) { }
            public void onTextChanged(CharSequence s, int st, int before, int count) { suggestions.update(s); }
            public void afterTextChanged(Editable e) { }
        });
        search.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) { hideKeyboard(); return true; }
            return false;
        });
        layer.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, orr, ob) -> position());
        layer.post(this::position);
    }

    private int dp(float value) { return Math.round(value * activity.getResources().getDisplayMetrics().density); }

    void setVisible(boolean show) {
        if (visible == show) return;
        visible = show;
        layer.setVisibility(show ? View.VISIBLE : View.GONE);
        if (!show) { resetQuery(); return; }
        position();
        if (resumed) refresh();
    }

    boolean isVisible() { return visible; }

    void onResume() {
        if (disposed) return;
        resumed = true;
        if (!registered) {
            IntentFilter f = new IntentFilter();
            f.addAction(Intent.ACTION_PACKAGE_ADDED);
            f.addAction(Intent.ACTION_PACKAGE_REMOVED);
            f.addAction(Intent.ACTION_PACKAGE_REPLACED);
            f.addAction(Intent.ACTION_PACKAGE_CHANGED);
            f.addDataScheme("package");
            try {
                if (Build.VERSION.SDK_INT >= 33) activity.registerReceiver(packages, f, Context.RECEIVER_EXPORTED);
                else activity.registerReceiver(packages, f);
                registered = true;
            } catch (RuntimeException ignored) { registered = false; }
        }
        if (visible) refresh();
    }

    void onPause() {
        resumed = false;
        generation++;
        if (registered) { try { activity.unregisterReceiver(packages); } catch (IllegalArgumentException ignored) { } registered = false; }
        if (search.hasFocus()) hideKeyboard();
    }

    void destroy() {
        onPause(); disposed = true;
        suggestions.destroy();
        if (layer.getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup) layer.getParent()).removeView(layer);
    }

    /** Force-hide keyboard and panel, e.g. when switching away from this page. */
    void reset() { resetQuery(); }

    private void refresh() {
        if (!visible || !resumed || disposed) return;
        int token = ++generation;
        new Thread(() -> {
            List<AppInfo> loaded = null;
            try { loaded = appearance.display(InstalledApps.load(activity.getApplicationContext()), false); }
            catch (RuntimeException ignored) { }
            final List<AppInfo> result = loaded;
            activity.runOnUiThread(() -> {
                if (disposed || !resumed || !visible || activity.isFinishing() || activity.isDestroyed() || token != generation) return;
                suggestions.setApps(result != null ? result : Collections.emptyList());
                suggestions.update(search.getText());
            });
        }, "super-search-catalog").start();
    }

    private void position() {
        int w = layer.getWidth(), h = layer.getHeight();
        if (w <= 0 || h <= 0) return;
        float scale = SharedAppearance.iconScale(activity);
        DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
        SharedSearchGeometry geometry = new SharedSearchGeometry(w, metrics, scale);
        search.setTextSize(geometry.textSizeSp);
        search.setPaddingRelative(geometry.paddingStart, 0, geometry.paddingEnd, 0);
        place(search, geometry.left, geometry.top, geometry.width, geometry.height);
        place(suggestions.asView(), geometry.left, geometry.top + geometry.height + dp(4), geometry.width, -2);
    }

    private void place(View view, int left, int top, int width, int height) {
        FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) view.getLayoutParams();
        if (p == null) p = new FrameLayout.LayoutParams(width, height);
        if (p.width != width || p.height != height || p.leftMargin != left || p.topMargin != top) {
            p.width = width; p.height = height; p.leftMargin = left; p.topMargin = top;
            view.setLayoutParams(p);
        }
    }

    private void resetQuery() {
        search.setText("");
        suggestions.hide();
        if (search.hasFocus()) search.clearFocus();
        hideKeyboard();
    }

    private void hideKeyboard() {
        android.view.inputmethod.InputMethodManager imm = (android.view.inputmethod.InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(search.getWindowToken(), 0);
    }
}
