package com.gt30pro.launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/** Draws the same dot-matrix waveform as the static icon; only RMS changes its bars. */
final class VoiceWaveDrawable extends Drawable {
    private static final float[] X={1.5f,4f,6.5f,9f,11.5f};
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int size;
    private final boolean rounded;
    private final float[] counts={3,9,13,9,3};
    private ValueAnimator levelAnimation;
    private int opacity=255;
    VoiceWaveDrawable(Context context) { this(context,false); }
    VoiceWaveDrawable(Context context,boolean rounded) {
        this.rounded=rounded;
        size=Math.round(24*context.getResources().getDisplayMetrics().density);
        paint.setColor(Color.WHITE);
    }
    void setLevel(float rms,int phase) {
        int[] target=VoiceWaveLogic.heights(rms,phase,ValueAnimator.areAnimatorsEnabled());
        if(levelAnimation!=null) levelAnimation.cancel();
        if(!ValueAnimator.areAnimatorsEnabled()) {
            for(int i=0;i<counts.length;i++) counts[i]=target[i];
            invalidateSelf(); return;
        }
        final float[] from=counts.clone();
        levelAnimation=ValueAnimator.ofFloat(0f,1f); levelAnimation.setDuration(120);
        levelAnimation.setInterpolator(new android.view.animation.DecelerateInterpolator());
        levelAnimation.addUpdateListener(a -> {
            float t=(float)a.getAnimatedValue();
            for(int i=0;i<counts.length;i++) counts[i]=from[i]+(target[i]-from[i])*t;
            invalidateSelf();
        });
        levelAnimation.start();
    }
    void reset() {
        if(levelAnimation!=null) levelAnimation.cancel();
        int[] rest=VoiceWaveLogic.heights(0,0,false);
        for(int i=0;i<counts.length;i++) counts[i]=rest[i];
        invalidateSelf();
    }
    @Override public void draw(Canvas canvas) {
        Rect b=getBounds(); if(b.isEmpty())return;
        int saved=canvas.save(); canvas.translate(b.left,b.top); canvas.scale(b.width()/13f,b.height()/13f);
        for(int i=0;i<X.length;i++) {
            if(rounded) {
                float half=Math.min(6f,Math.max(.6f,counts[i]/2f));
                paint.setAlpha(opacity); canvas.drawRoundRect(X[i]-.6f,6.5f-half,X[i]+.6f,6.5f+half,.6f,.6f,paint);
                continue;
            }
            for(int y=0;y<13;y++) {
                float coverage=Math.max(0f,Math.min(1f,(counts[i]-Math.abs(2*(y-6))+1f)/2f));
                if(coverage>0f) { paint.setAlpha(Math.round(opacity*coverage)); canvas.drawCircle(X[i],y+.5f,.36f,paint); }
            }
        }
        paint.setAlpha(opacity); canvas.restoreToCount(saved);
    }
    @Override public int getIntrinsicWidth() { return size; }
    @Override public int getIntrinsicHeight() { return size; }
    @Override public void setAlpha(int alpha) { opacity=alpha; paint.setAlpha(alpha); invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); invalidateSelf(); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
