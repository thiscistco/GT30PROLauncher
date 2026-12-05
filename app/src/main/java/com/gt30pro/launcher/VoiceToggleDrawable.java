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

/** Decorative circular switch-style frame around a centered raised voice plate.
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
        // Keep the frame just outside the plate, but within the touch bounds.
        float frameInset=Math.min(3f*density,side*.08f);
        float frameRadius=side/2f-frameInset;
        RectF track=new RectF(cx-frameRadius,cy-frameRadius,cx+frameRadius,cy+frameRadius);
        int save=alpha<255?canvas.saveLayerAlpha(bounds,alpha):canvas.save();
        drawTrack(canvas,track,density,dark,filter);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColorFilter(filter);
        float offset=4f*density;
        float knob=Math.max(0,side/2f-Math.min(7f*density,side*.18f));
        p.setColor(color);p.setShadowLayer(Math.max(.5f,3*density),-offset,-offset,dark?0x66FFFFFF:0xDDFFFFFF);canvas.drawCircle(cx,cy,knob,p);
        p.setShadowLayer(Math.max(.5f,3*density),offset,offset,dark?0xDD000000:0x88000000);canvas.drawCircle(cx,cy,knob,p);p.clearShadowLayer();
        p.setShader(new LinearGradient(0,cy-knob,0,cy+knob,blend(color,Color.WHITE,dark?.06f:.13f),blend(color,Color.BLACK,pressed?.12f:.04f),Shader.TileMode.CLAMP));
        canvas.drawCircle(cx,cy,knob,p);p.setShader(null);canvas.restoreToCount(save);
    }
    static void drawTrack(Canvas canvas,RectF track,float density,boolean dark,ColorFilter filter) {
        drawTrack(canvas,track,density,dark,filter,dark?0xFF22262B:0xFFD3D7DF);
    }
    static void drawTrack(Canvas canvas,RectF track,float density,boolean dark,ColorFilter filter,int fill) {
        drawTrack(canvas,track,density,dark,filter,fill,track.height()/2f,true);
    }
    static void drawTrack(Canvas canvas,RectF track,float density,boolean dark,ColorFilter filter,int fill,boolean rim) {
        drawTrack(canvas,track,density,dark,filter,fill,track.height()/2f,rim);
    }
    static void drawTrack(Canvas canvas,RectF track,float density,boolean dark,ColorFilter filter,int fill,float radius) {
        drawTrack(canvas,track,density,dark,filter,fill,radius,true);
    }
    static void drawTrack(Canvas canvas,RectF track,float density,boolean dark,ColorFilter filter,int fill,float radius,boolean rim) {
        float[] radii={radius,radius,radius,radius,radius,radius,radius,radius};
        drawTrack(canvas,track,density,dark,filter,fill,radii,rim);
    }
    static void drawTrack(Canvas canvas,RectF track,float density,boolean dark,ColorFilter filter,int fill,float[] radii) {
        drawTrack(canvas,track,density,dark,filter,fill,radii,true);
    }
    static void drawTrack(Canvas canvas,RectF track,float density,boolean dark,ColorFilter filter,int fill,float[] radii,boolean rim) {
        float limit=Math.max(0,Math.min(track.width(),track.height())/2f);
        float rimInset=rim?.5f*density:0f;
        float[] outer=new float[8],inside=new float[8];
        for(int i=0;i<8;i++){outer[i]=Math.max(0,Math.min(radii[i],limit));inside[i]=Math.max(0,outer[i]-rimInset);}
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColorFilter(filter);
        Path shape=new Path();shape.addRoundRect(track,outer,Path.Direction.CW);
        p.setColor(dark?0xFF424A54:0xFFF2F3F5);
        p.setShadowLayer(Math.max(.5f,4*density),-2*density,-2*density,dark?0x35FFFFFF:0xB3FFFFFF);
        canvas.drawPath(shape,p);
        p.setShadowLayer(Math.max(.5f,4*density),2*density,3*density,dark?0xB3000000:0x40000000);
        canvas.drawPath(shape,p);p.clearShadowLayer();
        RectF inner=new RectF(track);inner.inset(rimInset,rimInset);
        if(inner.width()>0 && inner.height()>0){Path fillPath=new Path();fillPath.addRoundRect(inner,inside,Path.Direction.CW);p.setColor(fill);canvas.drawPath(fillPath,p);}
        int c=canvas.save();canvas.clipPath(shape);
        Path hole=new Path();hole.setFillType(Path.FillType.EVEN_ODD);
        float blur=Math.max(.5f,4*density),offset=4f*density;
        RectF outside=new RectF(track);outside.inset(-blur*6,-blur*6);
        hole.addRect(outside,Path.Direction.CW);hole.addRoundRect(track,outer,Path.Direction.CW);
        p.setColor(dark?0xFF000000:0xFF777C84);p.setShadowLayer(blur,offset,offset,dark?0xAA000000:0x290D2750);canvas.drawPath(hole,p);
        p.setColor(Color.WHITE);p.setShadowLayer(blur,-offset,-offset,dark?0x66697584:0xB3FFFFFF);canvas.drawPath(hole,p);p.clearShadowLayer();canvas.restoreToCount(c);
    }
    /** Matching bent switch shapes; the inset bounds keep the two frames grouped. */
    static void drawCurvedTrack(Canvas canvas,RectF bounds,float density,boolean dark,int fill,boolean frown) {
        if(bounds.width()<=0 || bounds.height()<=0)return;
        Path shape=new Path();
        float x=bounds.left,y=bounds.top,w=bounds.width(),h=bounds.height();
        // A broad, rounded switch surface, not a thin line. Coordinates are
        // shared with the preview clips; mirror vertically for a frown.
        float direction=frown?-1f:1f, origin=frown?y+h:y;
        shape.moveTo(x,origin+direction*h*.25f);
        shape.cubicTo(x+w*.04f,origin+direction*h*.08f,x+w*.08f,origin,x+w*.14f,origin);
        shape.cubicTo(x+w*.37f,origin+direction*h*.18f,x+w*.63f,origin+direction*h*.18f,x+w*.86f,origin);
        shape.cubicTo(x+w*.92f,origin,x+w*.96f,origin+direction*h*.08f,x+w,origin+direction*h*.25f);
        shape.cubicTo(x+w,origin+direction*h*.58f,x+w*.96f,origin+direction*h*.70f,x+w*.90f,origin+direction*h*.75f);
        shape.cubicTo(x+w*.65f,origin+direction*h,x+w*.35f,origin+direction*h,x+w*.10f,origin+direction*h*.75f);
        shape.cubicTo(x+w*.04f,origin+direction*h*.70f,x,origin+direction*h*.58f,x,origin+direction*h*.25f);
        shape.close();
        drawShapedTrack(canvas,shape,density,dark,fill);
    }
    /** Wave is the frame itself, not a line drawn inside the black mouth. */
    static void drawWaveTrack(Canvas canvas,RectF bounds,float density,boolean dark,int fill,float level,float phase,float pitch){
        if(bounds.width()<=0 || bounds.height()<=0)return;
        Path shape=new Path();float x=bounds.left,y=bounds.top,w=bounds.width(),h=bounds.height();
        shape.moveTo(x,y+h*.25f);
        for(int i=1;i<=32;i++){float t=i/32f,dy=VoiceInputWave.displacement(t,phase,level,pitch)*h*.16f;shape.lineTo(x+w*t,y+h*.25f+dy);}
        shape.lineTo(x+w,y+h*.75f);
        for(int i=31;i>=0;i--){float t=i/32f,dy=VoiceInputWave.displacement(t,phase,level,pitch)*h*.16f;shape.lineTo(x+w*t,y+h*.75f+dy);}
        shape.close();drawShapedTrack(canvas,shape,density,dark,fill);
    }
    /** With visible text, only the outer lip waves; the black input stays rectangular. */
    static void drawWaveFrame(Canvas canvas,RectF bounds,float density,boolean dark,int fill,float insetY,float phase,float pitch){
        if(bounds.width()<=0 || bounds.height()<=0)return;
        float inset=Math.min(Math.max(0,insetY),bounds.height()/2f),edge=inset*.35f,amplitude=inset*.25f;
        float x=bounds.left,y=bounds.top,w=bounds.width(),h=bounds.height();Path shape=new Path();shape.moveTo(x,y+edge);
        for(int i=1;i<=32;i++){float t=i/32f;shape.lineTo(x+w*t,y+edge+amplitude*VoiceInputWave.displacement(t,phase,1f,pitch));}
        shape.lineTo(x+w,y+h-edge);
        for(int i=31;i>=0;i--){float t=i/32f;shape.lineTo(x+w*t,y+h-edge+amplitude*VoiceInputWave.displacement(t,phase,1f,pitch));}
        shape.close();drawShapedTrack(canvas,shape,density,dark,fill);
    }
    /** Both edges zigzag as one filled frame, using the same idle bounds. */
    static void drawZigzagTrack(Canvas canvas,RectF bounds,float density,boolean dark,int fill){
        if(bounds.width()<=0 || bounds.height()<=0)return;
        float x=bounds.left,y=bounds.top,w=bounds.width(),h=bounds.height();
        Path shape=new Path();shape.moveTo(x,y+h*.30f);
        float[] upper={.125f,.10f,.25f,.18f,.375f,.05f,.5f,.18f,.625f,.05f,.75f,.18f,.875f,.10f,1f,.30f};
        float[] lower={1f,.70f,.875f,.90f,.75f,.82f,.625f,.95f,.5f,.82f,.375f,.95f,.25f,.82f,.125f,.90f,0f,.70f};
        for(int i=0;i<upper.length;i+=2)shape.lineTo(x+w*upper[i],y+h*upper[i+1]);
        for(int i=0;i<lower.length;i+=2)shape.lineTo(x+w*lower[i],y+h*lower[i+1]);
        shape.close();drawShapedTrack(canvas,shape,density,dark,fill);
    }
    private static void drawShapedTrack(Canvas canvas,Path shape,float density,boolean dark,int fill){
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(fill);
        p.setShadowLayer(Math.max(.5f,4*density),-2*density,-2*density,dark?0x35FFFFFF:0xB3FFFFFF);canvas.drawPath(shape,p);
        p.setShadowLayer(Math.max(.5f,4*density),2*density,3*density,dark?0xB3000000:0x40000000);canvas.drawPath(shape,p);
        p.clearShadowLayer();canvas.drawPath(shape,p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(.5f,density*.5f));p.setColor(dark?0xFF424A54:0xFFF2F3F5);canvas.drawPath(shape,p);
    }
    @Override public void setAlpha(int value){alpha=value;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter value){filter=value;invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
