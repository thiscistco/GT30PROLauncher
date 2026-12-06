package com.gt30pro.launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/** Animated voice waveform in the same rounded-line style as the settings gear.
 * Five symmetric stroked bars keep the waveform silhouette; only RMS changes
 * their heights. */
final class VoiceWaveDrawable extends Drawable {
    private static final float[] X={4f,8f,12f,16f,20f};
    private static final float MAX_HALF=8.5f;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int size;
    private final float[] counts={3,9,13,9,3};
    private ValueAnimator levelAnimation;
    private int opacity=255;
    VoiceWaveDrawable(Context context) {
        size=Math.round(24*context.getResources().getDisplayMetrics().density);
        paint.setColor(android.graphics.Color.WHITE);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.8f);
        paint.setStrokeCap(Paint.Cap.ROUND);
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
        int saved=canvas.save(); canvas.translate(b.left,b.top); canvas.scale(b.width()/24f,b.height()/24f);
        paint.setAlpha(opacity);
        for(int i=0;i<X.length;i++) {
            float half=Math.min(MAX_HALF, Math.max(1.96f, counts[i]/13f*MAX_HALF));
            canvas.drawLine(X[i], 12f-half, X[i], 12f+half, paint);
        }
        paint.setAlpha(opacity); canvas.restoreToCount(saved);
    }
    @Override public int getIntrinsicWidth() { return size; }
    @Override public int getIntrinsicHeight() { return size; }
    @Override public void setAlpha(int alpha) { opacity=alpha; invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); invalidateSelf(); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
