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
    private float eyeScaleY=1f,expressionAmount;
    private boolean rightEye,expressionPending;
    private VoiceExpression.Kind expression=VoiceExpression.Kind.NEUTRAL;
    private ValueAnimator expressionAnimator;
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
        boolean changed=this.expression!=expression;this.expression=expression;rightEye=reflectAngry;
        mirrorExpression=reflectAngry && (expression==VoiceExpression.Kind.ANGRY || expression==VoiceExpression.Kind.LAUGH);
        if(changed){cancelExpression();expressionPending=expression==VoiceExpression.Kind.CONFUSED || expression==VoiceExpression.Kind.WONDER || expression==VoiceExpression.Kind.FEAR;}
        int image;
        switch(expression){
            case HAPPY:image=R.drawable.ic_voice_eye_happy;break;
            case SAD:image=R.drawable.ic_voice_eye_sad;break;
            case SURPRISED:image=R.drawable.ic_voice_eye_surprised;break;
            case LOVE:image=R.drawable.ic_voice_eye_love;break;
            case ANGRY:image=R.drawable.ic_voice_eye_angry;break;
            case CONFUSED:image=R.drawable.ic_voice_eye_confused;break;
            case WONDER:image=R.drawable.ic_voice_eye_wonder;break;
            case FEAR:image=R.drawable.ic_voice_eye_fear;break;
            case LAUGH:image=R.drawable.ic_voice_eye_laugh;break;
            case GUILT:image=R.drawable.ic_voice_eye_guilt;break;
            default:image=R.drawable.ic_voice_review_eye;
        }
        setImageResource(image);maybeAnimateExpression();
    }
    void setIdleBlinkEnabled(boolean enabled){idleEnabled=enabled;if(!enabled)cancelExpression();updateBlink();if(enabled)maybeAnimateExpression();}
    void pauseForYawn(){
        cancelExpression();removeCallbacks(nextBlink);if(blink!=null){ValueAnimator old=blink;blink=null;old.cancel();}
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
    private void cancelExpression(){
        expressionPending=false;if(expressionAnimator!=null){ValueAnimator old=expressionAnimator;expressionAnimator=null;old.cancel();}
        expressionAmount=0;invalidate();
    }
    private void maybeAnimateExpression(){
        if(!expressionPending || !canBlink())return;expressionPending=false;
        expressionAnimator=ValueAnimator.ofFloat(0f,1f,0f,1f,0f);expressionAnimator.setDuration(1200);
        expressionAnimator.setInterpolator(new LinearInterpolator());
        expressionAnimator.addUpdateListener(a -> {expressionAmount=(Float)a.getAnimatedValue();invalidate();});
        expressionAnimator.addListener(new AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(Animator a){if(expressionAnimator==a)expressionAnimator=null;expressionAmount=0;invalidate();}
        });expressionAnimator.start();
    }
    private boolean canBlink(){return idleEnabled && isAttachedToWindow() && isShown()
        && getWindowVisibility()==View.VISIBLE && ValueAnimator.areAnimatorsEnabled();}
    private void updateBlink(){
        removeCallbacks(nextBlink);yawnBlink=false;
        if(blink!=null){ValueAnimator old=blink;blink=null;old.cancel();}
        eyeScaleY=1f;invalidate();
        if(canBlink())postDelayed(nextBlink,IDLE_DELAY_MS);
    }
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();updateBlink();maybeAnimateExpression();}
    @Override protected void onDetachedFromWindow(){cancelExpression();yawnBlink=false;removeCallbacks(nextBlink);if(blink!=null){ValueAnimator old=blink;blink=null;old.cancel();}eyeScaleY=1f;super.onDetachedFromWindow();}
    @Override public void onVisibilityAggregated(boolean visible){super.onVisibilityAggregated(visible);updateBlink();if(visible)maybeAnimateExpression();else cancelExpression();}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);updateBlink();if(visibility==View.VISIBLE)maybeAnimateExpression();else cancelExpression();}
    @Override protected void onDraw(Canvas canvas){
        int save=canvas.save();float cx=getWidth()/2f,cy=getHeight()/2f;
        float x=1f,y=1f;
        if(expression==VoiceExpression.Kind.CONFUSED){x-=.15f*expressionAmount;canvas.rotate((rightEye?10f:-10f)*expressionAmount,cx,cy);}
        else if(expression==VoiceExpression.Kind.WONDER){x+=.12f*expressionAmount;y+=.12f*expressionAmount;}
        else if(expression==VoiceExpression.Kind.FEAR){x+=.08f*expressionAmount;y-=.18f*expressionAmount;}
        canvas.scale(mirrorExpression?-x:x,eyeScaleY*y,cx,cy);
        super.onDraw(canvas);canvas.restoreToCount(save);
    }
}
