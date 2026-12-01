package com.gt30pro.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;

/** Doto dot-grid weather: temperature on home, icon only in Super App. */
final class WeatherView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private int code = -1;
    private boolean day = true;
    private String temperature = "--°";
    private int color;
    private final boolean home;
    private boolean opensDetails;
    private float homeCssPixel;
    WeatherView(Context context, boolean home) {
        super(context);
        this.home = home;
        color = home ? 0xFFFFCD6A : Color.WHITE;
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        paint.setTypeface(Typeface.createFromAsset(context.getAssets(), "fonts/Doto.ttf"));
        paint.setFontVariationSettings("'wght' 700");
        setClickable(true);
        setFocusable(true);
        setWeather(-1, true, null, "Ketuk untuk mengaktifkan cuaca");
    }
    void setLightGlass(boolean light) {
        if (home) { color = 0xFFFFCD6A; invalidate(); }
    }
    void setIconColor(int value) { if (!home) { color=value; invalidate(); } }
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
        String[] rows = WeatherIcons.forCode(code, day);
        canvas.save();
        // Only the home icon is 15% smaller; keep its center and the temperature unchanged.
        if (home) canvas.scale(.85f, .85f, x0+6.5f*s, y0+6.5f*s);
        else {
            int minX=13,minY=13,maxX=-1,maxY=-1;
            for(int y=0;y<13;y++) for(int x=0;x<13;x++) if(rows[y].charAt(x)=='#') { minX=Math.min(minX,x);maxX=Math.max(maxX,x);minY=Math.min(minY,y);maxY=Math.max(maxY,y); }
            if(maxX>=0) {
                float width=maxX-minX+.72f,height=maxY-minY+.72f,scale=12.72f/Math.max(width,height);
                float cx=x0+(minX+maxX+1)*.5f*s, cy=y0+(minY+maxY+1)*.5f*s;
                canvas.translate(x0+6.5f*s-cx,y0+6.5f*s-cy);canvas.scale(scale,scale,cx,cy);
            }
        }
        for (int y = 0; y < 13; y++) for (int x = 0; x < 13; x++) {
            if (rows[y].charAt(x) == '#') canvas.drawCircle(x0+(x+.5f)*s, y0+(y+.5f)*s, .36f*s, paint);
        }
        canvas.restore();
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
