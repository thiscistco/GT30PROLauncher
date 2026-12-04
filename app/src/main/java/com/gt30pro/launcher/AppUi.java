package com.gt30pro.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Shared visual language for launcher-owned applications, based on Calendar. */
final class AppUi {
    final boolean dark;
    private final boolean preserveFarmStyle, calendarStyle;
    final boolean refined;
    final int canvas, card, ink, muted, control, border, selected, selectedText, event, accent, red;
    final String choice;
    AppUi(Context context) { this(context, !(context instanceof MainActivity || context instanceof FarmEditorActivity)); }
    AppUi(Context context, boolean refined) {
        this.refined=refined;
        preserveFarmStyle = context instanceof FarmEditorActivity;
        calendarStyle = context instanceof CalendarActivity;
        choice = context.getSharedPreferences("calendar_appearance", Context.MODE_PRIVATE).getString("theme", "system");
        dark = "dark".equals(choice) || (!"light".equals(choice) &&
                (context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES);
        if (refined) {
            canvas = dark ? SharedThemeTokens.DARK_CANVAS : SharedThemeTokens.LIGHT_CANVAS;
            card = dark ? SharedThemeTokens.DARK_CARD : SharedThemeTokens.LIGHT_CARD;
            ink = dark ? SharedThemeTokens.DARK_INK : SharedThemeTokens.LIGHT_INK;
            muted = dark ? SharedThemeTokens.DARK_MUTED : SharedThemeTokens.LIGHT_MUTED;
            control = dark ? SharedThemeTokens.DARK_CARD : SharedThemeTokens.LIGHT_CARD;
            border = dark ? SharedThemeTokens.DARK_BORDER : SharedThemeTokens.LIGHT_BORDER;
        } else {
            canvas = dark ? 0xFF000000 : 0xFFE5E5E5;
            card = dark ? 0xFF10100E : 0xFFE5E5E5;
            ink = dark ? 0xFFF7F3E8 : 0xFF242424;
            muted = dark ? 0xFFC6BEB0 : 0xFF555555;
            control = dark ? 0xFF1E1B16 : 0xFFE5E5E5;
            border = dark ? 0xFF665342 : 0xFFB8B8B8;
        }
        selected = dark ? 0xFFFFB000 : 0xFF9F3D12;
        selectedText = dark ? 0xFF1C1200 : Color.WHITE;
        event = refined ? card : (dark ? 0xFF181510 : 0xFFE5E5E5);
        accent = dark ? 0xFFFFB000 : 0xFF9F3D12;
        red = dark ? (refined ? 0xFFFF776F : 0xFFFF625A) : 0xFFA92A1D;
    }
    int dp(Context c, int n) { return Math.round(n*c.getResources().getDisplayMetrics().density); }
    GradientDrawable surface(Context c, int color) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(c,12)); d.setStroke(dp(c,1),border); return d;
    }
    /** Clock-style soft surfaces for launcher-owned pages; never applied to home. */
    void soft(View view, int color, boolean recessed) { soft(view,color,recessed,12f); }
    void soft(View view, int color, boolean recessed, float cornerDp) { soft(view,color,recessed,cornerDp,null); }
    void softGradient(View view, int[] colors, float cornerDp) { soft(view,colors[0],false,cornerDp,colors); }
    private void soft(View view, int color, boolean recessed, float cornerDp, int[] gradient) {
        float density=view.getResources().getDisplayMetrics().density;
        android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();
        boolean button=view instanceof android.widget.Button || view instanceof ImageButton;
        // Icon plates and custom clickable text/layout controls are buttons too.
        boolean buttonPlate = !preserveFarmStyle && !(view instanceof android.widget.EditText) &&
                (view.isClickable() || view.isDuplicateParentStateEnabled() || view instanceof ImageView || view instanceof TextView);
        boolean outline = !buttonPlate;
        // Cards and calendar plates use a flat fill in the preview; only
        // ordinary control plates use its neutral raised gradient.
        boolean raisedGradient=!calendarStyle && !(view instanceof android.widget.LinearLayout) && !(view instanceof android.widget.ScrollView) && !(view instanceof android.widget.HorizontalScrollView);
        if(refined) {
            states.addState(new int[]{android.R.attr.state_pressed},new ClockSurfaceDrawable(density,color,dark,true,outline,cornerDp,gradient,true,raisedGradient));
            if(button) states.addState(new int[]{android.R.attr.state_focused,android.R.attr.state_selected},refinedFocusSurface(view,color,true,cornerDp,gradient,outline,raisedGradient));
            if(button) states.addState(new int[]{android.R.attr.state_focused},refinedFocusSurface(view,color,recessed,cornerDp,gradient,outline,raisedGradient));
            states.addState(new int[]{android.R.attr.state_selected},new ClockSurfaceDrawable(density,color,dark,true,outline,cornerDp,gradient,true,raisedGradient));
            states.addState(new int[]{},new ClockSurfaceDrawable(density,color,dark,recessed,outline,cornerDp,gradient,true,raisedGradient));
        } else {
            states.addState(new int[]{android.R.attr.state_pressed},new ClockSurfaceDrawable(density,color,dark,true,outline,cornerDp,gradient));
            if(button) states.addState(new int[]{android.R.attr.state_focused,android.R.attr.state_selected},focusSurface(view,color,true,cornerDp,gradient,outline));
            if(button) states.addState(new int[]{android.R.attr.state_focused},focusSurface(view,color,recessed,cornerDp,gradient,outline));
            states.addState(new int[]{android.R.attr.state_selected},new ClockSurfaceDrawable(density,color,dark,true,outline,cornerDp,gradient));
            states.addState(new int[]{},new ClockSurfaceDrawable(density,color,dark,recessed,outline,cornerDp,gradient));
        }
        if(button) {
            // Avoid a second platform elevation/foreground plate around the soft drawable.
            view.setStateListAnimator(null); view.setElevation(0f); view.setTranslationZ(0f);
            view.setForeground(null);
        }
        // Material widget defaults must not tint the shared drawable's colors.
        view.setBackgroundTintList(null);
        shadowLayer(view,refined); view.setBackground(states);
    }
    private static final java.util.WeakHashMap<View,Boolean> shadowListeners=new java.util.WeakHashMap<>();
    /** Let refined outer shadows extend beyond their view, but never outside a scroll viewport. */
    static void shadowLayer(View view,boolean refined) {
        boolean hardware=refined && android.os.Build.VERSION.SDK_INT>=28;
        view.setLayerType(hardware ? View.LAYER_TYPE_NONE : View.LAYER_TYPE_SOFTWARE,null);
        if(!hardware) return;
        if(!shadowListeners.containsKey(view)) {
            shadowListeners.put(view,Boolean.TRUE);
            view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View child) { enableShadowOverflow(child); }
                @Override public void onViewDetachedFromWindow(View child) { }
            });
        }
        if(view.isAttachedToWindow()) enableShadowOverflow(view);
    }
    private static void enableShadowOverflow(View child) {
        android.view.ViewParent parent=child.getParent();
        while(parent instanceof android.view.ViewGroup) {
            android.view.ViewGroup group=(android.view.ViewGroup)parent;
            // Keep scrolling contents clipped to the viewport.
            if(group instanceof android.widget.ScrollView || group instanceof android.widget.HorizontalScrollView || group instanceof android.widget.AbsListView) break;
            group.setClipChildren(false); group.setClipToPadding(false);
            parent=group.getParent();
        }
    }
    private android.graphics.drawable.Drawable refinedFocusSurface(View view,int color,boolean recessed,float cornerDp,int[] gradient,boolean outline,boolean raisedGradient) {
        float density=view.getResources().getDisplayMetrics().density;
        android.graphics.drawable.Drawable ring;
        if ((view.getContext() instanceof SuperAppActivity || view.getContext() instanceof AppDrawerActivity) && cornerDp>=36f) {
            // The shared voice controls are circular; keep their focus outline circular too.
            GradientDrawable circle=new GradientDrawable(); circle.setColor(Color.TRANSPARENT);
            circle.setCornerRadius(cornerDp*density); circle.setStroke(Math.max(1,Math.round(2*density)),ink); ring=circle;
        } else ring=new SoftFocusDrawable(ink,Math.max(1,Math.round(2*density)),density);
        android.graphics.drawable.LayerDrawable layers=new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{new ClockSurfaceDrawable(density,color,dark,recessed,outline,cornerDp,gradient,true,raisedGradient),ring});
        int inset=Math.round(4*density); layers.setLayerInset(1,inset,inset,inset,inset); return layers;
    }
    private android.graphics.drawable.Drawable focusSurface(View view,int color,boolean recessed,float cornerDp,int[] gradient,boolean outline) {
        float density=view.getResources().getDisplayMetrics().density;
        android.graphics.drawable.Drawable ring;
        if(cornerDp==12f) ring=new SoftFocusDrawable(ink,Math.max(1,Math.round(2*density)),density);
        else { GradientDrawable fixed=new GradientDrawable(); fixed.setColor(Color.TRANSPARENT); fixed.setCornerRadius(cornerDp*density); fixed.setStroke(Math.max(1,Math.round(2*density)),ink); ring=fixed; }
        android.graphics.drawable.LayerDrawable layers=new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{new ClockSurfaceDrawable(density,color,dark,recessed,outline,cornerDp,gradient),ring});
        int inset=Math.round(4*density); layers.setLayerInset(1,inset,inset,inset,inset); return layers;
    }
    void styleDialogButtons(AlertDialog dialog) {
        for(int which:new int[]{AlertDialog.BUTTON_POSITIVE,AlertDialog.BUTTON_NEGATIVE,AlertDialog.BUTTON_NEUTRAL}) {
            TextView button=dialog.getButton(which);
            if(button!=null) { soft(button,control,false); button.setTextColor(ink); }
        }
    }
    void window(Activity activity) {
        activity.getWindow().setStatusBarColor(canvas); activity.getWindow().setNavigationBarColor(canvas);
        activity.getWindow().getDecorView().setSystemUiVisibility(dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
    }
    /** Keep headers below system bars and physical display cutouts, without drawing a fake camera. */
    static int safeTopInset(android.view.WindowInsets insets) {
        int top=insets.getSystemWindowInsetTop();
        if(android.os.Build.VERSION.SDK_INT>=28 && insets.getDisplayCutout()!=null)
            top=Math.max(top,insets.getDisplayCutout().getSafeInsetTop());
        return top;
    }
    /** Apply exactly the same outer header origin to every launcher-owned page. */
    static void pageInsets(View root, View content, int bottomDp) {
        float density=content.getResources().getDisplayMetrics().density;
        int side=Math.round(20*density), top=Math.round(24*density), bottom=Math.round(bottomDp*density);
        content.setPadding(side,top,side,bottom);
        root.setOnApplyWindowInsetsListener((view,insets) -> {
            content.setPadding(side,top+safeTopInset(insets),side,bottom+insets.getSystemWindowInsetBottom());
            return insets;
        });
    }
    /** Match Super App's FrameLayout root even when the body is a ScrollView. */
    static void setPageContent(Activity activity, View body, View content, int bottomDp) {
        android.widget.FrameLayout root=new android.widget.FrameLayout(activity);
        root.addView(body,new android.widget.FrameLayout.LayoutParams(-1,-1));
        pageInsets(root,content,bottomDp);
        activity.setContentView(root);
    }
    AlertDialog.Builder dialog(Activity a) {
        return new AlertDialog.Builder(a, dark ? R.style.LauncherDialogDark : R.style.LauncherDialogLight) {
            @Override public AlertDialog show() {
                AlertDialog dialog = create();
                dialog.setOnShowListener(ignored -> {
                    Typeface font=Typeface.createFromAsset(a.getAssets(), "fonts/Doto.ttf");
                    TextView message=dialog.findViewById(android.R.id.message); if (message != null) message.setTypeface(font);
                    int titleId=a.getResources().getIdentifier("alertTitle","id","android");
                    View title=titleId == 0 ? null : dialog.findViewById(titleId); if (title instanceof TextView) ((TextView)title).setTypeface(font);
                    for (int which : new int[]{AlertDialog.BUTTON_POSITIVE,AlertDialog.BUTTON_NEGATIVE,AlertDialog.BUTTON_NEUTRAL}) {
                        TextView button=dialog.getButton(which); if (button != null) { button.setTypeface(font); if(!(a instanceof MainActivity)) { soft(button,control,false); button.setTextColor(ink); } }
                    }
                    android.widget.ListView list=dialog.getListView();
                    if (list != null) list.post(() -> { for (int i=0;i<list.getChildCount();i++) { View row=list.getChildAt(i); if (row instanceof TextView) ((TextView)row).setTypeface(font); } });
                });
                dialog.show();
                if (a instanceof BottomSwipeActivity) VoiceController.watchDialog((BottomSwipeActivity)a, dialog);
                return dialog;
            }
        };
    }
    ImageButton icon(Activity a, int resource, String description) {
        ImageButton button = new ImageButton(a); button.setImageResource(resource); button.setColorFilter(ink);
        button.setScaleType(ImageView.ScaleType.FIT_CENTER); button.setPadding(dp(a,12),dp(a,12),dp(a,12),dp(a,12));
        soft(button,control,false); button.setContentDescription(description); button.setTooltipText(description); return button;
    }
    /** Same dot-matrix arrow and 48 dp touch target as Calendar. */
    ImageButton backButton(Activity a) {
        ImageButton back = icon(a,R.drawable.ic_calendar_back,"Kembali");
        back.setOnClickListener(v -> a.finish()); return back;
    }
    LinearLayout header(Activity a, Typeface font, String title) {
        LinearLayout row = new LinearLayout(a); row.setGravity(Gravity.CENTER_VERTICAL); row.setBaselineAligned(false);
        row.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(a,48)));
        ImageButton back=backButton(a);
        row.addView(back,new LinearLayout.LayoutParams(dp(a,48),dp(a,48)));
        TextView label=new TextView(a); label.setText(title); label.setTextSize(20); label.setTextColor(ink);
        label.setAutoSizeTextTypeUniformWithConfiguration(14,20,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        label.setTypeface(font); label.setFontVariationSettings("'wght' 800"); label.setSingleLine(true); label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        row.addView(label,new LinearLayout.LayoutParams(0,-2,1));
        return row;
    }
}
