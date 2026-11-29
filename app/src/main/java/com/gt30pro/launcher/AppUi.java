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
    final int canvas, card, ink, muted, control, border, selected, selectedText, event, accent, red;
    final String choice;
    AppUi(Context context) {
        choice = context.getSharedPreferences("calendar_appearance", Context.MODE_PRIVATE).getString("theme", "system");
        dark = "dark".equals(choice) || (!"light".equals(choice) &&
                (context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES);
        canvas = dark ? 0xFF000000 : 0xFFF4F1E8;
        card = dark ? 0xFF10100E : 0xFFFFFCF5;
        ink = dark ? 0xFFF7F3E8 : 0xFF28231F;
        muted = dark ? 0xFFC6BEB0 : 0xFF5F564D;
        control = dark ? 0xFF1E1B16 : 0xFFE9E2D4;
        border = dark ? 0xFF665342 : 0xFFC8BBAB;
        selected = dark ? 0xFFFFB000 : 0xFF9F3D12;
        selectedText = dark ? 0xFF1C1200 : Color.WHITE;
        event = dark ? 0xFF181510 : 0xFFF1EADC;
        accent = dark ? 0xFFFFB000 : 0xFF9F3D12;
        red = dark ? 0xFFFF625A : 0xFFA92A1D;
    }
    int dp(Context c, int n) { return Math.round(n*c.getResources().getDisplayMetrics().density); }
    GradientDrawable surface(Context c, int color) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(c,12)); d.setStroke(dp(c,1),border); return d;
    }
    /** Frosted-looking translucent placeholder; no screen capture or platform blur. */
    GradientDrawable iconGlass(Context c, boolean selected) {
        int top=dark ? (selected ? 0xCC7A4F16 : 0x8867523B) : (selected ? 0xDDE8BE89 : 0xAAFFFAEC);
        int bottom=dark ? (selected ? 0xCC3A260F : 0x88332A20) : (selected ? 0xDDCDAA84 : 0xAAD9CFBD);
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{top,bottom});
        d.setCornerRadius(dp(c,12)); d.setStroke(dp(c,1),dark ? 0xAADB9C48 : 0xAAA68C71); return d;
    }
    void window(Activity activity) {
        activity.getWindow().setStatusBarColor(canvas); activity.getWindow().setNavigationBarColor(canvas);
        activity.getWindow().getDecorView().setSystemUiVisibility(dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
    }
    AlertDialog.Builder dialog(Activity a) {
        return new AlertDialog.Builder(a, dark ? android.R.style.Theme_Material_Dialog_Alert : android.R.style.Theme_Material_Light_Dialog_Alert) {
            @Override public AlertDialog show() {
                AlertDialog dialog = create();
                dialog.setOnShowListener(ignored -> {
                    Typeface font=Typeface.createFromAsset(a.getAssets(), "fonts/Doto.ttf");
                    TextView message=dialog.findViewById(android.R.id.message); if (message != null) message.setTypeface(font);
                    int titleId=a.getResources().getIdentifier("alertTitle","id","android");
                    View title=titleId == 0 ? null : dialog.findViewById(titleId); if (title instanceof TextView) ((TextView)title).setTypeface(font);
                    for (int which : new int[]{AlertDialog.BUTTON_POSITIVE,AlertDialog.BUTTON_NEGATIVE,AlertDialog.BUTTON_NEUTRAL}) {
                        TextView button=dialog.getButton(which); if (button != null) button.setTypeface(font);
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
    private ImageButton icon(Activity a, int resource, String description) {
        ImageButton button = new ImageButton(a); button.setImageResource(resource); button.setColorFilter(ink);
        button.setScaleType(ImageView.ScaleType.FIT_CENTER); button.setPadding(dp(a,12),dp(a,12),dp(a,12),dp(a,12));
        button.setBackgroundColor(Color.TRANSPARENT); button.setContentDescription(description); button.setTooltipText(description); return button;
    }
    /** Same dot-matrix arrow and 48 dp touch target as Calendar. */
    ImageButton backButton(Activity a) {
        ImageButton back = icon(a,R.drawable.ic_calendar_back,"Kembali");
        back.setOnClickListener(v -> a.finish()); return back;
    }
    LinearLayout header(Activity a, Typeface font, String title) {
        LinearLayout row = new LinearLayout(a); row.setGravity(Gravity.CENTER_VERTICAL);
        ImageButton back=backButton(a);
        row.addView(back,new LinearLayout.LayoutParams(dp(a,48),dp(a,48)));
        TextView label=new TextView(a); label.setText(title); label.setTextSize(20); label.setTextColor(ink);
        label.setTypeface(font); label.setFontVariationSettings("'wght' 800"); label.setSingleLine(true); label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        row.addView(label,new LinearLayout.LayoutParams(0,-2,1));
        return row;
    }
}
