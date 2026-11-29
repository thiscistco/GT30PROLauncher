package com.gt30pro.launcher;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;

/** Emboss icon dots without adding a rectangular background to time controls. */
final class ClockIconDrawable extends Drawable {
    private final Drawable light, shadow, ink;
    private final float offset;
    ClockIconDrawable(Drawable source, boolean dark, int color, float density) {
        Drawable.ConstantState state=source.getConstantState();
        light=state.newDrawable().mutate(); shadow=state.newDrawable().mutate(); ink=state.newDrawable().mutate();
        light.setTint(dark ? 0xFF666666 : 0xFFFFFFFF); shadow.setTint(dark ? 0xFF000000 : 0xFFB1A695); ink.setTint(color);
        offset=Math.max(1f,density);
    }
    @Override protected void onBoundsChange(android.graphics.Rect bounds) { light.setBounds(bounds); shadow.setBounds(bounds); ink.setBounds(bounds); }
    @Override public void draw(Canvas canvas) {
        int save=canvas.save(); canvas.translate(offset,offset); shadow.draw(canvas); canvas.restoreToCount(save);
        save=canvas.save(); canvas.translate(-offset,-offset); light.draw(canvas); canvas.restoreToCount(save);
        ink.draw(canvas);
    }
    @Override public void setAlpha(int value) { light.setAlpha(value); shadow.setAlpha(value); ink.setAlpha(value); invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter value) { ink.setColorFilter(value); invalidateSelf(); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    @Override public int getIntrinsicWidth() { return ink.getIntrinsicWidth(); }
    @Override public int getIntrinsicHeight() { return ink.getIntrinsicHeight(); }
}
