package com.gt30pro.launcher;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** Decorative recessed OFF-style track with a centered raised voice plate.
 * It does not represent a toggle state or change the control's touch bounds. */
final class VoiceToggleDrawable extends Drawable {
    private final float density;
    private final int color;
    private final boolean dark,pressed;
    private int alpha=255;
    private ColorFilter filter;
    VoiceToggleDrawable(float density,int color,boolean dark,boolean pressed) {
        this.density=density;this.color=color;this.dark=dark;this.pressed=pressed;
    }
    private int blend(int a,int b,float t) {
        return Color.rgb(Math.round(Color.red(a)*(1-t)+Color.red(b)*t),Math.round(Color.green(a)*(1-t)+Color.green(b)*t),Math.round(Color.blue(a)*(1-t)+Color.blue(b)*t));
    }
    @Override public void draw(Canvas canvas) {
        RectF bounds=new RectF(getBounds());float w=bounds.width(),h=bounds.height(),side=Math.min(w,h);
        if(side<=0)return;
        float cx=bounds.centerX(),cy=bounds.centerY();
        RectF track=new RectF(cx-side*.48f,cy-side*.44f,cx+side*.48f,cy+side*.44f);
        float radius=track.height()/2f;
        int save=alpha<255?canvas.saveLayerAlpha(bounds,alpha):canvas.save();
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColorFilter(filter);
        p.setShader(new LinearGradient(0,track.top,0,track.bottom,blend(color,Color.BLACK,dark?.30f:.14f),blend(color,Color.WHITE,dark?.04f:.05f),Shader.TileMode.CLAMP));
        canvas.drawRoundRect(track,radius,radius,p);p.setShader(null);
        Path shape=new Path();shape.addRoundRect(track,radius,radius,Path.Direction.CW);
        int c=canvas.save();canvas.clipPath(shape);
        Path hole=new Path();hole.setFillType(Path.FillType.EVEN_ODD);
        float blur=Math.max(.5f,3*density),offset=1.6f*density;
        RectF outside=new RectF(track);outside.inset(-blur*6,-blur*6);
        hole.addRect(outside,Path.Direction.CW);hole.addRoundRect(track,radius,radius,Path.Direction.CW);
        p.setColor(dark?0xFF000000:0xFF777C84);p.setShadowLayer(blur,offset,offset,dark?0xDD000000:0x95000000);canvas.drawPath(hole,p);
        p.setColor(Color.WHITE);p.setShadowLayer(blur,-offset,-offset,dark?0x55FFFFFF:0xBBFFFFFF);canvas.drawPath(hole,p);p.clearShadowLayer();canvas.restoreToCount(c);
        float knob=Math.max(0,side/2f-Math.min(7f*density,side*.18f));
        p.setColor(color);p.setShadowLayer(Math.max(.5f,3*density),-offset,-offset,dark?0x66FFFFFF:0xDDFFFFFF);canvas.drawCircle(cx,cy,knob,p);
        p.setShadowLayer(Math.max(.5f,3*density),offset,offset,dark?0xDD000000:0x88000000);canvas.drawCircle(cx,cy,knob,p);p.clearShadowLayer();
        p.setShader(new LinearGradient(0,cy-knob,0,cy+knob,blend(color,Color.WHITE,dark?.06f:.13f),blend(color,Color.BLACK,pressed?.12f:.04f),Shader.TileMode.CLAMP));
        canvas.drawCircle(cx,cy,knob,p);p.setShader(null);canvas.restoreToCount(save);
    }
    @Override public void setAlpha(int value){alpha=value;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter value){filter=value;invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
