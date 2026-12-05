package com.gt30pro.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;

/** Rounded-line weather icon, with the temperature on home. */
final class WeatherView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private int code = -1;
    private boolean day = true;
    private String temperature = "--°";
    private int color;
    private android.graphics.drawable.Drawable icon;
    private final boolean home;
    private boolean opensDetails;
    private float homeCssPixel;
    WeatherView(Context context, boolean home) {
        super(context);
        this.home = home;
        color = home ? 0xFFFFCD6A : Color.WHITE;
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        paint.setTypeface(AppUi.nunito(context));
        paint.setFontVariationSettings("'wght' 700");
        setClickable(true);
        setFocusable(true);
        setWeather(-1, true, null, "Ketuk untuk mengaktifkan cuaca");
    }
    void setLightGlass(boolean light) {
        if (home) { color = 0xFFFFCD6A; invalidate(); }
    }
    void setIconColor(int value) { if (!home) { color=value; updateIcon(); invalidate(); } }
    private void updateIcon() {
        icon=getContext().getDrawable(WeatherIcons.drawableFor(code,day));
        if (icon!=null) { icon=icon.mutate(); icon.setTint(color); }
    }
    void setOpensDetails(boolean value) { opensDetails = value; }
    // Use the root's physical CSS-pixel scale so the temperature offset matches preview.
    void setHomeCssPixel(float value) {
        if (!home || homeCssPixel == value) return;
        homeCssPixel = value;
        invalidate();
    }
    void setWeather(int weatherCode, boolean isDay, Integer temp, String status) {
        code = weatherCode; day = isDay;
        temperature = temp == null ? "--°" : temp + "°";
        updateIcon();
        setContentDescription("Cuaca: " + WeatherIcons.description(code, day) + ", "
                + (temp == null ? "suhu belum tersedia" : temp + " derajat Celsius") + ". "
                + (opensDetails ? "Ketuk untuk membuka Cuaca" : status));
        invalidate();
    }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float s = home ? Math.min(getWidth() / 20f, getHeight() / 25f)
                : Math.min(Math.max(0,Math.min(getWidth()-getPaddingLeft()-getPaddingRight(),
                        getHeight()-getPaddingTop()-getPaddingBottom())), 50f * getResources().getDisplayMetrics().density) / 13f;
        float x0 = home ? (getWidth() - 13f*s) / 2f : getPaddingLeft() + (getWidth()-getPaddingLeft()-getPaddingRight()-13f*s)/2f;
        float y0 = home ? (getHeight() - 22f*s) / 2f : getPaddingTop() + (getHeight()-getPaddingTop()-getPaddingBottom()-13f*s)/2f;
        paint.setColor(color); paint.setStyle(Paint.Style.FILL);
        paint.setShadowLayer(.65f*s, 0, 0, !home || color == Color.WHITE ? 0 : 0x99FF6919);
        float iconScale=home ? .85f : 1f;
        float side=13f*s;
        if (icon!=null) {
            icon.setTint(color);
            int left=Math.round(x0+(side-side*iconScale)/2f), top=Math.round(y0+(side-side*iconScale)/2f);
            icon.setBounds(left,top,left+Math.round(side*iconScale),top+Math.round(side*iconScale));
            icon.draw(canvas);
        }
        if (home) {
            paint.setTextSize(5.5f*s);
            paint.setTextAlign(Paint.Align.CENTER);
            // The view is scaled to 90%; retain a three-final-CSS-pixel offset in both axes.
            float tempShift=3f / .9f * homeCssPixel;
            canvas.drawText(temperature, getWidth()/2f + tempShift, y0+20.8f*s - (5f + 4f / .9f)*homeCssPixel + tempShift, paint);
        }
        paint.clearShadowLayer();
    }
}
