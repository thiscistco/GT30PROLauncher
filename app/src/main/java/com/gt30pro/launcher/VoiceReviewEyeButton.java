package com.gt30pro.launcher;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.ImageButton;

/** Blinks the image only; the raised button, hit target and accessibility stay fixed. */
final class VoiceReviewEyeButton extends ImageButton {
    private static final long IDLE_DELAY_MS=4000, BLINK_MS=240;
    private boolean idleEnabled,mirrorExpression,yawnBlink;
    private float eyeScaleY=1f;
    private ValueAnimator blink;
    private final Runnable nextBlink=() -> {
        if(!canBlink())return;
        blink=ValueAnimator.ofFloat(1f,.12f,1f);
        blink.setDuration(BLINK_MS);blink.setInterpolator(new LinearInterpolator());
        blink.addUpdateListener(a -> {eyeScaleY=(Float)a.getAnimatedValue();invalidate();});
        blink.addListener(new AnimatorListenerAdapter() {
            private boolean cancelled;
            @Override public void onAnimationCancel(Animator a){cancelled=true;}
            @Override public void onAnimationEnd(Animator a){
                blink=null;eyeScaleY=1f;invalidate();
                if(!cancelled && canBlink())postDelayed(nextBlink,IDLE_DELAY_MS);
            }
        });
        blink.start();
    };
    VoiceReviewEyeButton(Context context){super(context);}
    void setExpression(VoiceExpression.Kind expression,boolean reflectAngry){
        mirrorExpression=reflectAngry && expression==VoiceExpression.Kind.ANGRY;
        int image;
        switch(expression){
            case HAPPY:image=R.drawable.ic_voice_eye_happy;break;
            case SAD:image=R.drawable.ic_voice_eye_sad;break;
            case SURPRISED:image=R.drawable.ic_voice_eye_surprised;break;
            case LOVE:image=R.drawable.ic_voice_eye_love;break;
            case ANGRY:image=R.drawable.ic_voice_eye_angry;break;
            default:image=R.drawable.ic_voice_review_eye;
        }
        setImageResource(image);
    }
    void setIdleBlinkEnabled(boolean enabled){idleEnabled=enabled;updateBlink();}
    void pauseForYawn(){
        removeCallbacks(nextBlink);if(blink!=null){ValueAnimator old=blink;blink=null;old.cancel();}
        yawnBlink=true;eyeScaleY=1f;invalidate();
    }
    void blinkAfterYawn(){
        if(!yawnBlink || !canBlink()){cancelYawnBlink();return;}
        blink=ValueAnimator.ofFloat(1f,.12f,1f,.12f,1f,.12f,1f);
        blink.setDuration(BLINK_MS*3);blink.setInterpolator(new LinearInterpolator());
        blink.addUpdateListener(a -> {eyeScaleY=(Float)a.getAnimatedValue();invalidate();});
        blink.addListener(new AnimatorListenerAdapter(){
            boolean cancelled;
            @Override public void onAnimationCancel(Animator a){cancelled=true;}
            @Override public void onAnimationEnd(Animator a){blink=null;yawnBlink=false;eyeScaleY=1f;invalidate();if(!cancelled && canBlink())postDelayed(nextBlink,IDLE_DELAY_MS);}
        });blink.start();
    }
    void cancelYawnBlink(){if(yawnBlink){yawnBlink=false;updateBlink();}}
    private boolean canBlink(){return idleEnabled && isAttachedToWindow() && isShown()
        && getWindowVisibility()==View.VISIBLE && ValueAnimator.areAnimatorsEnabled();}
    private void updateBlink(){
        removeCallbacks(nextBlink);yawnBlink=false;
        if(blink!=null){ValueAnimator old=blink;blink=null;old.cancel();}
        eyeScaleY=1f;invalidate();
        if(canBlink())postDelayed(nextBlink,IDLE_DELAY_MS);
    }
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();updateBlink();}
    @Override protected void onDetachedFromWindow(){yawnBlink=false;removeCallbacks(nextBlink);if(blink!=null){ValueAnimator old=blink;blink=null;old.cancel();}eyeScaleY=1f;super.onDetachedFromWindow();}
    @Override public void onVisibilityAggregated(boolean visible){super.onVisibilityAggregated(visible);updateBlink();}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);updateBlink();}
    @Override protected void onDraw(Canvas canvas){
        int save=canvas.save();canvas.scale(mirrorExpression?-1f:1f,eyeScaleY,getWidth()/2f,getHeight()/2f);
        super.onDraw(canvas);canvas.restoreToCount(save);
    }
}
