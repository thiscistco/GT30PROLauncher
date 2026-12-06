package com.gt30pro.launcher;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/**
 * Raised squircle used by App Drawer and Super App module icon buttons.
 *
 * The shadow recipe matches the dock settings button: a soft upper-left glow
 * and a soft lower-right shade. The light stays at the upper-left in both
 * themes; reversing the two shadows would make the same surface read as
 * recessed. On hardware canvases the approved 12.5 mm physical bounds remain
 * the visible plate and shadows extend into the grid gap. The software
 * fallback reserves an inset so older renderers do not clip them.
 */
final class AppIconPlateDrawable extends Drawable {
    private static final float BLUR_DP=10f, LIGHT_OFFSET_DP=5f, SHADOW_OFFSET_X_DP=5f, SHADOW_OFFSET_Y_DP=6f, RECESSED_OFFSET_DP=2.5f, FALLBACK_INSET_DP=6f;
    private final float density;
    private final int color;
    private final boolean dark,recessed;
    private int alpha=255;
    private ColorFilter filter;

    AppIconPlateDrawable(float density,int color,boolean dark,boolean recessed) {
        this.density=density;this.color=color;this.dark=dark;this.recessed=recessed;
    }

    /** Match the dock settings button: soft upper-left glow, soft lower-right shade. */
    static int raisedLight(boolean dark) { return dark?0x35FFFFFF:0xB3FFFFFF; }
    static int raisedShadow(boolean dark) { return dark?0xB3000000:0x40000000; }

    @Override public void draw(Canvas canvas) {
        Rect bounds=getBounds();
        float width=bounds.width(),height=bounds.height();
        if(width<=0 || height<=0) return;
        float shortest=Math.min(width,height);
        boolean hardware=canvas.isHardwareAccelerated();
        boolean overflow=!recessed && hardware;
        float inset=hardware||recessed?0f:Math.min(FALLBACK_INSET_DP*density,shortest*.15f);
        RectF plate=new RectF(bounds);plate.inset(inset,inset);
        float rx=SoftCornerGeometry.radius(plate.width(),density);
        float ry=SoftCornerGeometry.radius(plate.height(),density);
        int save=alpha<255?canvas.saveLayerAlpha(new RectF(bounds),alpha):canvas.save();
        if(recessed) drawRecessed(canvas,plate,rx,ry);
        else drawRaised(canvas,plate,rx,ry,overflow);
        canvas.restoreToCount(save);
    }

    private void drawRaised(Canvas canvas,RectF plate,float rx,float ry,boolean overflow) {
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);paint.setColor(color);paint.setColorFilter(filter);
        // Match the preview --raised shadow exactly: -5/-5 light, +5/+6 shade, 10 blur.
        float blur=BLUR_DP*density,lightOffset=LIGHT_OFFSET_DP*density,shadowOffsetX=SHADOW_OFFSET_X_DP*density,shadowOffsetY=SHADOW_OFFSET_Y_DP*density;
        if(!overflow) {
            // Keep the complete two-sigma falloff inside the software bitmap.
            float available=Math.min(plate.width(),plate.height())*.15f;
            blur=Math.min(blur,Math.max(.5f,available*.6f));
            lightOffset=Math.min(lightOffset,Math.max(.5f,available*.35f));
            shadowOffsetX=Math.min(shadowOffsetX,Math.max(.5f,available*.35f));
            shadowOffsetY=Math.min(shadowOffsetY,Math.max(.5f,available*.35f));
        }
        paint.setShadowLayer(blur,-lightOffset,-lightOffset,raisedLight(dark));
        canvas.drawRoundRect(plate,rx,ry,paint);
        paint.setShadowLayer(blur,shadowOffsetX,shadowOffsetY,raisedShadow(dark));
        canvas.drawRoundRect(plate,rx,ry,paint);
        paint.clearShadowLayer();
        int[] gradient=RefinedSurfaceStyle.neutralGradient(color,dark);
        if(gradient!=null) {
            float half=(plate.width()+plate.height())/4f;
            paint.setShader(new LinearGradient(plate.centerX()-half,plate.centerY()-half,
                    plate.centerX()+half,plate.centerY()+half,gradient,null,Shader.TileMode.CLAMP));
        }
        canvas.drawRoundRect(plate,rx,ry,paint);
    }

    private void drawRecessed(Canvas canvas,RectF plate,float rx,float ry) {
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);paint.setColorFilter(filter);
        paint.setColor(color);canvas.drawRoundRect(plate,rx,ry,paint);
        Path clip=new Path();clip.addRoundRect(plate,rx,ry,Path.Direction.CW);
        int save=canvas.save();canvas.clipPath(clip);
        float blur=Math.max(1f,BLUR_DP*density),offset=RECESSED_OFFSET_DP*density;
        Path hole=new Path();hole.setFillType(Path.FillType.EVEN_ODD);
        float extra=blur*4f+offset;
        hole.addRect(plate.left-extra,plate.top-extra,plate.right+extra,plate.bottom+extra,Path.Direction.CW);
        hole.addRoundRect(plate,rx,ry,Path.Direction.CW);
        paint.setColor(dark?Color.BLACK:0xFF8A8C90);
        paint.setShadowLayer(blur,offset,offset,RefinedSurfaceStyle.insetShadow(dark));
        canvas.drawPath(hole,paint);
        paint.setColor(dark?0xFF4F4F4F:Color.WHITE);
        paint.setShadowLayer(blur,-offset,-offset,RefinedSurfaceStyle.insetLight(dark));
        canvas.drawPath(hole,paint);
        paint.clearShadowLayer();canvas.restoreToCount(save);
    }

    @Override public void setAlpha(int value) { alpha=value;invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter value) { filter=value;invalidateSelf(); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}