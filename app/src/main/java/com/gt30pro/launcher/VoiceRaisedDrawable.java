package com.gt30pro.launcher;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** Raised circular plate with visible shadows inside the button's own bounds.
 * This also works inside software-rendered panels and overlay windows, where
 * drawing a shadow outside a child view is clipped by Android. */
final class VoiceRaisedDrawable extends Drawable {
    private final float density;
    private final int color;
    private final boolean dark;
    private int alpha=255;
    private ColorFilter filter;
    VoiceRaisedDrawable(float density,int color,boolean dark) {this.density=density;this.color=color;this.dark=dark;}
    @Override public void draw(Canvas canvas) {
        Rect bounds=getBounds();float width=bounds.width(),height=bounds.height();
        if(width<=0 || height<=0)return;
        float margin=Math.min(7f*density,Math.min(width,height)*.18f);
        float radius=Math.max(0,Math.min(width,height)/2f-margin);
        if(radius<=0)return;
        float cx=bounds.left+width/2f,cy=bounds.top+height/2f;
        int save=alpha<255?canvas.saveLayerAlpha(new RectF(bounds),alpha):canvas.save();
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(color);p.setColorFilter(filter);
        float blur=Math.max(.5f,4f*density),offset=2.5f*density;
        p.setShadowLayer(blur,-offset,-offset,dark?0xAAFFFFFF:0xFFFFFFFF);
        canvas.drawCircle(cx,cy,radius,p);
        p.setShadowLayer(blur,offset,offset,dark?0xF0000000:0xB0000000);
        canvas.drawCircle(cx,cy,radius,p);
        p.clearShadowLayer();canvas.drawCircle(cx,cy,radius,p);
        canvas.restoreToCount(save);
    }
    @Override public void setAlpha(int value) {alpha=value;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter value) {filter=value;invalidateSelf();}
    @Override public int getOpacity() {return PixelFormat.TRANSLUCENT;}
}
