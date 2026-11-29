package com.gt30pro.launcher;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** Focus outline follows the resized soft plate instead of a fixed-dp corner. */
final class SoftFocusDrawable extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float stroke, density;
    SoftFocusDrawable(int color, float stroke, float density) {
        this.stroke=stroke; this.density=density;
        paint.setColor(color);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
    }
    @Override public void draw(Canvas canvas) {
        RectF r=new RectF(getBounds());
        float rx=SoftCornerGeometry.radius(r.width(),density), ry=SoftCornerGeometry.radius(r.height(),density);
        r.inset(stroke/2f,stroke/2f);
        if(r.width()>0 && r.height()>0) canvas.drawRoundRect(r,Math.max(0,rx-stroke/2f),Math.max(0,ry-stroke/2f),paint);
    }
    @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); invalidateSelf(); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
