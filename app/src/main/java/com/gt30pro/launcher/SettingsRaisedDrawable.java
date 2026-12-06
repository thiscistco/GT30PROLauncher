package com.gt30pro.launcher;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** Raised plate matching the dock settings button; shadow is drawn within the unchanged touch bounds. */
final class SettingsRaisedDrawable extends Drawable {
    private final float density;
    private final int color;
    private final boolean dark, recessed;
    private int alpha=255;
    private ColorFilter filter;
    SettingsRaisedDrawable(float density,int color,boolean dark,boolean recessed) { this.density=density;this.color=color;this.dark=dark;this.recessed=recessed; }
    @Override public void draw(Canvas canvas) {
        Rect bounds=getBounds();float width=bounds.width(),height=bounds.height();
        if(width<=0 || height<=0)return;
        float margin=Math.min(6f*density,Math.min(width,height)*.15f);
        RectF plate=new RectF(bounds.left+margin,bounds.top+margin,bounds.right-margin,bounds.bottom-margin);
        float corner=Math.min(24f*density,Math.min(plate.width(),plate.height())/2f);
        if(corner<=0)return;
        int save=alpha<255?canvas.saveLayerAlpha(new RectF(bounds),alpha):canvas.save();
        if(recessed) {
            ClockSurfaceDrawable.drawPlate(canvas,plate,corner,color,dark,true,density,false,filter,true);
            canvas.restoreToCount(save);return;
        }
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);paint.setColor(color);paint.setColorFilter(filter);
        float blur=Math.max(.5f,3.5f*density),offset=2f*density;
        paint.setShadowLayer(blur,-offset,-offset,dark?0x35FFFFFF:0xB3FFFFFF);
        canvas.drawRoundRect(plate,corner,corner,paint);
        paint.setShadowLayer(blur,offset,offset,dark?0xB3000000:0x40000000);
        canvas.drawRoundRect(plate,corner,corner,paint);
        paint.clearShadowLayer();
        int[] gradient=RefinedSurfaceStyle.neutralGradient(color,dark);
        if(gradient!=null) paint.setShader(new LinearGradient(plate.left,plate.top,plate.right,plate.bottom,gradient,null,Shader.TileMode.CLAMP));
        canvas.drawRoundRect(plate,corner,corner,paint);
        canvas.restoreToCount(save);
    }
    @Override public void setAlpha(int value) {alpha=value;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter value) {filter=value;invalidateSelf();}
    @Override public int getOpacity() {return PixelFormat.TRANSLUCENT;}
}
