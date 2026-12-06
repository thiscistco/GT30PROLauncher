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
    private final Context context;
    private final boolean preserveFarmStyle, calendarStyle, dialogStyle;
    private static final java.util.WeakHashMap<AlertDialog,Boolean> dialogListeners=new java.util.WeakHashMap<>();
    private static final java.util.WeakHashMap<AlertDialog,Boolean> watchedDialogs=new java.util.WeakHashMap<>();
    private static final java.util.WeakHashMap<android.widget.ListView,Boolean> listListeners=new java.util.WeakHashMap<>();
    final boolean refined;
    final int canvas, card, ink, muted, control, border, selected, selectedText, event, accent, red;
    final String choice;
    AppUi(Context context) { this(context, !(context instanceof MainActivity || context instanceof FarmEditorActivity)); }
    AppUi(Context context, boolean refined) { this(context, refined, false); }
    private AppUi(Context context, boolean refined, boolean dialogStyle) {
        this.context=context;
        this.refined=refined;
        this.dialogStyle=dialogStyle;
        preserveFarmStyle = !dialogStyle && context instanceof FarmEditorActivity;
        calendarStyle = !dialogStyle && context instanceof CalendarActivity;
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
    /** Nunito is the shared launcher font for every native surface and dialog. */
    static Typeface nunito(Context context) { return Typeface.createFromAsset(context.getAssets(), "fonts/Nunito.ttf"); }
    static Typeface nunito(Context context, int style) { return Typeface.create(nunito(context), style); }
    static void applyFont(View view, Typeface font) {
        if (view instanceof TextView) ((TextView)view).setTypeface(font);
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group=(android.view.ViewGroup)view;
            for (int i=0;i<group.getChildCount();i++) applyFont(group.getChildAt(i),font);
        }
    }
    /** Dialogs always use the neutral shared design, even when opened from
     * Home or the separately styled Game editor. */
    private AppUi dialogTheme() { return dialogStyle ? this : new AppUi(context, true, true); }
    GradientDrawable surface(Context c, int color) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(c,12)); d.setStroke(dp(c,1),border); return d;
    }
    /** Clock-style soft surfaces for launcher-owned pages; never applied to home. */
    void soft(View view, int color, boolean recessed) { soft(view,color,recessed,12f); }
    void soft(View view, int color, boolean recessed, float cornerDp) { soft(view,color,recessed,cornerDp,null); }
    /** Recessed field with a visible rounded rim, matching custom dialog forms. */
    void inset(View view, int color, float cornerDp) {
        float density=view.getResources().getDisplayMetrics().density;
        android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed},new ClockSurfaceDrawable(density,color,dark,true,true,cornerDp,null,true,false));
        states.addState(new int[]{},new ClockSurfaceDrawable(density,color,dark,true,true,cornerDp,null,true,false));
        view.setBackgroundTintList(null);
        shadowLayer(view,refined);
        view.setBackground(states);
    }
    void softGradient(View view, int[] colors, float cornerDp) { soft(view,colors[0],false,cornerDp,colors); }
    /** App Drawer and Super App module icon buttons keep their full physical
     * 12.5 mm plate at Medium. The shared dock-settings-button shadow occupies
     * the surrounding grid gap on hardware canvases instead of shrinking the
     * visible squircle. */
    void appIconPlate(View view) {
        float density=view.getResources().getDisplayMetrics().density;
        android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed},new AppIconPlateDrawable(density,control,dark,true));
        states.addState(new int[]{android.R.attr.state_selected},new AppIconPlateDrawable(density,control,dark,true));
        states.addState(new int[]{},new AppIconPlateDrawable(density,control,dark,false));
        view.setStateListAnimator(null);view.setElevation(0f);view.setTranslationZ(0f);view.setForeground(null);
        view.setBackgroundTintList(null);
        shadowLayer(view,refined);view.setBackground(states);
    }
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
        AppUi theme=dialogTheme();
        for(int which:new int[]{AlertDialog.BUTTON_POSITIVE,AlertDialog.BUTTON_NEGATIVE,AlertDialog.BUTTON_NEUTRAL}) {
            TextView button=dialog.getButton(which);
            if(button!=null) { theme.soft(button,theme.control,false); button.setTextColor(theme.ink); }
        }
    }
    /** Date/time pickers are AlertDialogs too; give them the same shared
     * window, font, convex actions and recessed controls as every other dialog. */
    void picker(AlertDialog dialog) { prepareDialog(null,dialog); }
    /** Prepare any launcher-owned AlertDialog, including pickers opened with
     * a theme argument, without replacing the caller's OnShowListener. */
    private void prepareDialog(Activity activity,AlertDialog dialog) {
        final AppUi theme=dialogTheme();
        if (dialog.getWindow()!=null) {
            dialog.getWindow().setBackgroundDrawable(theme.dialogBackground(dialog));
            dialog.getWindow().setDimAmount(.55f);
            dialog.getWindow().getDecorView().setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        }
        View decor=dialog.getWindow()==null ? null : dialog.getWindow().getDecorView();
        if (decor!=null && !dialogListeners.containsKey(dialog)) {
            dialogListeners.put(dialog,Boolean.TRUE);
            decor.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob) -> {
                theme.styleDialogContents(dialog);
                if (dialog.isShowing() && activity!=null) watchDialog(activity,dialog);
            });
        }
        theme.styleDialogContents(dialog);
        if (dialog.isShowing() && activity!=null) watchDialog(activity,dialog);
    }
    private static void watchDialog(Activity activity,AlertDialog dialog) {
        if (!(activity instanceof BottomSwipeActivity) || watchedDialogs.containsKey(dialog)) return;
        watchedDialogs.put(dialog,Boolean.TRUE);
        VoiceController.watchDialog((BottomSwipeActivity)activity,dialog);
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
        final AppUi theme=dialogTheme();
        return new AlertDialog.Builder(a, theme.dark ? R.style.LauncherDialogDark : R.style.LauncherDialogLight) {
            @Override public AlertDialog create() {
                AlertDialog dialog=super.create();
                theme.prepareDialog(a,dialog);
                return dialog;
            }
            @Override public AlertDialog show() {
                AlertDialog dialog=super.show();
                theme.styleDialogContents(dialog);
                watchDialog(a,dialog);
                return dialog;
            }
        };
    }
    android.graphics.drawable.Drawable dialogBackground(AlertDialog dialog) {
        AppUi theme=dialogTheme();
        // Raised outer card; lists and forms inside use the matching recessed well.
        return new ClockSurfaceDrawable(dialog.getContext().getResources().getDisplayMetrics().density,
                theme.card,theme.dark,false,true,22f,null,true,true);
    }
    /** Shared dialog chrome: Nunito, convex actions, inset lists/forms, and
     * rounded-line icons. System and third-party dialogs are not modified. */
    void styleDialogContents(AlertDialog dialog) {
        AppUi theme=dialogTheme();
        Typeface font=nunito(dialog.getContext());
        View decor=dialog.getWindow()==null ? null : dialog.getWindow().getDecorView();
        if (decor!=null) styleDialogTree(decor,theme);
        TextView message=dialog.findViewById(android.R.id.message);
        if (message!=null) { message.setTypeface(font); message.setTextColor(theme.ink); message.setTextSize(15); message.setLineSpacing(0,1.18f); }
        int titleId=dialog.getContext().getResources().getIdentifier("alertTitle","id","android");
        View title=titleId==0 ? null : dialog.findViewById(titleId);
        if (title instanceof TextView) {
            TextView text=(TextView)title; text.setTypeface(nunito(dialog.getContext(),Typeface.BOLD));
            text.setTextColor(theme.ink); text.setTextSize(19); text.setLetterSpacing(.01f);
        }
        for (int which : new int[]{AlertDialog.BUTTON_POSITIVE,AlertDialog.BUTTON_NEGATIVE,AlertDialog.BUTTON_NEUTRAL}) {
            TextView button=dialog.getButton(which);
            if (button==null) continue;
            button.setAllCaps(false);
            button.setTypeface(nunito(dialog.getContext(),Typeface.BOLD));
            button.setTextColor(theme.ink);
            button.setTextSize(14);
            button.setMinHeight(theme.dp(dialog.getContext(),48));
            button.setPadding(theme.dp(dialog.getContext(),12),button.getPaddingTop(),theme.dp(dialog.getContext(),12),button.getPaddingBottom());
            theme.soft(button,theme.control,false);
            button.setTextColor(theme.ink);
            if (button.getText().length()>0) {
                int icon=dialogIconFor(button.getText().toString());
                android.graphics.drawable.Drawable mark=dialog.getContext().getDrawable(icon);
                if (mark!=null) {
                    mark=mark.mutate(); mark.setTint(theme.ink);
                    int size=theme.dp(dialog.getContext(),20);
                    mark.setBounds(0,0,size,size);
                    button.setCompoundDrawablesRelative(mark,null,null,null);
                    button.setCompoundDrawablePadding(theme.dp(dialog.getContext(),8));
                    button.setGravity(Gravity.CENTER);
                }
            }
        }
        android.widget.ListView list=dialog.getListView();
        if (list!=null) {
            float density=dialog.getContext().getResources().getDisplayMetrics().density;
            list.setBackground(new ClockSurfaceDrawable(density,theme.control,theme.dark,true,true,16f,null,true,false));
            list.setClipToPadding(false);
            list.setDivider(null); list.setDividerHeight(0);
            list.setPadding(Math.round(4*density),Math.round(4*density),Math.round(4*density),Math.round(4*density));
            list.post(() -> styleDialogList(dialog,theme));
            if (!listListeners.containsKey(list)) {
                listListeners.put(list,Boolean.TRUE);
                list.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob) -> styleDialogList(dialog,theme));
            }
        }
        View custom=dialog.findViewById(android.R.id.custom);
        if (custom!=null) {
            float density=dialog.getContext().getResources().getDisplayMetrics().density;
            custom.setBackground(new ClockSurfaceDrawable(density,theme.control,theme.dark,true,true,16f,null,true,false));
            styleDialogTree(custom,theme);
        }
    }
    private void styleDialogList(AlertDialog dialog,AppUi theme) {
        android.widget.ListView list=dialog.getListView();
        if (list==null) return;
        Typeface font=nunito(dialog.getContext(),Typeface.BOLD);
        for (int i=0;i<list.getChildCount();i++) {
            View row=list.getChildAt(i);
            if (!(row instanceof TextView)) continue;
            TextView text=(TextView)row;
            text.setTypeface(font); text.setTextColor(theme.ink); text.setTextSize(15);
            text.setMinHeight(theme.dp(dialog.getContext(),52)); text.setGravity(Gravity.CENTER_VERTICAL);
            text.setPadding(theme.dp(dialog.getContext(),14),text.getPaddingTop(),theme.dp(dialog.getContext(),14),text.getPaddingBottom());
            int icon=dialogIconFor(text.getText().toString(),false);
            android.graphics.drawable.Drawable mark=icon==0 ? null : dialog.getContext().getDrawable(icon);
            if (mark!=null) {
                mark=mark.mutate(); mark.setTint(theme.ink);
                int size=theme.dp(dialog.getContext(),22); mark.setBounds(0,0,size,size);
                text.setCompoundDrawablesRelative(mark,null,null,null);
                text.setCompoundDrawablePadding(theme.dp(dialog.getContext(),12));
            }
        }
    }
    private void styleDialogTree(View view,AppUi theme) {
        if (view instanceof TextView) {
            TextView text=(TextView)view;
            Typeface previous=text.getTypeface();
            text.setTypeface(nunito(view.getContext(),previous==null ? Typeface.NORMAL : previous.getStyle()));
        }
        if (view instanceof android.widget.EditText) {
            android.widget.EditText input=(android.widget.EditText)view;
            input.setTextColor(theme.ink); input.setHintTextColor(theme.muted);
            theme.soft(input,theme.control,true,12f);
        } else if (view instanceof android.widget.Spinner) {
            theme.inset(view,theme.control,12f);
        } else if (view instanceof android.widget.Button || view instanceof ImageButton) {
            theme.soft(view,theme.control,false);
        } else if (view instanceof android.widget.CompoundButton) {
            android.widget.CompoundButton choice=(android.widget.CompoundButton)view;
            choice.setTextColor(theme.ink);
            choice.setButtonTintList(android.content.res.ColorStateList.valueOf(theme.accent));
        } else if (view instanceof android.widget.DatePicker || view instanceof android.widget.TimePicker) {
            // The enclosing launcher card is the visible surface; do not let
            // the platform picker paint an unrelated square background.
            view.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        }
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group=(android.view.ViewGroup)view;
            for (int i=0;i<group.getChildCount();i++) styleDialogTree(group.getChildAt(i),theme);
        }
    }
    private static int dialogIconFor(String label) { return dialogIconFor(label,true); }
    private static int dialogIconFor(String label, boolean neutral) {
        String value=label.toLowerCase(java.util.Locale.ROOT);
        if (value.contains("warna")) return R.drawable.ic_dialog_color;
        // Destructive wording wins over secondary words such as "favorit".
        if (value.contains("hapus") || value.contains("cabut") || value.contains("reset") || value.contains("uninstall")) return R.drawable.ic_dialog_delete;
        if (value.contains("favorit")) return R.drawable.ic_dialog_favorite;
        if (value.contains("tampil") || value.contains("lihat") || value.contains("sembunyikan")) return R.drawable.ic_dialog_show;
        if (value.contains("pulih") || value.contains("kembali")) return R.drawable.ic_dialog_restore;
        if (value.contains("tambah") || value.contains("baru")) return R.drawable.ic_dialog_add;
        if (value.contains("edit") || value.contains("ubah") || value.contains("ganti")) return R.drawable.ic_dialog_edit;
        if (value.contains("cuaca")) return R.drawable.ic_dialog_weather;
        if (value.contains("mulai") || value.contains("putar")) return R.drawable.ic_dialog_play;
        if (value.contains("henti") || value.contains("stop")) return R.drawable.ic_dialog_stop;
        if (value.contains("minggu") || value.contains("bulan") || value.contains("hari") || value.contains("kalender")) return R.drawable.ic_dialog_calendar;
        if (value.contains("batal") || value.contains("cancel") || value.contains("tutup") || value.contains("tidak") || value.contains("nanti")) return R.drawable.ic_dialog_cancel;
        if (value.contains("setuju") || value.contains("simpan") || value.contains("aktifkan") || value.contains("izinkan") ||
                value.contains("lanjut") || value.contains("sisip") || value.contains("terapkan") ||
                value.equals("ya") || value.equals("ok") || value.equals("oke") ||
                value.equals("set") || value.equals("done") || value.equals("selesai")) return R.drawable.ic_dialog_confirm;
        if (value.contains("setelan") || value.contains("izin")) return R.drawable.ic_dialog_settings;
        if (value.contains("notif")) return R.drawable.ic_dialog_notification;
        if (value.contains("buka") || value.contains("aplikasi") || value.contains("pindah")) return R.drawable.ic_dialog_open;
        if (value.contains("super app") || value.contains("semua aplikasi")) return R.drawable.ic_dock_grid;
        return neutral ? R.drawable.ic_dialog_neutral : 0;
    }
    ImageButton icon(Activity a, int resource, String description) {
        ImageButton button = new ImageButton(a); button.setImageResource(resource); button.setColorFilter(ink);
        button.setScaleType(ImageView.ScaleType.FIT_CENTER); button.setPadding(dp(a,12),dp(a,12),dp(a,12),dp(a,12));
        soft(button,control,false); button.setContentDescription(description); button.setTooltipText(description); return button;
    }
    /** Same rounded-line arrow and 48 dp touch target as Calendar. */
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
