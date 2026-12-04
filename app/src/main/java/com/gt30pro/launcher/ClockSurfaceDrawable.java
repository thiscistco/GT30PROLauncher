package com.gt30pro.launcher;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** Opaque soft UI: two opposing shadows and an optional recessed surface. */
final class ClockSurfaceDrawable extends Drawable {
    private final float density;
    private final int color;
    private final float cornerDp;
    private final int[] gradient;
    private final boolean dark, recessed, outline, refined, raisedGradient;
    private int alpha=255;
    private ColorFilter filter;
    ClockSurfaceDrawable(float density,int color,boolean dark,boolean recessed,boolean outline) {
        this(density,color,dark,recessed,outline,12f);
    }
    ClockSurfaceDrawable(float density,int color,boolean dark,boolean recessed,boolean outline,float cornerDp) {
        this(density,color,dark,recessed,outline,cornerDp,null);
    }
    ClockSurfaceDrawable(float density,int color,boolean dark,boolean recessed,boolean outline,float cornerDp,int[] gradient) {
        this(density,color,dark,recessed,outline,cornerDp,gradient,false);
    }
    ClockSurfaceDrawable(float density,int color,boolean dark,boolean recessed,boolean outline,float cornerDp,int[] gradient,boolean refined) {
        this(density,color,dark,recessed,outline,cornerDp,gradient,refined,true);
    }
    ClockSurfaceDrawable(float density,int color,boolean dark,boolean recessed,boolean outline,float cornerDp,int[] gradient,boolean refined,boolean raisedGradient) {
        this.density=density; this.color=color; this.dark=dark; this.recessed=recessed; this.outline=outline; this.cornerDp=cornerDp; this.gradient=gradient; this.refined=refined; this.raisedGradient=raisedGradient;
    }
    @Override public void draw(Canvas canvas) {
        RectF area=new RectF(getBounds());
        int save=alpha<255 ? canvas.saveLayerAlpha(area,alpha) : canvas.save();
        float inset=ClockShadowGeometry.inset(density,area.width(),area.height());
        area.inset(inset,inset);
        // Default soft plates scale with both dimensions. Explicit non-default
        // radii (e.g. the circular voice button) retain their intended shape.
        float rx=cornerDp==12f ? SoftCornerGeometry.radius(area.width(),density) : Math.min(cornerDp*density,area.width()/2f);
        float ry=cornerDp==12f ? SoftCornerGeometry.radius(area.height(),density) : Math.min(cornerDp*density,area.height()/2f);
        drawPlate(canvas,area,rx,ry,color,dark,recessed,density,outline,filter,gradient,inset,refined,raisedGradient);
        canvas.restoreToCount(save);
    }
    static void drawPlate(Canvas canvas,RectF area,float radius,int color,boolean dark,boolean recessed,float density,boolean outline,ColorFilter filter) {
        drawPlate(canvas,area,radius,radius,color,dark,recessed,density,outline,filter,null,-1,false,false);
    }
    static void drawProportionalPlate(Canvas canvas,RectF area,int color,boolean dark,boolean recessed,float density,boolean outline,ColorFilter filter) {
        drawPlate(canvas,area,SoftCornerGeometry.radius(area.width(),density),SoftCornerGeometry.radius(area.height(),density),color,dark,recessed,density,outline,filter,null,-1,false,false);
    }
    static void drawPlate(Canvas canvas,RectF area,float radius,int color,boolean dark,boolean recessed,float density,boolean outline,ColorFilter filter,boolean refined) {
        drawPlate(canvas,area,radius,radius,color,dark,recessed,density,outline,filter,null,-1,refined,false);
    }
    static void drawProportionalPlate(Canvas canvas,RectF area,int color,boolean dark,boolean recessed,float density,boolean outline,ColorFilter filter,boolean refined) {
        drawPlate(canvas,area,SoftCornerGeometry.radius(area.width(),density),SoftCornerGeometry.radius(area.height(),density),color,dark,recessed,density,outline,filter,null,-1,refined,false);
    }
    private static void drawPlate(Canvas canvas,RectF area,float radiusX,float radiusY,int color,boolean dark,boolean recessed,float density,boolean outline,ColorFilter filter,int[] gradient,float shadowInset,boolean refined,boolean raisedGradient) {
        if(area.width()<=0 || area.height()<=0) return;
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); p.setColorFilter(filter);
        // A subtle same-hue gradient gives a raised plate depth without a second layer.
        int[] fill=gradient;
        if(fill==null && !recessed && shadowInset>=0 && raisedGradient) {
            if(refined) fill=RefinedSurfaceStyle.neutralGradient(color,dark);
            else fill=new int[]{mix(color,Color.WHITE,dark?.07f:.32f),mix(color,Color.BLACK,dark?.20f:.055f)};
        }
        if(fill!=null && !(refined && recessed)) {
            // CSS 135 degrees follows a fixed diagonal even for wide controls.
            float half=(area.width()+area.height())/4f;
            float x0=refined ? area.centerX()-half : area.left, y0=refined ? area.centerY()-half : area.top;
            float x1=refined ? area.centerX()+half : area.right, y1=refined ? area.centerY()+half : area.bottom;
            p.setShader(new LinearGradient(x0,y0,x1,y1,fill,null,Shader.TileMode.CLAMP));
        }
        float blur=!recessed && shadowInset>=0 ? (refined ? ClockShadowGeometry.refinedBlur(shadowInset) : ClockShadowGeometry.raisedBlur(shadowInset)) : Math.max(1f,(refined?3.5f:3f)*density);
        float offset=!recessed && shadowInset>=0 ? (refined ? ClockShadowGeometry.refinedOffset(shadowInset) : ClockShadowGeometry.raisedOffset(shadowInset)) : (refined?2.2f:1.6f)*density;
        int light=dark ? (!recessed && shadowInset>=0 ? 0x885F5F5F : 0x664F4F4F) : (!recessed && shadowInset>=0 ? 0xE6FFFFFF : 0xCCFFFFFF);
        int shadow=dark ? 0xCC000000 : (!recessed && shadowInset>=0 ? 0xAA5E6064 : 0x805E6064);
        if(refined) {
            light=recessed ? RefinedSurfaceStyle.insetLight(dark) : RefinedSurfaceStyle.raisedLight(dark);
            shadow=recessed ? RefinedSurfaceStyle.insetShadow(dark) : RefinedSurfaceStyle.raisedShadow(dark);
            if(recessed) { blur=Math.max(1f,8f*density); offset=5f*density; }
        }
        // On API 28+ a hardware canvas can draw shadows outside the view. Keep
        // the bounded software fallback for Android 8/9 or software canvases.
        boolean overflow=refined && !recessed && shadowInset>=0 && canvas.isHardwareAccelerated();
        if(overflow) { blur=(dark ? 7f : 5.5f)*density; offset=(10f/3f)*density; }
        float offsetY=overflow ? 5f*density : refined && !recessed && shadowInset>=0 ? ClockShadowGeometry.refinedVerticalOffset(shadowInset) : offset;
        if (!recessed) {
            p.setColor(color); p.setShadowLayer(blur,-offset,-offset,light); canvas.drawRoundRect(area,radiusX,radiusY,p);
            p.setShadowLayer(blur,offset,offsetY,shadow); canvas.drawRoundRect(area,radiusX,radiusY,p);
            p.clearShadowLayer(); canvas.drawRoundRect(area,radiusX,radiusY,p);
        } else {
            p.setColor(color); canvas.drawRoundRect(area,radiusX,radiusY,p); p.setShader(null);
            Path hole=new Path(); hole.setFillType(Path.FillType.EVEN_ODD);
            float extra=blur*5; hole.addRect(area.left-extra,area.top-extra,area.right+extra,area.bottom+extra,Path.Direction.CW);
            hole.addRoundRect(area,radiusX,radiusY,Path.Direction.CW);
            Path clip=new Path(); clip.addRoundRect(area,radiusX,radiusY,Path.Direction.CW);
            int save=canvas.save(); canvas.clipPath(clip);
            p.setColor(dark ? Color.BLACK : 0xFF8A8C90); p.setShadowLayer(blur,offset,offset,shadow); canvas.drawPath(hole,p);
            p.setColor(dark ? 0xFF4F4F4F : Color.WHITE); p.setShadowLayer(blur,-offset,-offset,light); canvas.drawPath(hole,p);
            p.clearShadowLayer();
            canvas.restoreToCount(save);
        }
        if(outline) {
            p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f,density)); p.setColor(refined ? (dark ? 0xFF535B66 : 0xFFC3C7CC) : (dark ? Color.WHITE : 0xFFB8B8B8));
            canvas.drawRoundRect(area,radiusX,radiusY,p);
        }
    }
    private static int mix(int from,int to,float fraction) {
        return Color.argb(Color.alpha(from),Math.round(Color.red(from)*(1-fraction)+Color.red(to)*fraction),
                Math.round(Color.green(from)*(1-fraction)+Color.green(to)*fraction),Math.round(Color.blue(from)*(1-fraction)+Color.blue(to)*fraction));
    }
    @Override public void setAlpha(int value) { alpha=value; invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter value) { filter=value; invalidateSelf(); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
