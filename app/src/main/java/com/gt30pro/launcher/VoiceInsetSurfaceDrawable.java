package com.gt30pro.launcher;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** Recessed transcript plate. The enclosing variant has rounded corners on
 * all sides; an open-edge variant can continue underneath an adjoining view. */
final class VoiceInsetSurfaceDrawable extends Drawable {
    private final float density, radius;
    private final int color;
    private final boolean dark, textOnRight,closed;
    private int alpha=255;
    private ColorFilter filter;
    VoiceInsetSurfaceDrawable(float density,int color,boolean dark,boolean textOnRight,float radius) {
        this(density,color,dark,textOnRight,radius,false);
    }
    VoiceInsetSurfaceDrawable(float density,int color,boolean dark,boolean textOnRight,float radius,boolean closed) {
        this.density=density;this.color=color;this.dark=dark;this.textOnRight=textOnRight;this.radius=radius;this.closed=closed;
    }
    @Override public void draw(Canvas canvas) {
        RectF bounds=new RectF(getBounds());
        if(bounds.width()<=0 || bounds.height()<=0)return;
        float blur=Math.max(1f,8f*density), offset=5f*density;
        float r=Math.min(radius,Math.min(bounds.width(),bounds.height())/2f);
        // For an open edge, extend well beyond the adjoining view to avoid a
        // vertical seam. The enclosing variant retains all four edges.
        RectF shapeBounds=new RectF(bounds);
        float extension=r+blur*5;
        if(!closed) {if(textOnRight)shapeBounds.left-=extension;else shapeBounds.right+=extension;}
        float left=closed?r:(textOnRight?0:r),right=closed?r:(textOnRight?r:0);
        float[] corners={left,left,right,right,right,right,left,left};
        Path shape=new Path();shape.addRoundRect(shapeBounds,corners,Path.Direction.CW);
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);paint.setColorFilter(filter);
        int layer=alpha<255?canvas.saveLayerAlpha(bounds,alpha):canvas.save();
        canvas.clipRect(bounds);
        paint.setColor(color);canvas.drawPath(shape,paint);
        Path hole=new Path();hole.setFillType(Path.FillType.EVEN_ODD);
        float extra=blur*5+offset;
        hole.addRect(shapeBounds.left-extra,shapeBounds.top-extra,shapeBounds.right+extra,shapeBounds.bottom+extra,Path.Direction.CW);
        hole.addRoundRect(shapeBounds,corners,Path.Direction.CW);
        int clip=canvas.save();canvas.clipPath(shape);
        paint.setColor(dark?Color.BLACK:0xFF8A8C90);
        paint.setShadowLayer(blur,offset,offset,RefinedSurfaceStyle.insetShadow(dark));canvas.drawPath(hole,paint);
        paint.setColor(dark?0xFF4F4F4F:Color.WHITE);
        paint.setShadowLayer(blur,-offset,-offset,RefinedSurfaceStyle.insetLight(dark));canvas.drawPath(hole,paint);
        paint.clearShadowLayer();canvas.restoreToCount(clip);canvas.restoreToCount(layer);
    }
    @Override public void setAlpha(int alpha) {this.alpha=alpha;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter filter) {this.filter=filter;invalidateSelf();}
    @Override public int getOpacity() {return PixelFormat.TRANSLUCENT;}
}
