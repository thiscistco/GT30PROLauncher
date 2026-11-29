package com.gt30pro.launcher;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** Opaque soft UI: two opposing shadows and an optional recessed surface. */
final class ClockSurfaceDrawable extends Drawable {
    private final float density;
    private final int color;
    private final boolean dark, recessed, outline;
    private int alpha=255;
    private ColorFilter filter;
    ClockSurfaceDrawable(float density,int color,boolean dark,boolean recessed,boolean outline) {
        this.density=density; this.color=color; this.dark=dark; this.recessed=recessed; this.outline=outline;
    }
    @Override public void draw(Canvas canvas) {
        RectF area=new RectF(getBounds());
        int save=alpha<255 ? canvas.saveLayerAlpha(area,alpha) : canvas.save();
        float inset=Math.min(4*density,Math.min(area.width(),area.height())/8f);
        area.inset(inset,inset);
        drawPlate(canvas,area,Math.min(12*density,Math.min(area.width(),area.height())/2f),color,dark,recessed,density,outline,filter);
        canvas.restoreToCount(save);
    }
    static void drawPlate(Canvas canvas,RectF area,float radius,int color,boolean dark,boolean recessed,float density,boolean outline,ColorFilter filter) {
        if(area.width()<=0 || area.height()<=0) return;
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); p.setColorFilter(filter);
        float blur=Math.max(1f,3f*density), offset=1.6f*density;
        int light=dark ? 0x664f4f4f : 0xCCFFFFFF;
        int shadow=dark ? 0xCC000000 : 0x805E6064;
        if (!recessed) {
            p.setColor(color); p.setShadowLayer(blur,-offset,-offset,light); canvas.drawRoundRect(area,radius,radius,p);
            p.setShadowLayer(blur,offset,offset,shadow); canvas.drawRoundRect(area,radius,radius,p);
            p.clearShadowLayer(); canvas.drawRoundRect(area,radius,radius,p);
        } else {
            p.setColor(color); canvas.drawRoundRect(area,radius,radius,p);
            Path hole=new Path(); hole.setFillType(Path.FillType.EVEN_ODD);
            float extra=blur*5; hole.addRect(area.left-extra,area.top-extra,area.right+extra,area.bottom+extra,Path.Direction.CW);
            hole.addRoundRect(area,radius,radius,Path.Direction.CW);
            Path clip=new Path(); clip.addRoundRect(area,radius,radius,Path.Direction.CW);
            int save=canvas.save(); canvas.clipPath(clip);
            p.setColor(dark ? Color.BLACK : 0xFF8A8C90); p.setShadowLayer(blur,offset,offset,shadow); canvas.drawPath(hole,p);
            p.setColor(dark ? 0xFF4F4F4F : Color.WHITE); p.setShadowLayer(blur,-offset,-offset,light); canvas.drawPath(hole,p);
            p.clearShadowLayer(); canvas.restoreToCount(save);
        }
        if(outline) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f,density)); p.setColor(dark ? Color.WHITE : 0xFFB8B8B8);
            canvas.drawRoundRect(area,radius,radius,p);
        }
    }
    /** Raised annulus: the center is an actual opening onto the HUD frame. */
    static void drawRing(Canvas canvas,float cx,float cy,float outer,float inner,int color,boolean dark,float density) {
        if(outer<=0 || inner<=0 || inner>=outer) return;
        Path ring=new Path(); ring.setFillType(Path.FillType.EVEN_ODD);
        ring.addCircle(cx,cy,outer,Path.Direction.CW); ring.addCircle(cx,cy,inner,Path.Direction.CW);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); p.setColor(color);
        float blur=Math.max(1f,3f*density), offset=1.6f*density;
        p.setShadowLayer(blur,-offset,-offset,dark ? 0x664f4f4f : 0xCCFFFFFF); canvas.drawPath(ring,p);
        p.setShadowLayer(blur,offset,offset,dark ? 0xCC000000 : 0x805E6064); canvas.drawPath(ring,p);
        p.clearShadowLayer(); canvas.drawPath(ring,p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f,density)); p.setColor(dark ? Color.WHITE : 0xFFB8B8B8);
        canvas.drawCircle(cx,cy,outer,p); canvas.drawCircle(cx,cy,inner,p);
    }
    @Override public void setAlpha(int value) { alpha=value; invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter value) { filter=value; invalidateSelf(); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
